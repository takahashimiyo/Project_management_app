# Kumitate

## プロジェクト概要

Kumitateは、中小規模の空間デザイン制作会社のディレクターと制作スタッフを想定した、制作進行管理Webアプリです。案件・タスク・納期・進捗を一元管理し、情報の分散や対応漏れを減らすことを目指して、企画・設計から実装、品質検証、クラウド公開まで取り組みました。

対象ユーザーと提供価値は企画段階の仮説であり、実際の業務改善効果は未測定です。個人制作（AI活用）として、アプリ開発は2026年12月10日、Render・TiDB Cloud Starterへの公開作業は2026年12月23日に完了しました。

### デモアプリの利用について

Kumitateはクラウド環境に公開しています。公開環境は認証付きのため、実際の操作をご希望の場合は制作者までお問い合わせください。利用に必要な認証情報は個別にご案内します。

## 主な機能・完成画面

| 機能 | 内容 |
| --- | --- |
| ダッシュボード | 案件の進捗、本日納期・納期超過、担当タスクを表示 |
| 案件管理 | 案件の登録・編集・削除、詳細表示、条件による絞り込み |
| タスク管理 | 担当者、期限、状態、優先度を管理 |
| ガントチャート | 案件の全期間の工程表示、今日付近への初期自動移動、担当者による絞り込み |
| ユーザー管理 | 管理者による利用者の管理とパスワード変更 |
| CSV・Excel出力 | 一覧に適用済みの絞り込み条件を反映して出力 |
| 認証・権限管理 | ログインと管理者・一般ユーザーの操作制御 |

案件の登録やユーザー管理は管理者に限られ、編集・削除も操作ごとに権限や状態の制約があります。詳細は[仕様書](documents/Kumitate_仕様書_v1.5.html)と[画面・URL設計](documents/Kumitate_sitemap_final.html)を参照してください。

## 制作実績・担当範囲

制作者申告によるアプリ開発完了までの実稼働は**10日間・1日5時間・計50時間**です。企画、市場調査、要件定義、設計、デザイン、実装、追加機能、品質検証、UI/UX改善、完成版設計資料の整備を含みます。2026年12月10日以降のクラウド公開作業は含まず、工程別の実績工数は未計測です。

| 担当 | 役割 |
| --- | --- |
| 制作者 | 企画・仕様決定・設計判断・優先順位付け・レビュー・修正指示・公開環境構築・動作検証・品質管理・完成判定 |
| ChatGPT | 企画・調査・要件整理・デザイン・レビュー・公開手順の整理支援 |
| Codex | 実装・技術調査・自動テスト・公開環境向け改修・資料整備支援 |

## 使用技術・システム構成

| 分類 | 使用技術・ツール |
| --- | --- |
| フロントエンド | HTML、CSS、JavaScript、Thymeleaf |
| バックエンド | Java 21、Spring Boot 4.0.10、Spring Security、MyBatis Spring Boot Starter 4.0.1 |
| データベース | MySQL 8.0、TiDB Cloud Starter |
| ファイル出力 | CSV、Apache POI 6.0.0（Excel） |
| 開発環境 | VSCode、Docker Desktop、Docker Compose、Maven Wrapper |
| 公開環境 | Render、Docker |
| バージョン管理 | Git、GitHub |
| デザイン・AI活用 | Figma、ChatGPT、Codex |

Tomcat 11.0.30は `pom.xml` で指定しています。Maven Wrapperは3.3.4、使用するMavenは3.10.0です。

```text
ローカル：ブラウザ → Kumitate（Java 21 / Spring Boot）→ MySQL 8.0（Docker Compose）
公開環境：ブラウザ → HTTPS・Basic認証 → Kumitate（Render / Docker / アプリ内認証）
                                            → TLS通信 → TiDB Cloud Starter
```

ローカルと公開環境は設定とデータベース（DB）が分離されています。

## 品質管理・検証結果

| 検証内容 | 結果 |
| --- | --- |
| 最終自動テスト | 145/145件成功、失敗・エラー・スキップ各0件 |
| TiDB CloudのDB互換性検証 | 34/34件成功 |
| 照合順序の追加検証 | 6/6件成功 |
| 公開用DB準備 | 10/10件完了 |
| 専用DBユーザー準備 | 10/10件完了 |
| Render公開作業 | 全項目完了 |
| 公開環境の最終検証 | 31/31件成功 |
| ローカル環境への影響確認 | 12/12件成功（上記31項目の㉛の詳細） |

自動テストはCodexが実施し、それ以外の上記確認は制作者が実施しました。範囲の異なる件数は合算していません。確認済み範囲の結果であり、あらゆる条件での動作・性能・安全性を保証するものではありません。

