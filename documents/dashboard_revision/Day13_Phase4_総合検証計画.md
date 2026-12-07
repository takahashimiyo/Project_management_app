# Day 13 Phase 4 総合検証計画

2026-12-07 最終対応後の検証結果・本人承認・未検証の正式延期は[総合検証結果](Day13_Phase4_総合検証結果.md)を参照。以下は作成時点の計画と基準を維持する。

2026-12-07作成。目的はPhase 1〜3の既存機能を業務シナリオとして連携検証し、安全性と未検証範囲を記録すること。新機能追加は行わず、確定済み仕様内の不具合のみ最小限修正する。本人確認・正式承認まではコミットしない。

基準は `d83e9e6ccb4e638cf9caee83986014e06a178256`、main・origin/main・GitHub main一致、作業開始時クリーン。src/main・src/test全ファイルとpom.xml計91件の生バイト照合値は前後とも `47ff85c8d19e9957d648ed47debe4fa06e922703fc33be3305736c85b7138834`。各パスと各SHA-256をパス順にLF連結しpom.xmlを末尾としてUTF-8で再ハッシュ。Git正規化とは区別。Java 21.0.12.1、Maven Wrapper配布3.10.0、Spring Boot 4.0.8、MyBatis 4.0.1、MySQL 8.0.46、Compose MySQL 8.0、127.0.0.1:3306。時刻はAsia/Tokyo。認証情報を含む環境ファイルの完全一致は確認しない。

基準 `clean verify` は分離DB `kumitate_day2_validation` で95件成功・失敗0・エラー0・スキップ0、BUILD SUCCESS（10:15 JST）。5つの既存DB・制約・スキーマ比較・分離トランザクション・ガント性能フラグを有効化し、実接続先のテストも成功。`target/surefire-reports/` は次のcleanで上書きされる。開発DBは既存行を保護し、検証用書き込みは分離DBのトランザクション内で行う。開発DBの回帰を行う場合はテストの安全性と前後の行・定義・索引・採番を確認する。DB初期化や採番値の復元はしない。

| 要件ID | 検証分類 | 仕様・要件 | 検証方法 | 前提条件 | 期待結果 | 優先度 | 対応テスト |
|---|---|---|---|---|---|---|---|
| P4-BASE-01 | 基準 | コミット・95件・接続先 | Git・ハッシュ・実DB | 指定分離DB | 基準一致・95成功 | 必須 | DatabaseConnectionTest等 |
| P4-E2E-01 | シナリオ1・2 | 案件・4タスク・進捗・完了制限と取消 | 分離DB MockMvc・DB | トランザクション | 25→50→100%、完了日時・画面一致 | 必須 | 新規連携検証、TaskDatabaseTest |
| P4-E2E-02 | シナリオ3 | 納期・担当・一覧条件 | 固定境界と画面 | 分離DB | 件数・条件一致 | 必須 | ListFilterDatabaseTest等 |
| P4-USER-01 | シナリオ4 | ユーザー・担当・権限 | 既存実DBとMockMvc | テスト利用者 | 制約と権限維持 | 必須 | UserManagementDatabaseTest等 |
| P4-SEC-01 | シナリオ5・安全性 | 不正操作・CSRF・XSS・SQL | 既存・追加検証 | テストデータ | 拒否・エスケープ | 必須 | 各ControllerTest・DatabaseConstraintsTest |
| P4-AUTH-01 | 認証・認可 | 管理者・一般・未認証・セッション | 自動 | Spring Security | 許可・拒否・失効 | 必須 | HomeControllerTest・SessionExpirationTest |
| P4-PROJ-01 | 案件 | 登録・編集・削除制限 | 実DB MockMvc | ロールバック | ルール通り | 必須 | ProjectDatabaseTest |
| P4-TASK-01 | タスク | CRUD・完了日時・担当変更 | 実DB MockMvc | ロールバック | 状態・日時整合 | 必須 | TaskDatabaseTest |
| P4-GANTT-01 | ガント | 表示期間・バー・担当 | 自動・本人 | 実データ | 日付・状態一致 | 必須 | GanttChartTest・TaskDatabaseTest |
| P4-DASH-01 | ダッシュボード | 集計・日付・本人・進捗 | 自動・本人 | 東京日付 | 一覧と一致 | 必須 | DashboardServiceTest・DashboardMapperDatabaseTest |
| P4-FILTER-01 | 絞り込み | AND・URL・0件・400 | 自動・本人 | 認証 | 条件と件数一致 | 必須 | ListFilterControllerTest・ListFilterDatabaseTest |
| P4-DB-01 | DB制約・保全 | 制約・参照・既存データ保全 | 実DB・前後指紋 | 安全なテスト | 行・定義・索引一致 | 必須 | DatabaseConstraintsTest |
| P4-REG-01 | 回帰 | 両DBの最終テスト | clean verify | 安全確認 | 失敗・エラー0 | 必須 | 既存95と追加分 |
| P4-UI-01 | デザイン | 承認済みPhase 3 | 静的・本人 | 5画面幅 | 視覚・操作維持 | 高 | 本人確認 |
| P4-RESP-01 | レスポンシブ | 1440/1024/768/375/320 | ブラウザ・本人 | 環境利用可 | 情報欠落なし | 高 | 本人確認 |
| P4-BROWSER-01 | 互換性 | Chrome・Edge・Safari・実機 | 利用可能環境・本人 | ブラウザ/実機 | 未検証を区別 | 高 | 本人確認 |
| P4-A11Y-01 | 操作性 | キーボード・ラベル・色以外 | 静的・本人 | 実ブラウザ | 操作可能 | 高 | 本人確認 |
| P4-PERF-01 | 性能 | SQL回数・大規模 | 安全な範囲で計測 | 分離DB | 条件・限界を記録 | 中 | 既存GanttBenchmark |
| P4-FAULT-01 | 障害・競合 | 停止・通信・同時更新 | 安全性評価後に実施 | 他環境に影響しない | 未実施は明記 | 中 | 専用環境要否を評価 |
| P4-DOC-01 | 記録 | 受入判定・証跡・確認手順 | 資料作成 | 実測 | 未検証を合格にしない | 必須 | 結果資料 |

優先順位は基準と安全性、業務連携・認証・DB、UI・互換性、性能・障害の順。既存95件を重複させず、不足する横断シナリオを追加する。承認済み仕様書・DB設計・カンプ・Phase 1〜3結果は変更対象外。ブラウザは利用可能な既存環境のみ、スクリーンショットは非Git管理領域とし、利用不可なら未実施と記録。障害・競合は既存DBや稼働環境に影響しない方法が確認できない場合は未実施とする。重大な基準不一致、接続先不明、保全不能、認可不備、データ損失、重大な仕様矛盾では停止し報告する。Phase 4・Day 13の正式完了は本人による確認と承認後。
