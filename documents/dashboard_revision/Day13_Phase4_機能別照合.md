# Phase 4 仕様機能一覧の個別照合

2026-12-07 最終対応：本人の正式決定（既存仕様差5点、エラー文言7種類、ユーザー登録画面の差）およびR-15実測・受入判定案は[総合検証結果](Day13_Phase4_総合検証結果.md)を参照。以下の照合表は当時の証跡として維持する。

仕様書03章のF01〜F61を1行ずつ抽出した機能単位の対応表。表中の自動検証は代表証跡を示し、画面の視覚、細かな全入力・全章の逐条照合を保証しない。Should/Could分類は仕様書のまま。

| 要件・分類・画面 | 確定済み概要 | 現行実装・代表証跡 | 判定・差異 |
|---|---|---|---|
| F01 ログイン / Must / S01 | ユーザー認証 | SecurityConfig・HomeControllerTest・SessionExpirationTest | 主要自動確認 |
| F02 ログアウト / Must / 共通ヘッダー | 認証状態解除 | SecurityConfig・HomeControllerTest・SessionExpirationTest | 主要自動確認 |
| F03 権限管理 / Must / 全画面 | 操作権限の制御 | SecurityConfig・HomeControllerTest・SessionExpirationTest | 主要自動確認 |
| F04 ユーザー一覧 / Must / S11 | 登録ユーザー表示 | UserController・Phase4UserJourneyDatabaseTest・UserManagementServiceTest | 主要自動確認 |
| F05 ユーザー詳細 / Must / S12 | 基本情報表示 | UserController・Phase4UserJourneyDatabaseTest・UserManagementServiceTest | 主要自動確認 |
| F06 ユーザー登録 / Must / S13 | 新規ユーザー追加 | UserController・Phase4UserJourneyDatabaseTest・UserManagementServiceTest | 主要自動確認 |
| F07 ユーザー編集 / Must / S14 | 情報・権限変更 | UserController・Phase4UserJourneyDatabaseTest・UserManagementServiceTest | 本人の今回の決定：管理者がID変更可能、変更後セッション失効。仕様書・DB設計との差は決定記録を優先 |
| F08 ユーザー削除 / Must / S12 | アカウント削除 | UserController・Phase4UserJourneyDatabaseTest・UserManagementServiceTest | 主要自動確認 |
| F09 プロジェクト状況表示 / Must / S02 | 状態別件数 | DashboardService・DashboardMapperDatabaseTest・HomeControllerTest | 自動確認・実画面待ち |
| F10 タスク状況表示 / Must / S02 | 状態別件数 | DashboardService・DashboardMapperDatabaseTest・HomeControllerTest | 自動確認・実画面待ち |
| F11 直近の納期表示 / Should / S02 | 7日以内の未完了タスク | DashboardService・DashboardMapperDatabaseTest・HomeControllerTest | 自動確認・実画面待ち |
| F12 納期超過表示 / Should / S02 | 期限超過の未完了タスク | DashboardService・DashboardMapperDatabaseTest・HomeControllerTest | 自動確認・実画面待ち |
| F13 自分のタスク表示 / Should / S02 | 本人担当の未完了タスク | DashboardService・DashboardMapperDatabaseTest・HomeControllerTest | 自動確認・実画面待ち |
| F14 進捗グラフ表示 / Could / S02 | 案件別進捗率 | DashboardService・DashboardMapperDatabaseTest・HomeControllerTest | 自動確認・実画面待ち |
| F15 プロジェクト一覧 / Must / S03 | 案件一覧 | ProjectController・ProjectDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F16 プロジェクト詳細 / Must / S04 | 基本情報・関連タスク | ProjectController・ProjectDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F17 プロジェクト登録 / Must / S05 | 案件追加 | ProjectController・ProjectDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F18 プロジェクト編集 / Must / S06 | 案件更新 | ProjectController・ProjectDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F19 プロジェクト削除 / Must / S04 | 案件削除 | ProjectController・ProjectDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F20 ステータス管理 / Must / S06 | 案件の状態変更 | ProjectController・ProjectDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F21 進捗率表示 / Must / S04 | 完了タスクの割合 | ProjectController・ProjectDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F22 プロジェクト検索 / Should / S03 | キーワード検索 | 現行一覧・Controller | Should/Could未実装・後続候補 |
| F23 プロジェクト絞り込み / Should / S03 | 担当者・状態 | ProjectController・ListFilterDatabaseTest | Day 13採用の状態条件のみ。他の条件は後続候補 |
| F24 プロジェクトソート / Should / S03 | 納期等で並べ替え | 現行一覧・Controller | Should/Could未実装・後続候補 |
| F25 ページネーション / Should / S03 | 案件一覧の分割 | 現行一覧・Controller | Should/Could未実装・後続候補 |
| F26 CSV出力 / Could / S03 | 案件情報出力 | 現行一覧・Controller | Should/Could未実装・後続候補 |
| F27 タスク一覧 / Must / S07 | 作業一覧 | TaskController・TaskDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F28 タスク詳細 / Must / S08 | 作業情報表示 | TaskController・TaskDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F29 タスク登録 / Must / S09 | 案件に紐づく作業追加 | TaskController・TaskDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F30 タスク編集 / Must / S10 | 作業更新 | TaskController・TaskDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F31 タスク削除 / Must / S08 | 作業削除 | TaskController・TaskDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F32 担当者設定 / Must / S09・S10 | 担当ユーザー指定 | TaskController・TaskDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F33 納期設定 / Must / S09・S10 | 期限指定 | TaskController・TaskDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F34 ステータス管理 / Must / S10 | 作業の状態変更 | TaskController・TaskDatabaseTest・Phase4WorkflowDatabaseTest | 主要自動確認 |
| F35 優先順位設定 / Should / S09・S10 | 高・中・低 | 現行一覧・TaskForm | Should/Could未実装・後続候補 |
| F36 タスク検索 / Should / S07 | キーワード検索 | 現行一覧・TaskForm | Should/Could未実装・後続候補 |
| F37 タスク絞り込み / Should / S07 | 案件・担当者・状態等 | TaskController・ListFilterDatabaseTest | Day 13採用の状態・担当・納期のみ。他の条件は後続候補 |
| F38 タスクソート / Should / S07 | 納期等で並べ替え | 現行一覧・TaskForm | Should/Could未実装・後続候補 |
| F39 ページネーション / Should / S07 | 作業一覧分割 | 現行一覧・TaskForm | Should/Could未実装・後続候補 |
| F40 CSV出力 / Could / S07 | 作業情報出力 | 現行一覧・TaskForm | Should/Could未実装・後続候補 |
| F41 ファイルアップロード / Could / S08 | 制作資料添付 | 現行一覧・TaskForm | Should/Could未実装・後続候補 |
| F42 メール通知 / Could / 全体 | 期限接近・担当変更通知 | 現行一覧・TaskForm | Should/Could未実装・後続候補 |
| F43 コメント登録 / Could / S08 | 申し送り記録 | 現行一覧・TaskForm | Should/Could未実装・後続候補 |
| F44 バリデーション / Must / 入力画面 | 入力値検証 | Form・Controller・Phase4UserJourneyDatabaseTest | 代表条件の自動確認 |
| F45 エラーメッセージ / Must / 全画面 | 失敗の案内 | Controller・ListFilterControllerTest | 代表エラー確認、全メッセージは未照合 |
| F46 処理完了メッセージ / Must / 全画面 | 成功の案内 | Controller flash属性・ControllerTest | 代表操作の自動確認 |
| F47 削除確認 / Must / 詳細画面 | 誤削除防止 | 詳細テンプレートのdialog・ControllerTest | HTML確認・実操作待ち |
| F48 ナビゲーション / Must / 共通 | 画面間移動 | fragments/layout・各Controller | HTML確認・実操作待ち |
| F49 エラーページ / Should / S15〜S17 | 独自403・404・500画面 | Spring BootのHTTPエラー処理 | 独自画面はShould未実装 |
| F50 レスポンシブ対応 / Should / 全体 | 画面幅に応じた表示 | app.css・Phase 3本人承認 | 今回の実画面待ち |
| F51 ガントチャート表示 / Must / S04（ガントチャートタブ） | 案件別のタスク期間を日単位で表示 | GanttChart・ProjectControllerTest・TaskDatabaseTest | 自動確認・描画は本人待ち。0件文言は今回本人が現行維持と決定 |
| F52 ステータス別色分け / Must / S04 | 未着手・進行中・完了を色と文字で区別 | GanttChart・ProjectControllerTest・TaskDatabaseTest | 自動確認・描画は本人待ち。0件文言差は別記 |
| F53 現在日表示 / Must / S04 | 表示期間内の今日を縦線で表示 | GanttChart・ProjectControllerTest・TaskDatabaseTest | 自動確認・描画は本人待ち。0件文言差は別記 |
| F54 タスク詳細への遷移 / Must / S04 → S08 | タスク名またはバーから詳細へ | GanttChart・ProjectControllerTest・TaskDatabaseTest | 自動確認・描画は本人待ち。0件文言差は別記 |
| F55 データ連動 / Must / S04 | 登録・編集・削除後の最新データを反映 | GanttChart・ProjectControllerTest・TaskDatabaseTest | 自動確認・描画は本人待ち。0件文言差は別記 |
| F56 表示期間切り替え / Should / S04 | 週・月単位の表示切替 | 現行scheduleテンプレート | Should/Could未実装・後続候補 |
| F57 担当者別絞り込み / Should / S04 | 担当者による表示対象の絞り込み | 現行scheduleテンプレート | Should/Could未実装・後続候補 |
| F58 複数案件ガントチャート / Should / S18（追加案） | 複数案件を横断表示 | 現行scheduleテンプレート | Should/Could未実装・後続候補 |
| F59 マイルストーン設定 / Could / S04 | 重要工程の節目を表示 | 現行scheduleテンプレート | Should/Could未実装・後続候補 |
| F60 ドラッグ＆ドロップ / Could / S04 | バー操作による日程変更 | 現行scheduleテンプレート | Should/Could未実装・後続候補 |
| F61 タスク依存関係 / Could / S04 | 前後の作業関係を表示 | 現行scheduleテンプレート | Should/Could未実装・後続候補 |