公開作業では、TLSの証明書・接続先検証の迂回を防ぐ設定、不正な接続設定の拒否、文字比較ルールの `utf8mb4_0900_ai_ci` への統一、DB接続の日本時間への統一を行いました。全件テストには一時DB・証明書・信頼設定の準備を組み込みました。詳細な経緯は[開発計画](DEVELOPMENT_PLAN.md)と[品質管理報告書](documents/Kumitate_quality_report.html)を参照してください。品質管理報告書は公開前の記録を含むため、公開結果は開発計画を参照してください。

## ローカル環境のセットアップ

Windows、PowerShell、Java 21のJDK、Docker Desktop、Gitを使用します。初回はMavenと依存ライブラリ、MySQLイメージの取得にネットワーク接続が必要です。リポジトリのルートでPowerShellを開き、Docker Desktopを起動してください。

### 初回のみ：設定と空DBの準備

1. `.env` がまだない場合だけ、次を実行します。既存の `.env` は上書きしません。

   ```powershell
   Copy-Item .env.example .env
   ```

2. `.env` のDB用パスワード2種類を別々の値に変更し、秘密情報として管理します。次にMySQLを起動し、新規の空DBに表の定義を作成します。

   ```powershell
   docker compose up -d --wait
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts/create-schema.ps1
   ```

3. 利用者の準備は、以下の**どちらか一方**を選びます。既存データのあるDBには初期化やサンプル投入を行わず、2方式を併用しません。他の登録処理やアプリを同時に起動しないでください。

**開発用サンプルを使う場合：** 先に依存ライブラリを取得してから投入します。3表がすべて空のときのみ登録されます。

```powershell
.\mvnw.cmd verify
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/seed-dev.ps1
```

認証情報はGit管理対象外の `.env.dev-credentials` に保存され、既存ファイルがあれば再利用されます。秘密として保管し、共有・ログ出力しないでください。紛失したパスワードは復元できません。本番ではサンプルを使用しません。

過去に共有された開発用パスワードは再利用せず、管理者が変更してください。旧移行用の `scripts/rotate-sample-credentials.ps1` は対象を確認せず再実行しないでください。

**初期管理者のみを作る場合：** 空DBにスキーマを作成後、実行環境に `KUMITATE_INITIAL_ADMIN_ENABLED=true` と `KUMITATE_INITIAL_ADMIN_USERNAME`、`KUMITATE_INITIAL_ADMIN_NAME`、`KUMITATE_INITIAL_ADMIN_PASSWORD` を安全に設定し、一度だけアプリを起動します。IDは半角英数字・ハイフン・アンダースコアの1〜50文字、表示名は1〜50文字、パスワードは8文字以上かつUTF-8で72バイト以内です。3表が空の場合のみ作成されます。作成後は有効化設定と認証情報を実行環境から取り除いてください。固定の初期パスワードはありません。

### 通常の起動・停止

```powershell
docker compose up -d --wait
.\mvnw.cmd spring-boot:run
```

ブラウザで `http://localhost:8080/` を開きます。停止はアプリを実行したターミナルで `Ctrl+C` を押し、`docker compose stop` を実行します。DBのデータはDockerボリューム（保存領域）に残ります。ボリュームの削除はデータ消去につながります。

MySQLの認証情報はボリュームの初回作成時に適用されるため、その後 `.env` だけを変更してもDB側の認証情報は変わりません。スキーマ作成は既存の表定義の差異を修正しません。既存DBの変更が必要な場合は定義とバックアップを確認し、初期化を避けてください。

### 問題が起きたとき

- Docker接続エラー：Docker Desktopとエンジンが起動しているか確認します。
- ポート3306・8080が使用中：`netstat -ano | findstr :3306` などで確認します。MySQLは `.env` の `MYSQL_PORT`、アプリは `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.arguments=--server.port=8081'` で変更できます。
- DB認証・ログインエラー：MySQLの稼働、既存ボリュームと `.env` の認証情報、ログインIDと秘密の認証情報の対応を確認します。データを消さずに原因を調べてください。
- Maven取得・Javaエラー：ネットワークやプロキシ設定、`java -version` でJava 21を確認します。

## 自動テストの実行方法

通常のビルドとテストは以下です。実DB接続などの専用テストは通常スキップされます。

```powershell
.\mvnw.cmd verify
```

