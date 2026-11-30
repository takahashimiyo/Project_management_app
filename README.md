# Kumitate

## Day 8 プロジェクト編集・削除

管理者は詳細画面から編集できます。保存時に登録時と同じ入力検証を行い、関連タスクが期間外になる変更や未完了タスクがある案件の完了変更は受け付けません。削除ボタンは対象ID・案件名・クライアント名を示す確認画面を開き、関連タスクがある案件は削除できません。一般ユーザーには操作ボタンを表示せず、直接アクセスも禁止します。削除後は一覧、編集後は詳細へ戻ります。

利用者が編集・入力検証・関連タスク制限・削除・認証と認可を確認し、PC・タブレット・スマートフォンで問題ありませんでした。確認用案件ID 25は利用者が削除し、DBでも不在を確認しました。

最終verifyは開発DBで成功34件・失敗0件・スキップ8件（分離DB専用）、分離DBで成功42件・失敗0件・スキップ0件です。前回分離DBで10件がスキップされたのは、DB接続テストと3 DBの定義比較の有効化条件が指定されていなかったためです。通常の更新テストはロールバックし、独立トランザクションのテストは分離DBに作成した一時データを削除します。手動のキャッシュ消去なしで関連タスク変更の認識を確認しました。同時操作の競合と実際のDB停止・通信障害の試験は未実施です。

## Day 7 プロジェクト一覧・詳細・登録

ログイン後に「プロジェクト管理」または `/projects` から一覧と詳細を表示できます。両権限で閲覧でき、登録は管理者のみです。担当者は登録済みユーザーから選択します。進捗率は関連タスクの完了数から算出し、タスク0件では0%です。案件編集・削除はDay 8で実装済みです。タスク操作とガントチャートは後続日程です。検索・絞り込み・任意ソート・ページ分割は対象外です。

利用者によるブラウザ確認は完了し、管理者での一覧・詳細・登録、入力エラー、アクセス制限、PC・スマートフォン幅の表示に問題はありませんでした。確認用案件「【Day7確認用】展示会テスト」（ID 25）はDay 8の確認時に削除済みです。既存データの削除・DB初期化はしないでください。

最終検証は開発DBで39件中成功32件・失敗0件・スキップ7件（分離DB専用）、分離DBで39件すべて成功しました。登録テストの変更はロールバックします。確認用案件追加後もサンプルを検証できるよう、既存Mapperテストの固定件数判定をサンプルIDの確認に変更しました。

## Day 6 パスワード変更・セッション失効

仕様書および利用者の選択により、パスワード変更は管理者に限定します。ユーザー詳細の「パスワードを変更」から本人・他者の変更が可能です。本人の変更には現在のパスワードが必要で、変更後は新しいパスワードで再ログインします。他者の現在のパスワードは不要です。一般ユーザーは管理者へ依頼します。新しいパスワードは8文字以上、UTF-8で72バイト以内です。

ユーザーの削除、ログインID・権限・パスワード変更がコミットされると、対象の各セッションは次のアクセス時に無効になります。氏名・メールアドレスのみの変更では失効しません。単一サーバーのメモリ内に失効情報を保持し、リクエストごとにDBの認証情報も照合します。複数サーバーや共有セッションで運用する場合は共通の失効管理が必要です。DB接続が必要なため、DB障害時は認証済み画面も利用できません。SQLのDEBUGログにはパスワードハッシュが含まれうるため、MapperのログレベルをINFOにしています。

利用者によるブラウザ確認は完了し、入力検証、新旧パスワードでのログイン、アクセス制限、各種ユーザー変更・削除時のセッション、管理者本人の変更を含む全10種類で問題ありませんでした。複数ブラウザおよびPC・スマートフォン幅の表示と操作も確認済みです。確認用ユーザーは削除済みで、既存の業務データは変更していません。

最終 `clean verify` は、開発DBで成功28件・失敗0件・スキップ7件（分離DB専用）、分離DBでスキーマ比較を含め成功35件・失敗0件・スキップ0件でした。接続テストは設定されたDB名と実際の接続先を照合します。

## Day 5 ユーザー管理