## DB設計書04章：基本3表の列

2026-12-07、分離DB information_schema を読み取り、データ型・NULL可否・既定値を列ごとに照合。明示的なDEFAULTなしと情報スキーマ上のNULL表示は区別できない。CHECK・FK・索引は既存DatabaseConstraintsTest・schema.sql・前回実DB比較を参照し、この列表だけでは検証しない。

| 列 | 設計：型・NULL・既定 | 実DB：型・NULL・既定 | 判定 |
|---|---|---|---|
| users.id | BIGINT / 不可 / — | bigint / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| users.username | VARCHAR(50) / 不可 / — | varchar(50) / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| users.name | VARCHAR(50) / 不可 / — | varchar(50) / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| users.email | VARCHAR(254) / 可 / NULL | varchar(254) / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| users.password_hash | VARCHAR(255) / 不可 / — | varchar(255) / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| users.role | VARCHAR(20) / 不可 / USER | varchar(20) / 不可 / USER | 一致（NULLの限界あり） |
| users.created_at | DATETIME / 不可 / CURRENT_TIMESTAMP | datetime / 不可 / CURRENT_TIMESTAMP | 一致（NULLの限界あり） |
| users.updated_at | DATETIME / 不可 / CURRENT_TIMESTAMP | datetime / 不可 / CURRENT_TIMESTAMP | 一致（NULLの限界あり） |
| users.created_by | BIGINT / 可 / NULL | bigint / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| users.updated_by | BIGINT / 可 / NULL | bigint / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.id | BIGINT / 不可 / — | bigint / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.name | VARCHAR(100) / 不可 / — | varchar(100) / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.client_name | VARCHAR(100) / 可 / NULL | varchar(100) / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.manager_id | BIGINT / 不可 / — | bigint / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.start_date | DATE / 不可 / — | date / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.due_date | DATE / 不可 / — | date / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.status | VARCHAR(20) / 不可 / NOT_STARTED | varchar(20) / 不可 / NOT_STARTED | 一致（NULLの限界あり） |
| projects.description | VARCHAR(1000) / 可 / NULL | varchar(1000) / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.created_at | DATETIME / 不可 / CURRENT_TIMESTAMP | datetime / 不可 / CURRENT_TIMESTAMP | 一致（NULLの限界あり） |
| projects.updated_at | DATETIME / 不可 / CURRENT_TIMESTAMP | datetime / 不可 / CURRENT_TIMESTAMP | 一致（NULLの限界あり） |
| projects.created_by | BIGINT / 可 / NULL | bigint / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| projects.updated_by | BIGINT / 可 / NULL | bigint / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.id | BIGINT / 不可 / — | bigint / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.project_id | BIGINT / 不可 / — | bigint / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.name | VARCHAR(100) / 不可 / — | varchar(100) / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.assignee_id | BIGINT / 不可 / — | bigint / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.start_date | DATE / 不可 / — | date / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.due_date | DATE / 不可 / — | date / 不可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.status | VARCHAR(20) / 不可 / NOT_STARTED | varchar(20) / 不可 / NOT_STARTED | 一致（NULLの限界あり） |
| tasks.priority | VARCHAR(10) / 可 / MEDIUM | varchar(10) / 可 / MEDIUM | 一致（NULLの限界あり） |
| tasks.description | VARCHAR(1000) / 可 / NULL | varchar(1000) / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.completed_at | DATETIME / 可 / NULL | datetime / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.created_at | DATETIME / 不可 / CURRENT_TIMESTAMP | datetime / 不可 / CURRENT_TIMESTAMP | 一致（NULLの限界あり） |
| tasks.updated_at | DATETIME / 不可 / CURRENT_TIMESTAMP | datetime / 不可 / CURRENT_TIMESTAMP | 一致（NULLの限界あり） |
| tasks.created_by | BIGINT / 可 / NULL | bigint / 可 / NULL/明示なし | 一致（NULLの限界あり） |
| tasks.updated_by | BIGINT / 可 / NULL | bigint / 可 / NULL/明示なし | 一致（NULLの限界あり） |

