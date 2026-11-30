# Kumitate

空間デザイン制作の案件・タスク・スケジュールを管理するWebアプリです。現在はDay 1の起動確認用画面のみです。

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

ビルドとテストは `.\mvnw.cmd verify` で実行できます。初期化用SQLはまだありません。MySQLの初期ユーザー・パスワードはボリュームの初回作成時に適用されます。作成後に `.env` だけを書き換えてもDBの認証情報は変更されません。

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