管理者は `/users` から一覧・新規登録・詳細・編集・削除を利用できます。ログインIDは小文字に正規化し、パスワードは新規登録時にBCryptで保存します。自身の削除・権限変更、最後の管理者の削除・降格、担当案件・タスクがあるユーザーの削除はできません。削除は確認画面を経由します。一般ユーザーのアクセスは拒否されます。

通常のユーザー編集時は既存のパスワードを維持します。パスワード変更と認証情報変更時のセッション失効は上記Day 6を参照してください。

ブラウザ確認では管理者でログインし、一覧の「新規登録」から担当案件・タスクを持たない確認用ユーザーを作成し、詳細・編集・削除を試してください。削除はその確認用ユーザーだけを対象にし、既存の利用者や担当データは削除しないでください。一般ユーザーでもログインして管理メニュー非表示と `/users` のアクセス拒否を確認します。PCとスマートフォン幅の両方で表示してください。

削除確認には対象者の氏名とログインIDが表示されます。ログイン中の本人の詳細では削除ボタンが無効になり、直接送信された削除リクエストも拒否します。利用者によるPC・スマートフォン幅での再確認は完了しました。

最終の開発DB接続付き `clean verify` は成功21件・失敗0件・スキップ7件です。スキップされた分離DB制約・スキーマ比較は修正後に別実行し、成功7件・失敗0件・スキップ0件でした。ユーザー管理のDB書き込みテストはトランザクションでロールバックします。

## Day 4 共通画面

ログイン後の仮ダッシュボードに共通ヘッダーとナビゲーションを追加しました。プロジェクト・タスク管理は準備中です。ユーザー管理は管理者にだけ表示し、`/users` とその配下はサーバーでも管理者に限定します。一般ユーザーは403です。ダッシュボードの集計はDay 13に実装します。

利用者によるPC・スマートフォン幅での表示・操作を含むブラウザ確認は全21項目で問題ありませんでした。メニューは横スクロールできます。

最終 `clean verify` は開発DB接続を有効にして成功10件・失敗0件・スキップ7件（分離DB専用）です。Day 4に新規DB書き込みはありません。

### 共有された開発用パスワードの変更

共有済みの値は漏えいしたものとして扱い、再利用せず変更してください。管理者が各アカウントのパスワードを変更し、新しい値を安全に保管してください。既存の `rotate-sample-credentials.ps1` は特定の3アカウントと2 DBを対象にする旧移行用で、既存の `.previous` がある場合は実行を拒否します。内容と対象を確認せず再実行しないでください。`.env.dev-credentials` やバックアップをGitや共有先に追加しないでください。

空間デザイン制作の案件・タスク・スケジュールを管理するWebアプリです。現在はDB基盤とログイン・認証機能を用意しています。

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

現在のアプリはローカルの127.0.0.1でのみ待ち受けます。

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

3 DBのスキーマ比較も実行する場合は、既存の `kumitate`、`kumitate_day2_validation`、`kumitate_day2_fresh_validation` に対する参照権限が必要です。投入済みの分離DBを接続先に指定し、次を実行します。`SHOW CREATE TABLE` で3テーブルの定義を比較し、AUTO_INCREMENTの現在値は比較から除外します。

```powershell
$env:MYSQL_DATABASE = 'kumitate_day2_validation'
$env:KUMITATE_DB_TEST = 'true'
$env:KUMITATE_CONSTRAINT_TEST = 'true'
$env:KUMITATE_COMPARE_SCHEMAS = 'true'
.\mvnw.cmd clean verify
Remove-Item Env:MYSQL_DATABASE, Env:KUMITATE_DB_TEST, Env:KUMITATE_CONSTRAINT_TEST, Env:KUMITATE_COMPARE_SCHEMAS
```

権限・案件とタスクの状態・優先順位は、CHECK内のバイナリ比較により大文字の正式値のみ許可します。DB全体の照合順序は変更しません。ログインIDは大文字・小文字を区別せず、認証時に前後空白を除去して小文字に正規化します。パスワードは大文字・小文字を区別します。

PowerShellで件数や定義を確認できます。以下はコンテナ内の接続設定を利用し、パスワードをコマンドに表示しません。