## DB設計書05〜07章：初期索引・制約

2026-12-07に分離DBのinformation_schemaを読み取り、設計書の「初期」索引17件の名前・列順・一意性を確認した。追加候補・機能導入時の索引は初期Mustに含めない。

| 表 | 初期索引・列 | 実DB |
|---|---|---|
| users | PRIMARY(id)、uk_users_username(username・一意) | 一致 |
| users | idx_users_created_by(created_by)、idx_users_updated_by(updated_by) | 一致 |
| projects | PRIMARY(id)、idx_projects_manager_due(manager_id, due_date) | 一致 |
| projects | idx_projects_due_date(due_date)、idx_projects_status_due(status, due_date) | 一致 |
| projects | idx_projects_created_by(created_by)、idx_projects_updated_by(updated_by) | 一致 |
| tasks | PRIMARY(id)、idx_tasks_project_start(project_id, start_date, due_date) | 一致 |
| tasks | idx_tasks_assignee_due(assignee_id, due_date)、idx_tasks_status_due(status, due_date) | 一致 |
| tasks | idx_tasks_due_date(due_date)、idx_tasks_created_by(created_by)、idx_tasks_updated_by(updated_by) | 一致 |

CHECKは7件すべて有効：users.role、projectsの期間・status、tasksの期間・status・priority・完了日時。状態と権限・優先度の許可値、開始日≦納期、完了時のみ日時があることの式をschema.sqlと照合。外部キー9件は、案件担当者・タスクの親案件と担当者は削除/更新RESTRICT、3表の作成者・更新者は削除SET NULL・更新RESTRICTで参照先も一致。重複ID、CHECK違反、外部キーは既存DatabaseConstraintsTestでも検証。列の初期値と実際の既存データは区別し、初期データの再投入は行っていない。業務ルールのうち最後の管理者保護などはDB制約ではなくService側で検証する。

## 仕様書セキュリティ項目 SEC01〜SEC18

| 要件 | 実装・証跡 | 判定・残り |
|---|---|---|
| SEC01 認証 | SecurityConfig、実DBログインのPhase4UserJourneyDatabaseTest | 自動確認 |
| SEC02 認可 | SecurityConfig、Phase4AuthorizationDatabaseTest、今回R01・R02 | 自動確認 |
| SEC03 BCrypt | BCryptPasswordEncoder、UserManagementDatabaseTest | 自動確認 |
| SEC04 CSRF | SecurityConfig、今回R03 | 自動確認 |
| SEC05 XSS | th:text、入力表示のProject/TaskDatabaseTest、th:utextとinnerHTMLの検索 | 代表箇所・静的確認。全文脈の監査ではない |
| SEC06 SQL注入 | MyBatis `#{...}`・`${...}`検索、ListFilterControllerTest、今回R14 | 代表箇所・静的確認。任意ソートは未実装 |
| SEC07 セッション | 30分、SessionExpirationTest、今回パスワード変更後失効 | 自動確認。ログアウト・削除・権限変更は既存個別テストを参照 |
| SEC08 固定化 | SecurityConfig.changeSessionId、HomeControllerTest | 自動確認 |
| SEC09 Cookie | application.propertiesとlocalHttpSessionCookieAndCacheHeaders | ローカルHTTPでHttpOnly・SameSite実測。実HTTPSのSecure未確認 |
| SEC10 入力値 | Form・Controller・今回R04、R08〜R14 | 代表正常・異常の自動確認 |
| SEC11 公開環境のHTTPS | ローカルHTTP、Secure既定false | 公開環境未構築・未検証。公開前に要確認 |
| SEC12 エラー | application.propertiesでメッセージとスタックトレース非表示、一覧エラーは固定文言 | 静的確認。全異常経路の実画面は未検証 |
| SEC13 機密 | 環境変数・Git除外設定、パスワード表示抑制テスト | 代表箇所確認。全履歴の機密監査は未実施 |
| SEC14 キャッシュ | localHttpSessionCookieAndCacheHeaders | ログイン画面のno-store実測。認証後画面・戻る操作は未確認 |
| SEC15 試行回数制限 | Should | 未実装・対応時期は本人判断 |
| SEC16 セキュリティログ | Should、MapperログINFO | 全種類・全出力の監査は未実施 |
| SEC17 CSP等 | Should、標準セキュリティヘッダー | 実レスポンス・CSP詳細未検証 |
| SEC18 ファイル | Couldの添付機能実装時にMust | 添付機能未実装のため現在対象外 |