実DBを含む全件テストは以下です。

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/test-dedicated-db.ps1
```

Docker、Java 21と `keytool`、取得済みのMaven依存ファイルが必要です。事前に通常の `verify` を一度実行し、ローカルのMySQLコンテナ `project_management_app-db-1` を起動して、`kumitate`、`kumitate_day2_validation`、`kumitate_day2_fresh_validation` の各DBに `users`・`projects`・`tasks` の3表を用意してください。

スクリプトは一時的なMySQLコンテナ、テスト用DB・データ・TLS証明書・Javaの信頼設定を作り、既存3 DBから表定義だけを読み取って比較します。テストの書き込み先を一時環境に限定し、既存DBのデータを変更しない仕組みです。通常終了時とエラー時に一時環境を後片付けしますが、強制終了や後片付け失敗時は残る場合があります。識別を確認せず削除しないでください。旧手順の `.env.test-db` と `.env.test-credentials` は不要です。

## 公開環境・運用方法

Render Free Web ServiceとTiDB Cloud Starterを使用し、双方のリージョン（設置地域）はSingaporeです。GitHubの `main` ブランチを公開対象とし、Dockerと公開用 `prod` プロファイル（設定の切替）で実行します。稼働確認の `/healthz` は認証不要です。

公開環境ではBasic認証（共通の認証情報による入口）とアプリ内ログインを使用し、CSRF対策（意図しない操作要求の防止）を適用しています。DB接続はTLSで暗号化し、証明書とホスト名を検証します。DB管理用とアプリ接続用のユーザーを分け、後者に必要最小限の権限を付与し、TiDB Cloudで接続元を制限しています。

新規表の照合順序（文字の比較方法）は `utf8mb4_0900_ai_ci`、公開DB接続の時刻は日本時間（UTC+9）です。SQLの自動初期化は無効です。既存表の定義は自動変更されません。

環境変数（実行環境から渡す設定）は名前と役割のみを示します。値は安全に管理し、Gitやログに記録しません。

| 区分 | 名前 | 役割 |
| --- | --- | --- |
| 通常運用 | `SPRING_PROFILES_ACTIVE` | `prod` の選択 |
| 通常運用 | `SPRING_DATASOURCE_URL` | DB接続先 |
| 通常運用 | `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | アプリ接続用DBユーザーの認証情報 |
| 通常運用 | `APP_AUTH_USERNAME` / `APP_AUTH_PASSWORD` | Basic認証の認証情報 |
| Renderが設定 | `PORT` | アプリの待受ポート |
| 初期作成時のみ | `KUMITATE_INITIAL_ADMIN_ENABLED` | 初期管理者作成の有効化 |
| 初期作成時のみ | `KUMITATE_INITIAL_ADMIN_USERNAME` / `KUMITATE_INITIAL_ADMIN_NAME` / `KUMITATE_INITIAL_ADMIN_PASSWORD` | 初期管理者のID・表示名・パスワード |

初期管理者は新規の空DBで一度だけ作成し、作成後は一時的な設定と認証情報を削除します。公開済み環境では削除後の通常起動を制作者が確認しました。

無料サービスは休止後の再アクセス時に起動するため、応答まで時間がかかる場合があります。無料枠やサービス条件は変更される可能性があります。コード修正時はローカルで確認・必要なテストを行い、変更をコミットして `main` に反映しGitHubへプッシュします。Render側のデプロイ設定に応じて反映し、結果、`/healthz`、ログイン、変更機能を確認してください。自動デプロイの有無はRender側で確認します。DB構造の変更は既存データへの影響を事前に確認します。

## 今後の課題・改善候補

| 分類 | 課題 |
| --- | --- |
| UX検証 | 対象ユーザーへのヒアリング・操作テスト・業務改善効果の測定、同名担当者の識別 |
| 動作環境 | Safari・スマートフォン実機、日付変更をまたぐ実時間動作の確認 |
| 性能 | 大量データ・同時アクセス・長期稼働、実DBを含む応答、複数年ガントの詳細性能 |
| アクセシビリティ | スクリーンリーダー、入力エラー時のフォーカス・関連付け、Excelの警告色 |
| 運用・保守 | 無料枠の管理、バックアップの評価、依存ライブラリの継続確認・更新、2028年以降の祝日データ更新 |
| 調査・経過観察 | Day 16の原因未特定DB差分、過去に確認されたガント縦線の一部欠落 |

Tomcatの残存リスクと公式資料間の記載差は引き続き評価が必要です。過去の依存関係検査で検出がなかったことは現在の安全性を保証しません。公開時のローカルDB影響確認では、全レコードの変更前後の完全一致までは確認していません。複数サーバーや共有セッションでの運用には共通のセッション失効管理が必要です。詳細は[品質管理報告書](documents/Kumitate_quality_report.html)と[開発計画](DEVELOPMENT_PLAN.md)を参照してください。

## 関連資料

- [企画提案書](documents/Kumitate_proposal.html)・[市場調査](documents/Kumitate_Market_Research.html)
- [仕様書 v1.5](documents/Kumitate_仕様書_v1.5.html)・[DB設計書 v1.2・ER図](documents/Kumitate_DB_design_v1.2.html)
- [完成版サイトマップ](documents/Kumitate_sitemap_final.html)・[デザインガイド](documents/Kumitate_design_guideline_final.html)
- [品質管理報告書](documents/Kumitate_quality_report.html)・[制作成果概要](documents/Kumitate_project_summary.html)・[テスト報告書](documents/Kumitate_テスト報告書.html)
- [開発計画・工程記録](DEVELOPMENT_PLAN.md)

HTML資料はGitHub上ではソース表示となる場合があります。リポジトリをローカルに置き、ブラウザで開くとレイアウトを確認できます。
