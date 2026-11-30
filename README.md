# Kumitate

空間デザイン制作の案件・タスク・スケジュールを管理するWebアプリです。現在はDay 1の起動確認用画面とDay 2のDB基盤を用意しています。

## 技術と必要な環境

- Windows、VSCode、PowerShell、Git
- Java 21（JDK）、Docker Desktop（Compose利用可能な状態）
- Spring Boot 4.0.8、Spring MVC、Thymeleaf、Spring Security、Bean Validation
- MyBatis Spring Boot Starter 4.0.1、MySQL Connector/J 9.7.0（Spring Boot管理）、MySQL 8.0
- Maven Wrapper 3.3.4／Maven 3.10.0。初回はMaven・依存ライブラリとMySQLイメージのダウンロードが必要です。

## 初回セットアップ

VSCodeでリポジトリを開き、PowerShellのターミナルをルートで開きます。Docker Desktopを起動してください。

```powershell
Copy-Item .env.example .env
```

`.env` を開き、2種類のパスワードを自分用の異なる値に変更します。`.env` はGit管理対象外です。すでに `.env` がある場合は上書きしないでください。ComposeとSpring Bootはこのファイルを参照します。

## 起動と停止

```powershell
docker compose up -d --wait
.\mvnw.cmd spring-boot:run
```

ブラウザで http://localhost:8080/ を開きます。停止するにはSpring Bootを実行したターミナルで `Ctrl+C` を押し、続けて `docker compose stop` を実行します。MySQLのデータはDockerボリュームに残ります。

ビルドとテストは `.\mvnw.cmd verify` で実行できます。MySQLの初期ユーザー・パスワードはボリュームの初回作成時に適用されます。作成後に `.env` だけを書き換えてもDBの認証情報は変更されません。

実DBへの接続テストも実行する場合は、MySQL起動後に以下を実行します。通常の `verify` ではDB接続テストをスキップします。

```powershell
$env:KUMITATE_DB_TEST = 'true'
.\mvnw.cmd verify
Remove-Item Env:KUMITATE_DB_TEST
```

## 問題が起きたとき

- Docker接続エラー：Docker Desktopが起動し、エンジンが利用可能か確認します。
- 3306または8080が使用中：`netstat -ano | findstr :3306` 等で確認します。MySQLは `.env` の `MYSQL_PORT` を変更できます。アプリは `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.arguments=--server.port=8081'` でポートを変更できます。
- DB認証エラー：`.env` と既存ボリュームの認証情報の相違を確認します。データを消さずに原因を調べ、ボリューム削除や初期化は事前に相談してください。
- Mavenの取得エラー：ネットワーク接続とプロキシ設定を確認します。
- Javaバージョンエラー：`java -version` でJava 21を確認します。

現時点のSecurity設定は仮画面とCSSだけを公開し、他のリクエストを拒否する開発用の一時設定です。Day 3で認証・認可に置き換えます。現在のアプリはローカルの127.0.0.1でのみ待ち受けます。

## Day 2 データベース

MySQLの `kumitate` に、ユーザーを表す `users`、案件を表す `projects`、案件に属する `tasks` の3テーブルを用意します。`schema.sql` はテーブルの定義、`data-dev.sql` は開発用サンプルです。どちらもアプリ起動時には自動実行されません（本番でも自動登録されません）。接続には従来の `.env` を使います。

新しい空の開発DBで、プロジェクトのルートから以下を実行します。2つ目は3テーブルがすべて空の場合にだけ登録し、既存データがある場合は中止します。データの確認と実行の間に他の登録処理を動かさないでください。

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/create-schema.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/seed-dev.ps1
```

テーブル作成は `CREATE TABLE IF NOT EXISTS` なので既存データを削除しません。ただし既存テーブルの定義変更や差異の修正はしません。既存DBに適用する際は `SHOW CREATE TABLE` で設計書・`schema.sql` と比較してください。サンプルSQLは固定IDを使うため、既存データへの追加用途には使えません。Day 3の初期管理者自動生成と併用しないでください。

初回登録前に `.\mvnw.cmd verify` を実行して依存ライブラリを取得してください。空DBへの初期登録時、`.env.dev-credentials` がなければ暗号学的乱数から3人分のパスワードを生成し、Git管理対象外の同ファイルに保存します。既存ファイルがある場合はその値を使用し、上書きしません。BCrypt cost 10のハッシュを実行時に生成してDBへ登録します。実際の値やハッシュをログに出さないでください。開発専用であり、本番では使用しません。ファイルを失うとサンプルのパスワードは復元できません。

既存DBのCHECK変更は `src/main/resources/migration/day2-case-sensitive-checks.sql` です。MySQLのDDLは暗黙にコミットされるため、実行前に全対象値と既存定義を調べ、バックアップを取ってください。新規DBには `schema.sql` を使用します。

### 分離したDBでの検証

検証専用の `kumitate_day2_validation` をMySQLに別途作成し、アプリ用DBユーザーにそのDBへの権限を付与したうえで、次を実行しました。既存の `.env` は変更しません。`-Validation` はこの固定された検証DBのみを選択します。新規環境で検証DBがない場合は、DB管理者が既存DBと名前が重複しないことを確認して作成・権限付与してください。既存DBを削除・初期化する操作は不要です。

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/create-schema.ps1 -Validation
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/seed-dev.ps1 -Validation
$env:MYSQL_DATABASE = 'kumitate_day2_validation'
$env:KUMITATE_CONSTRAINT_TEST = 'true'
.\mvnw.cmd verify
Remove-Item Env:MYSQL_DATABASE, Env:KUMITATE_CONSTRAINT_TEST
```

検証テストは接続先のDB名を確認し、変更をロールバックします。初期データを前提とするため、投入済みDBへの `seed-dev.ps1` 再実行は拒否されます。検証DBは作業後も残しており、削除・再作成は自動で行いません。

権限・案件とタスクの状態・優先順位は、CHECK内のバイナリ比較により大文字の正式値のみ許可します。DB全体の照合順序は変更しません。ログインIDは大文字・小文字を区別せず、将来のServiceで前後空白を除去して小文字に正規化します。パスワードは大文字・小文字を区別します。

PowerShellで件数や定義を確認できます。以下はコンテナ内の接続設定を利用し、パスワードをコマンドに表示しません。

```powershell
docker compose ps
'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SHOW TABLES; SELECT COUNT(*) FROM users; SELECT COUNT(*) FROM projects; SELECT COUNT(*) FROM tasks;"' | docker compose exec -T db sh
'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SHOW CREATE TABLE users; SHOW CREATE TABLE projects; SHOW CREATE TABLE tasks;"' | docker compose exec -T db sh
```

MySQLのファイルはComposeの `mysql_data` ボリュームに残ります。コンテナ停止だけでは消えません。ボリューム削除はデータ消去につながります。Modelは各行をJavaの値として表し、Mapperは取得メソッドの窓口、Mapper XMLは実際のSQLを記述します。`#{...}` は値を安全に渡す仕組みです。日付は `LocalDate`、日時は `LocalDateTime`、DB接続はAsia/Tokyoです。

DB制約に加え、今後Serviceでユーザー名の正規化・変更禁止、最後の管理者等の保護、案件期間内のタスク、完了案件の編集制限、未完了タスクがある案件の完了禁止などを実装します。実DBテストは上記のサンプルと `.env.dev-credentials` が揃った開発DBでのみ実行し、検証用の変更はロールバックします。