## 仕様書04章・サイトマップ：画面とルート

ルートはControllerのMappingとSecurityConfigを基準に照合。各行の自動確認は代表テストであり、画面デザインの本人確認や記載された画面内の各文言・リンクすべての網羅を意味しない。

| ID・画面 | 仕様・現行ルート | 権限・証跡 | 差異・残り |
|---|---|---|---|
| S01 ログイン | GET/POST `/login` | 全員・HomeControllerTest | 実ブラウザ待ち |
| S02 ダッシュボード | GET `/dashboard` | 認証済み・HomeControllerTest | Phase 3の5幅再確認待ち |
| S03 案件一覧 | GET `/projects` | 認証済み・ListFilterControllerTest | Day 13は状態条件を採用、実画面待ち |
| S04 案件詳細・ガント | GET `/projects/{id}`、`?tab=gantt`、`/schedule` | 認証済み・ProjectControllerTest、TaskDatabaseTest | サイトマップの別ルートも対応。0件文言は本人が現行を正式選択 |
| S05 案件登録 | GET `/projects/new`、POST `/projects` | 管理者・ProjectDatabaseTest | 実画面待ち |
| S06 案件編集 | GET `/projects/{id}/edit`、POST同URL | 管理者・ProjectDatabaseTest | 仕様書の保存先は`/update`だが、本人が現行`/edit`の維持を正式決定 |
| S07 タスク一覧 | GET `/tasks` | 認証済み・ListFilterDatabaseTest | Day 13の状態・担当・納期を採用、実画面待ち |
| S08 タスク詳細 | GET `/tasks/{id}` | 認証済み・TaskDatabaseTest | 実画面待ち |
| S09 タスク登録 | GET `/tasks/new`、POST `/tasks` | 認証済み・TaskDatabaseTest | 実画面待ち |
| S10 タスク編集 | GET `/tasks/{id}/edit`、POST `/tasks/{id}/update` | 認証済み・TaskDatabaseTest | 実画面待ち |
| S11 ユーザー一覧 | GET `/users` | 管理者・Phase4UserJourneyDatabaseTest | 実画面待ち |
| S12 ユーザー詳細・削除 | GET `/users/{id}`、POST `/users/{id}/delete` | 管理者・Phase4UserJourneyDatabaseTest | 実画面待ち |
| S13 ユーザー登録 | GET `/users/new`、POST `/users` | 管理者・Phase4UserJourneyDatabaseTest | 実画面待ち |
| S14 ユーザー編集 | GET `/users/{id}/edit`、POST `/users/{id}/update` | 管理者・Phase4UserJourneyDatabaseTest | ID変更は本人が現行維持を決定 |
| パスワード変更 | GET/POST `/users/{id}/password` | 管理者・Phase4UserJourneyDatabaseTest | 自身の変更は別途既存テスト |
| S15〜17 エラー | 403/404/500 | HTTP処理はSpring Security等 | 独自画面はShould、公開環境のエラー画面未検証 |
| S18 複数案件ガント | 未実装 | Should | 後続候補 |

サイトマップは構想段階の工程テンプレート・公開サイト等を含み、Must対象として扱わない。承認済みワイヤー・カンプの視覚的な寸法、フォント、色、幅ごとの崩れ、操作性は本人ブラウザ確認待ち。共通UIと5つのデザイン決定はPhase 3正式完了記録を参照。

## 仕様書05〜08章：入力項目・検証の詳細照合

仕様書の必須・任意と入力範囲を、該当Form、Controller、テンプレートおよび既存テストに対応付けた。表示項目は上記S01〜S14の画面表と併せて参照する。コードの静的確認はすべての値の実行試験を意味しない。今回の「本人決定」は承認済み原本の記載より優先する。