```powershell
docker compose ps
'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SHOW TABLES; SELECT COUNT(*) FROM users; SELECT COUNT(*) FROM projects; SELECT COUNT(*) FROM tasks;"' | docker compose exec -T db sh
'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "SHOW CREATE TABLE users; SHOW CREATE TABLE projects; SHOW CREATE TABLE tasks;"' | docker compose exec -T db sh
```

MySQLのファイルはComposeの `mysql_data` ボリュームに残ります。コンテナ停止だけでは消えません。ボリューム削除はデータ消去につながります。Modelは各行をJavaの値として表し、Mapperは取得メソッドの窓口、Mapper XMLは実際のSQLを記述します。`#{...}` は値を安全に渡す仕組みです。日付は `LocalDate`、日時は `LocalDateTime`、DB接続はAsia/Tokyoです。

DB制約に加え、今後Serviceでユーザー名の正規化・変更禁止、最後の管理者等の保護、案件期間内のタスク、完了案件の編集制限、未完了タスクがある案件の完了禁止などを実装します。実DBテストは上記のサンプルと `.env.dev-credentials` が揃った開発DBでのみ実行し、検証用の変更はロールバックします。

## Day 3 ログインと認証

`http://localhost:8080/login` でユーザーIDとパスワードを入力します。開発用DBは `.env.dev-credentials` に保存された各アカウントの値を利用します。このファイルは秘密情報として扱い、Gitに追加・共有しないでください。パスワードやハッシュをREADMEやログに記載しません。ログイン後の `/dashboard` は認証確認用の仮画面です。ログアウトボタンはCSRFトークン付きPOSTで送信します。

ログインIDは前後空白を取り除いて小文字に変換します。パスワードは大小文字と空白をそのまま扱い、BCryptで照合します。Spring SecurityがDBから取得した `ADMIN` / `USER` を `ROLE_ADMIN` / `ROLE_USER` に対応付け、未認証アクセスをログイン画面に誘導します。ログイン時にセッションIDを更新し、最終アクセスから30分で失効します。ログアウト時は認証情報とセッションを破棄します。HttpOnly・SameSite=Laxを設定し、公開環境ではHTTPSを用い `SESSION_COOKIE_SECURE=true` にします。公開環境のHTTPS終端とリダイレクトは別途設定が必要です。ユーザー変更時の既存セッション無効化はDay 6の説明を参照してください。

ログインできない場合はMySQLの稼働、`.env` のDB接続、正しいIDと `.env.dev-credentials` の対応を確認してください。開発パスワードを失った場合は自動復元できません。既存データを削除・初期化せずに対応を相談してください。

### 空DBでの初期管理者

初期管理者生成は通常は無効です。新規の空DBに `schema.sql` を適用し、開発用サンプル投入とは併用せず、他の登録処理やアプリを同時に起動しない状態で、一度だけ `KUMITATE_INITIAL_ADMIN_ENABLED=true` と以下の環境変数を設定して起動します。`KUMITATE_INITIAL_ADMIN_USERNAME` は半角英数字・ハイフン・アンダースコアの1〜50文字、`KUMITATE_INITIAL_ADMIN_NAME` は1〜50文字、`KUMITATE_INITIAL_ADMIN_PASSWORD` は8文字以上かつ72 UTF-8バイト以内です。安全な長いパスワードを秘密管理の手段から設定してください。DBのusers・projects・tasksがすべて空の場合のみ登録し、既存データがあれば起動を中止します。登録後は有効化設定と認証情報を実行環境から除去してください。固定の初期パスワードはありません。設定例に実際の値を書かないでください。

`kumitate_day3_validation` と `kumitate_day3_verify_20261130` は初期管理者の生成検証に使用した分離DBです。既存DBと同様に自動削除しません。後者では生成した管理者でのログインと再生成の拒否を確認しました。Day 3の最終確認では開発DB接続・Mapperテストと、`kumitate_day2_validation` の制約テスト・3 DBの定義比較を別々に実行し成功しました。ユーザーによるPC・スマートフォンの画面とログイン操作も確認済みです。管理者専用画面のアクセス制御はDay 4以降、ユーザー変更時のセッション無効化はDay 6で実装します。