| 要件ID | 資料・項目 | 要件 | 実装・証跡 | 判定・残作業 |
|---|---|---|---|---|
| IN-A01 | 05章 username | 1〜50文字・英数字等・小文字化 | LoginValidationFilter、HomeControllerTest | 自動確認 |
| IN-A02 | 05章 password | 必須・UTF-8 1〜72バイト・大小文字維持 | LoginValidationFilter、HomeControllerTest | 自動確認 |
| IN-P01 | 06章 name | 必須・空白不可・100文字 | ProjectForm、ProjectController.validate、ProjectControllerTest | 自動確認 |
| IN-P02 | 06章 clientName | 任意・100文字 | ProjectForm・validate・form.html | 静的確認 |
| IN-P03 | 06章 managerId | 必須・登録ユーザー | ProjectForm・validate、Phase4UserJourneyDatabaseTest R08 | 実DB自動確認 |
| IN-P04 | 06章 startDate | 必須・日付 | ProjectForm、ProjectControllerTest | 自動確認 |
| IN-P05 | 06章 dueDate | 必須・開始日以降 | ProjectForm・validate、R08 | 実DB自動確認 |
| IN-P06 | 06章 status | 必須・3値・初期未着手 | ProjectForm、validate、formメソッド、ProjectControllerTest | 自動・静的確認 |
| IN-P07 | 06章 description | 任意・1000文字 | ProjectForm・validate、ProjectControllerTest | 自動・静的確認 |
| IN-T01 | 07章 projectId | 必須・未完了案件・登録後変更不可 | TaskForm・TaskService、TaskDatabaseTest、R13 | 自動確認 |
| IN-T02 | 07章 name | 必須・空白不可・100文字 | TaskForm・TaskController.validate、TaskControllerTest、R11 | 自動確認 |
| IN-T03 | 07章 assigneeId | 必須・登録ユーザー | TaskForm・validate・TaskService、R11 | 実DB自動確認 |
| IN-T04 | 07章 startDate | 必須・案件開始日以降 | TaskForm・TaskService、R11・R12 | 実DB自動確認 |
| IN-T05 | 07章 dueDate | 必須・開始日以降・案件納期以前 | TaskForm・validate・TaskService、R11 | 実DB自動確認 |
| IN-T06 | 07章 status | 必須・3値・初期未着手 | TaskController.form・validate、TaskControllerTest | 自動・静的確認 |
| IN-T07 | 07章 priority | HIGH/MEDIUM/LOW・任意（Should） | tasks.priorityはDB保持、入力UIは未実装 | 後続候補。Day 13は表示・並びのみ |
| IN-T08 | 07章 description | 任意・1000文字 | TaskForm・validate、TaskControllerTest | 自動・静的確認 |
| IN-U01 | 08章 username | 必須・50文字・重複不可 | UserForm・UserController・R04 | 自動確認。登録後変更は本人が可能と決定 |
| IN-U02 | 08章 name | 必須・空白不可・50文字 | UserForm・UserControllerTest | 自動確認 |
| IN-U03 | 08章 email | 任意・メール形式・254文字 | UserForm・UserControllerTest | 自動確認 |
| IN-U04 | 08章 role | 必須・ADMIN/USER | UserForm・UserControllerTest | 本人決定：新規画面は未選択。DB既定値USERと区別 |
| IN-U05 | 08章 password | 登録時8文字以上・UTF-8 72バイト以内 | UserController・UserControllerTest | 自動確認。編集時の変更はDay 6承認の専用画面 |
| IN-U06 | 08章 passwordConfirm | 変更・登録時に一致 | 現行の登録項目名はpasswordConfirmation、変更画面はconfirmation。UserControllerTest | 一致検証は自動確認。送信名の差について本人は今回、現行の名前を正式に維持すると決定 |
| IN-U07 | Day 6 password | 本人変更時に現在パスワードを検証 | password.html・UserManagementServiceTest | 自動確認 |
| IN-U08 | Day 6 password | 他者変更は管理者・変更後セッション失効 | SecurityConfig・Phase4UserJourneyDatabaseTest | 実DB自動確認 |

## 仕様書05〜08・15章：操作・異常系

| 要件ID | 参照資料・節 | 要件 | 実装・証跡 | 判定・残作業 |
|---|---|---|---|---|
| FL-01 | 05章 正常 | 認証後ダッシュボード、ログアウトで失効 | HomeControllerTest・SecurityConfig | 自動確認 |
| FL-02 | 05章 異常 | 形式不正は項目エラー、認証失敗は共通文言 | LoginValidationFilter・HomeControllerTest | 自動確認 |
| FL-03 | 06章 正常 | 案件CRUDは管理者のみ、納期順 | SecurityConfig・ProjectDatabaseTest・ProjectMapper | 自動・静的確認 |
| FL-04 | 06章 状態 | 未完了タスクがあれば完了拒否、手動完了 | ProjectService・Phase4WorkflowDatabaseTest | 実DB自動確認 |
| FL-05 | 06章 期間 | 変更で既存タスクが期間外になれば拒否 | ProjectService・R09 | 実DB全表不変を確認 |
| FL-06 | 06章 削除 | タスクあり案件の削除拒否 | ProjectService・R10 | 実DB全表不変を確認 |
| FL-07 | 07章 正常 | 両権限でタスク登録・編集、削除は管理者 | SecurityConfig・Phase4AuthorizationDatabaseTest | 自動確認 |
| FL-08 | 07章 親案件 | 完了親への変更と親変更を拒否 | TaskService・R13・TaskDatabaseTest | 自動確認 |
| FL-09 | 07章 完了日時 | 完了時設定・維持、取消時解除 | TaskMapper・TaskDatabaseTest | 実DB自動確認 |
| FL-10 | 08章 重複 | ID重複登録・編集拒否 | UserController・R04 | 実DB全表不変を確認 |
| FL-11 | 08章 削除 | 担当ユーザー・本人・最後の管理者を保護 | UserManagementService、R05〜R07 | 実DB・Service単体確認。最後の管理者はモック |
| FL-12 | 08章 セッション | パスワード等の変更後に対象者失効 | AccountStateFilter・Phase4UserJourneyDatabaseTest | パスワード変更のコミット後を実DB自動確認 |
| FL-13 | 05〜08章 HTTP | 未認証302・認可/CSRF403・対象なし404 | SecurityConfig・R01〜R03・R14 | 自動確認 |
| FL-14 | 05〜08章 DB失敗 | 処理中止・内部情報を表示しない | Serviceのトランザクション、ControllerのDB例外処理、server.error設定 | 静的確認。実DB停止・通信障害注入は未実施 |
| FL-15 | 05〜08章 文言 | 異常時の案内 | 各Controllerの固定メッセージ・form.html | 意味の近い表現差あり。文言の全件一致を保証しない |
| FL-16 | 15章 URL/権限 | 案件別ガントは両ロール閲覧、ID/タブ不正400・不存在404 | ProjectController・ProjectControllerTest | 自動確認 |
| FL-17 | 15章 日付/バー | 東京基準・両端含む日数・状態文字と色・当日線 | GanttChart・GanttChartTest・schedule.html | 計算とHTMLを自動確認、表示操作は本人待ち |
| FL-18 | 15章 同期 | 登録・編集・削除後の再表示で最新値 | TaskDatabaseTest.taskCrudRefreshesGantt | 実DB自動確認 |
| FL-19 | 15章 異常 | データ不整合やDB失敗を0件と誤認しない | GanttChart・DB例外伝播・ProjectControllerTest | 静的・一部自動確認。DB障害実注入は未実施 |
| FL-20 | 15章 0件 | 0件を正常表示 | schedule.html・ProjectControllerTest | 本人決定「関連タスクはありません。」を維持 |

## Day 13確定事項：集計・一覧・デザイン

| 要件ID | 参照・節 | 要件 | 実装・証跡 | 判定・残作業 |
|---|---|---|---|---|
| D13-01 | Phase 1 サマリー | 進行中案件・未完了タスク・本日・超過 | DashboardService・DashboardMapperDatabaseTest | 実DB自動確認 |
| D13-02 | Phase 1 納期 | 東京基準、超過・今日・翌日〜7日・8日境界 | DashboardMapperDatabaseTest.boundariesAndCompletionAcrossYear | 固定日実DB自動確認 |
| D13-03 | Phase 1 優先度 | HIGH→MEDIUM/NULL→LOW→ID | DashboardMapperDatabaseTest.priorityOrderLimitAndNullUnchanged | 実DB自動確認 |
| D13-04 | Phase 1 件数 | 全件数と最大5件は別 | DashboardMapperDatabaseTest.eachTabCountsAllBeforeLimitAndAssigneeAndDateAreCombined | 実DB自動確認 |
| D13-05 | Phase 1 本人 | 認証IDの未完了全期間、最大5件 | DashboardMapperDatabaseTest.mineIsUnfinishedAndIndependentOfDueWindowForEachUser | 実DB自動確認 |
| D13-06 | Phase 1 進捗 | 完了/全件、0件は0%・親を自動完了しない | ProjectService.progress・Phase4WorkflowDatabaseTest | 実DB自動確認 |
| D13-07 | Phase 2 案件 | 状態5択、完了・未完了条件 | ListFilter・ListFilterDatabaseTest | 自動確認 |
| D13-08 | Phase 2 タスク | 状態・担当・納期はAND、due指定は未完了 | ListFilter・ListFilterDatabaseTest | 実DB自動確認 |
| D13-09 | Phase 2 連携 | through7と全期間を区別、条件をURLに引継ぎ | HomeControllerTest.listLinksCarryDashboardConditions | 自動確認・実画面待ち |
| D13-10 | Phase 2 異常 | 不正・重複・矛盾は400、画面内修正 | ListFilterControllerTest.invalidConditionsNeverQueryResults | 自動確認・実画面待ち |
| D13-11 | Phase 2 件数 | 結果件数/閲覧可能な全件、0件は正常 | ListFilterControllerTest.zeroResultAndValidStateAreRendered | 自動確認・実画面待ち |
| D13-12 | Phase 3 共通 | ナビ・PC/SP・一覧カード・5幅 | app.css・Phase 3正式承認 | 前回本人承認済み。今回の実画面は本人待ち |
| D13-13 | Phase 3 決定1 | サマリー色 | dashboard.html・app.css・Phase 3正式承認 | 本人承認済み・今回再確認待ち |
| D13-14 | Phase 3 決定2 | 納期タスクの案件名 | dashboard.html・HomeControllerTest | 自動確認・今回再確認待ち |
| D13-15 | Phase 3 決定3 | 進捗の状態色 | dashboard.html・HomeControllerTest | 自動確認・今回再確認待ち |
| D13-16 | Phase 3 決定4 | 状況カードのリンク右下 | dashboard.html・app.css・Phase 3正式承認 | 本人承認済み・今回再確認待ち |
| D13-17 | Phase 3 決定5 | 本人タスクの案件名 | dashboard.html・HomeControllerTest | 自動確認・今回再確認待ち |

## 仕様書05〜08・15章：エラー条件の個別照合

仕様書のエラー条件48件を抽出し、実装・既存自動検証と対応付けた。コード上の例外処理・共通設定からの静的確認と実DB試験を区別し、正確な文章が異なる場合はその旨を記す。実ブラウザ、実DB停止、全例外型の障害注入は未実施。

| 要件ID | 資料・条件 | 仕様上の処理 | 実装・証跡 | 判定・残作業 |
|---|---|---|---|---|
| ERR-05-01 | 05 章 未入力・形式不正・上限超過 | 該当項目直下にエラー。ユーザーIDのみ保持 | HomeController・LoginValidationFilter・HomeControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-05-02 | 05 章 ID不存在・パスワード不一致 | ユーザーIDまたはパスワードが正しくありません。 | HomeController・LoginValidationFilter・HomeControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-05-03 | 05 章 未認証・期限切れ | ログイン画面へ遷移、再ログイン案内 | HomeController・LoginValidationFilter・HomeControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-05-04 | 05 章 権限不足・CSRF不正 | 403 | HomeController・LoginValidationFilter・HomeControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-05-05 | 05 章 DB障害・内部エラー | 500、内部情報は非表示 | HomeController・LoginValidationFilter・HomeControllerTest | 静的・一部自動確認。実障害注入は未実施 |
| ERR-05-06 | 05 章 ログアウト失敗 | 再操作を案内し、成功したとは表示しない | HomeController・LoginValidationFilter・HomeControllerTest | 静的・一部自動確認。実障害注入は未実施 |
| ERR-06-01 | 06 章 必須未入力 | 該当項目を入力・選択してください。 | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-06-02 | 06 章 文字数・形式・選択値不正 | 項目ごとの制限を案内し同画面再表示 | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-06-03 | 06 章 対象なし | 404、対象データが見つかりません。 | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-06-04 | 06 章 未認証・期限切れ | ログイン画面へ | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-06-05 | 06 章 権限不足・CSRF不正 | 403 | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-06-06 | 06 章 DB取得・接続失敗 | 500 | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | 静的・一部自動確認。実障害注入は未実施 |
| ERR-06-07 | 06 章 登録・更新・削除失敗 | 処理中止、ロールバック、失敗メッセージ | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-06-08 | 06 章 関連タスクありで削除 | 関連タスクが存在するため削除できません。 | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-06-09 | 06 章 未完了タスクありで完了 | 未完了のタスクがあります。 | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-06-10 | 06 章 期間変更が関連タスクと不整合 | タスクの開始日・納期を確認してください。 | ProjectController・ProjectService・ProjectDatabaseTest・R08〜R10 | 静的・一部自動確認。実障害注入は未実施 |
| ERR-07-01 | 07 章 必須未入力 | 該当項目を入力・選択してください。 | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-07-02 | 07 章 文字数・形式・選択値不正 | 項目ごとの制限を案内し同画面再表示 | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-07-03 | 07 章 対象なし | 404、対象データが見つかりません。 | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-07-04 | 07 章 未認証・期限切れ | ログイン画面へ | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-07-05 | 07 章 権限不足・CSRF不正 | 403 | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-07-06 | 07 章 DB取得・接続失敗 | 500 | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | 静的・一部自動確認。実障害注入は未実施 |
| ERR-07-07 | 07 章 登録・更新・削除失敗 | 処理中止、ロールバック、失敗メッセージ | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-07-08 | 07 章 案件期間外 | プロジェクトの期間内の日付を指定してください。 | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-07-09 | 07 章 完了済み案件の変更 | プロジェクトが完了しているため変更できません。 | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-07-10 | 07 章 案件の付け替え | 登録済みタスクのプロジェクトは変更できません。 | TaskController・TaskService・TaskDatabaseTest・R11〜R13 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-01 | 08 章 必須未入力 | 該当項目を入力・選択してください。 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-02 | 08 章 文字数・形式・選択値不正 | 項目ごとの制限を案内し同画面再表示 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-03 | 08 章 対象なし | 404、対象データが見つかりません。 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-04 | 08 章 未認証・期限切れ | ログイン画面へ | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-05 | 08 章 権限不足・CSRF不正 | 403 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-06 | 08 章 DB取得・接続失敗 | 500 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | 静的・一部自動確認。実障害注入は未実施 |
| ERR-08-07 | 08 章 登録・更新・削除失敗 | 処理中止、ロールバック、失敗メッセージ | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-08 | 08 章 ユーザーID重複 | このユーザーIDは既に使用されています。 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-09 | 08 章 一般ユーザーによるパスワード変更 | 403、DB変更なし | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-10 | 08 章 パスワード不一致 | パスワードが一致していません。 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-11 | 08 章 担当案件・タスクあり | 担当データが存在するため削除できません。 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-12 | 08 章 本人削除・権限変更 | 自分自身のアカウントの削除・権限変更はできません。 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-08-13 | 08 章 最後の管理者 | 管理者は1名以上必要です。 | UserController・UserManagementService・UserManagementDatabaseTest・R04〜R07 | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-15-01 | 15 章 未ログイン・セッション切れ | ログインしてください。S01へ遷移。 | ProjectController・GanttChart・ProjectControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-15-02 | 15 章 権限不足 | この操作を行う権限がありません。403。 | ProjectController・GanttChart・ProjectControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-15-03 | 15 章 案件IDの型不正・0以下／不正タブ値 | 無効な指定です。400。 | ProjectController・GanttChart・ProjectControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-15-04 | 15 章 案件が存在しない・削除済み | 対象のプロジェクトが見つかりません。404。 | ProjectController・GanttChart・ProjectControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-15-05 | 15 章 タスク詳細への遷移時に削除済み | 対象のタスクが見つかりません。404。 | ProjectController・GanttChart・ProjectControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |
| ERR-15-06 | 15 章 案件またはタスクの期間・状態がDB上で不整合 | スケジュール情報に不整合があります。500、ログ記録。誤ったバーは表示しない。 | ProjectController・GanttChart・ProjectControllerTest | 静的・一部自動確認。実障害注入は未実施 |
| ERR-15-07 | 15 章 DB接続・取得失敗 | スケジュール情報を取得できませんでした。500。再読み込みを案内。 | ProjectController・GanttChart・ProjectControllerTest | 静的・一部自動確認。実障害注入は未実施 |
| ERR-15-08 | 15 章 追加条件の値不正（Should） | 無効な表示条件です。400。 | ProjectController・GanttChart・ProjectControllerTest | Should未実装・対象外 |
| ERR-15-09 | 15 章 タスク0件・絞り込み結果0件 | 正常な空データ表示。取得失敗と区別する。 | ProjectController・GanttChart・ProjectControllerTest | コードとの静的照合。関連テストは代表例、実画面の表現は本人確認 |

## Day 1〜12・資料間の確定事項

各Dayの本人確認は過去の記録であり、今回のブラウザ確認として再計上しない。対象と参照は `DEVELOPMENT_PLAN.md`・READMEの各Day節。

| 要件ID | 参照 | 確定・要件 | 現行・証跡 | 判定・残作業 |
|---|---|---|---|---|
| DAY-01 | Day 1 | Java・Spring Boot・MySQL・Compose開発基盤 | pom.xml・Wrapper・compose・起動設定 | 静的確認、依存変更なし |
| DAY-02 | Day 2 | 基本3表・固定値・ID正規化・制約 | schema.sql・DatabaseConstraintsTest・DB一覧 | 自動・実DB照合 |
| DAY-03 | Day 3 | 認証・BCrypt・CSRF・初期管理者 | SecurityConfig・LoginValidationFilter・InitialAdminConfigTest | 自動確認、公開HTTPSは未検証 |
| DAY-04 | Day 4 | 共通ナビ・管理者専用ユーザー管理 | fragments/layout・SecurityConfig・HomeControllerTest | 自動・静的確認、画面は本人待ち |
| DAY-05 | Day 5 | 管理者のユーザーCRUD・本人削除保護 | UserController・Phase4UserJourneyDatabaseTest | 実DB自動確認、権限初期未選択は今回本人決定 |
| DAY-06 | Day 6 | 管理者がパスワード変更、変更後セッション失効 | UserManagementService・Phase4UserJourneyDatabaseTest | 実DB自動確認。ID変更可は今回本人決定 |
| DAY-07 | Day 7 | 案件一覧・詳細・管理者登録 | ProjectController・ProjectDatabaseTest | 実DB自動確認 |
| DAY-08 | Day 8 | 案件編集・削除、タスク期間・削除・完了制約 | ProjectService・Phase4UserJourneyDatabaseTest | 実DB自動確認。POST URLは今回本人決定 |
| DAY-09 | Day 9 | タスク登録・担当・期間・親案件制約 | TaskController・TaskDatabaseTest | 実DB自動確認 |
| DAY-10 | Day 10 | タスク編集・削除・完了日時・進捗 | TaskService・TaskDatabaseTest | 実DB自動確認 |
| DAY-11 | Day 11 | 案件別ガント・日付計算・権限 | GanttChart・ProjectControllerTest | 自動確認、0件文言は今回本人決定 |
| DAY-12 | Day 12 | 全期間・固定列・祝日・色文字、両URL、ID非表示 | schedule.html・GanttChartTest・本人正式承認 | 自動/過去本人確認。今回実表示・長期性能は本人待ち |

| 要件ID | 参照資料・章 | 要件 | 現行・証跡 | 判定・残作業 |
|---|---|---|---|---|
| DOC-S01 | 仕様書01〜04章 | 対象・構成・Must/権限・画面遷移 | 61機能・上記画面表・SecurityConfig | 機能とルート確認、表示は本人待ち |
| DOC-S02 | 仕様書05〜08章 | ログイン・CRUDの各入力・業務・異常 | 仕様書入力23件とDay 6追加2件・操作20件・異常条件48件の上記表 | 個別対応済み。異常文言は表現差があり、障害実注入は未実施 |
| DOC-S03 | 仕様書09章・Day 13追補 | 状況・納期・本人・進捗・一覧連携 | D13-01〜17・Phase 1/2/3結果 | 自動・承認済み決定、今回の画面確認待ち |
| DOC-S04 | 仕様書10〜11章 | 共通処理・DB・セキュリティ | DB36列/索引/制約、SEC01〜18 | ローカル範囲で確認。公開環境は未検証 |
| DOC-S05 | 仕様書12〜14章 | PC優先・ブラウザ・確認・計画 | Phase 4計画・本人確認手順、Day 1〜12 | 実ブラウザ・端末待ち、公開環境・性能は候補 |
| DOC-S06 | 仕様書15章 | ガントの期間・色/文字・当日・連携 | FL-16〜20、GanttChartTest | 自動確認、実画面待ち |
| DOC-DB | DB設計01〜09章 | 基本3表、各列、CHECK、FK、初期索引、集計 | 上記DB36列・17索引・7 CHECK・9 FK | 実DB照合。追加案テーブルはMust外 |
| DOC-SM | サイトマップ02〜06章 | 基本画面と遷移・URL | 上記画面表、両ガントURL | 更新URL等は本人追加決定を優先。公開サイト等はMust外 |
| DOC-DG | デザインガイド全章 | 色・フォント・余白・部品・アクセシビリティ | app.css・Phase 3正式承認 | 静的確認、今回の見え方と操作は本人待ち。画面カンプを優先 |
| DOC-WF | ワイヤー・カンプ | 情報構造・16画面の視覚設計 | wireframe・PNG・Phase 3最終版 | Day 1〜12・Phase 3の本人確認履歴あり、今回の表示は本人待ち |
| DOC-DEC | 今回の本人決定 | ログインID変更可、ガント0件文言、案件編集POST、権限初期値、確認欄送信名 | 最新結果記録 | 本人承認済み。原本の改訂は今回対象外 |

カンプ `14_user_new.png` を実際に確認するとPCの入力欄は2列でパスワード欄に目のアイコンがある。現行 `users/form.html` と `app.css` は同フォームに2列用gridを設定しておらず縦並びで、パスワード表示切替ボタンもない。本人はDay 5にPC/SPのユーザー画面を確認しているが、これらの差を個別に承認した記録は特定できない。表示切替はログイン画面にはあるが、新規ユーザー画面にはない。今回の画面確認で評価する。ガントカンプ `05_project_detail_gantt.png` は案件別日軸・バー・今日・状態表示を確認。両者とも今回の実画面と画像を重ねた比較は行っていない。

## 異常時の表示文言の照合

次の文言は文字列として仕様書と一致しない。個別の拒否は多くを既存の実DB・Controllerテストで、案件付替えはコード上で確認した。Day 5・8・9・10の本人確認でも各操作・入力エラーは確認済み。過去に個々の文言が正式に選択されたという記録まではないため、現行表現はブラウザ確認時に利用者が評価し、承認済みの3点や今回追加の2点とは区別する。現状、これらの文言差だけからデータ損失・権限不備は確認していない。

| 条件 | 仕様書 | 現行 | 根拠・残り |
|---|---|---|---|
| 案件に未完了タスクがあり完了不可 | 未完了のタスクがあります。 | 未完了のタスクがあるため完了に変更できません。 | ProjectService・R09。意味は同じ、本人実画面確認 |
| 案件期間の変更で関連タスクが期間外 | タスクの開始日・納期を確認してください。 | 関連タスクがプロジェクトの期間外になるため変更できません。 | ProjectService・R09。理由を明示、本人実画面確認 |
| ユーザーID重複 | このユーザーIDは既に使用されています。 | このログインIDは既に使用されています。 | UserController・R04。本人実画面確認 |
| パスワード確認不一致 | パスワードが一致していません。 | 確認用パスワードが一致しません。／確認用パスワードを入力し、一致させてください。 | UserController・UserControllerTest。本人実画面確認 |
| 担当案件・タスクありのユーザー削除 | 担当データが存在するため削除できません。 | 担当案件またはタスクがあるユーザーは削除できません。 | UserManagementService・R05。本人実画面確認 |
| 本人削除・権限変更 | 自分自身のアカウントの削除・権限変更はできません。 | 自分自身は削除できません。／自分自身の権限は変更できません。 | UserManagementService・R06・UserManagementServiceTest。本人実画面確認 |
| タスクの案件付替え | 登録済みタスクのプロジェクトは変更できません。 | プロジェクトは登録後に変更できません。 | TaskServiceでの比較・拒否を静的確認。正常な別案件IDによる直接POSTは未実測 |
