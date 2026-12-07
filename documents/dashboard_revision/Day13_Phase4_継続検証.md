# Day 13 Phase 4 継続検証（2026-12-07）

2026-12-07 最終対応後の結果と本人承認は[総合検証結果](Day13_Phase4_総合検証結果.md)を参照。以下は当時の検証履歴であり、本人の今回のブラウザ確認・撮影結果と区別する。

これは[途中結果](Day13_Phase4_総合検証結果.md)の追記であり、過去の結果を置き換えない。Phase 4・Day 13は本人確認と正式承認前。実ブラウザ、撮影、包括的なセキュリティ監査は実施していない。分離DBの結合テストはSpring Security付きMockMvcと実MySQLを組み合わせたもので、実ブラウザ操作ではない。

## 再開時と未完了9項目

main・HEAD `d83e9e6ccb4e638cf9caee83986014e06a178256`、既存の未コミット資料・テストを保持。開始時92ファイル `2c52c9ebce07ecdca4bcc2cc0dcaf85e8868d21c08cb83e1c1971a077b62f55d` は前回と一致。前回の分離DB96成功、開発DB70成功・26スキップ、採番projects 205→221、tasks 157→171、users 192→206、合格13・本人確認待ち3・未検証9は歴史的結果として維持する。

| ID | 未検証内容・不足証跡 | 今回の対応・分類 | 優先 | 完了条件 |
|---|---|---|---|---|
| AC-02 | 5シナリオの全操作・連続性 | Codex：既存結合テストを照合し0%・本人AND・親の非自動完了を追加 | 必須 | 下記の残りまで検証 |
| AC-03 | 全画面をまたぐ連携 | Codexの実DB結合＋本人実画面 | 必須 | 実ログイン・画面操作で照合 |
| AC-07 | 全役割×URLと変更時不変 | Codex：分離DBで権限表を追加 | 必須 | 下記表の空欄を解消 |
| AC-08 | 不正入力全条件と拒否後の状態 | Codex：既存Controller/DB検証を照合 | 必須 | 個別の未実測ケースをDB上で検証 |
| AC-09 | XSS・SQL・セッション等の全指定範囲 | Codex：自動・静的の範囲を記録 | 必須 | 安全な追加検証と残余リスクの判断 |
| AC-17 | Chrome・Edge | 本人実画面 | 高 | 両ブラウザの代表操作 |
| AC-18 | Safari・実機 | 環境利用可能時に本人 | 高 | 利用可能な端末で記録 |
| AC-22 | 資料全件の対応・差異 | Codex：下記の範囲別照合を作成 | 必須 | 章・全要件の詳細照合と差異判断 |
| AC-23 | 重大・高重要度の不具合がない証跡 | Codex・本人：未検証を解消 | 必須 | 上記と本人結果を踏まえ判定 |

## 業務シナリオの証跡と限界

| 対象 | 自動実測の証跡 | 残り |
|---|---|---|
| 1・2 | `Phase4WorkflowDatabaseTest.projectTaskProgressAndDashboardRemainConsistentAcrossWorkflow`：案件・4タスク、0/25/50/25/100%、担当変更、ガント、一覧、集計、完了拒否・取消・完了操作、関連データ削除拒否。`TaskDatabaseTest.editDeleteAndProgressAreRolledBack`：完了維持編集時の日時保持、完了親の編集・削除拒否。 | 実ログインからの連続ブラウザ操作、一覧全条件の直積は未実施。 |
| 3 | `DashboardMapperDatabaseTest.boundariesAndCompletionAcrossYear`、`monthBoundaryAndAllIsUnion`、`eachTabCountsAllBeforeLimitAndAssigneeAndDateAreCombined`、`priorityOrderLimitAndNullUnchanged`、`mineIsUnfinishedAndIndependentOfDueWindowForEachUser`、`ListFilterDatabaseTest.dueBoundariesAndDashboardCounts`・`authenticatedMeAndExistingUserAreResolvedById`。`HomeControllerTest.listLinksCarryDashboardConditions`。 | 固定日の実DBとControllerを別々に検証。全組合せの実ブラウザ連続操作ではない。 |
| 4 | `UserManagementDatabaseTest.crudAndForeignKeyRulesRollBack`・`changedPasswordControlsActualLogin`・`selfDeletePostIsRejectedAndAdministratorRemains`、`UserManagementServiceTest.lastAdministratorCannotBeDeletedOrDemoted`、`AccountStateFilterTest.commitRevokesEveryOldSessionEvenIfValuesReturnToOriginal`。 | 登録→実ログイン→担当設定→変更→複数実セッション失効→削除の単一連続シナリオは未実施。最後の管理者はモックService単体。 |
| 5 | `TaskControllerTest.validatesAndCreatesForBothRoles`・`editDeleteAuthorizationAndValidation`、`ProjectControllerTest.validatesAndCreates`、`TaskDatabaseTest.incompleteTaskPreventsProjectCompletionAndPeriodChange`・`editDeleteAndProgressAreRolledBack`、`ProjectDatabaseTest.updateDeleteAndTaskRulesAreRolledBack`。正常削除後の集計は`TaskDatabaseTest.taskCrudRefreshesGantt`。 | すべての不正値について実DB不変を個別に測定したわけではない。 |

## 役割別URL・変更権限

仕様書03章・05章、Controller、SecurityConfigを照合。記号 A=管理者、U=一般、N=未認証。表の新規テストは `Phase4AuthorizationDatabaseTest.roleMatrixAndRejectedWritesKeepFixtureData`、Spring Security付きMockMvc＋分離DB。認可拒否POSTには有効CSRFを使用。Nはログインへ302、A/Uの許可GETは200、禁止は403。変更POSTの成功は正常入力時の302であり、検証エラーは200の場合がある。認可時は業務制約も適用。`{id}`は架空の検証レコード。

| 機能 | URL | メソッド | 仕様上の期待 | 実測・証跡 | データ変更・判定 |
|---|---|---|---|---|---|
| ログイン | `/login` | GET/POST | N利用可、成功時認証 | `HomeControllerTest.loginAndProtectedResources`・`wrongCredentialsUseSameFailure`・`loginNormalizesIdAndLogoutInvalidatesSession`、実DB認証は`changedPasswordControlsActualLogin` | セッション変更・成功 |
| ログアウト | `/logout` | POST | CSRF付きでセッション終了 | `HomeControllerTest.loginNormalizesIdAndLogoutInvalidatesSession` | セッション無効化・成功 |
| ダッシュボード | `/dashboard` | GET | Nログイン、A/U表示 | 新規テスト3役割 | DB変更なし・成功 |
| 案件一覧・詳細・ガント | `/projects`、`/projects/{id}`、`/projects/{id}/schedule`、`/projects/{id}?tab=gantt` | GET | Nログイン、A/U表示 | 新規テスト3役割、tabは業務シナリオ | なし・成功 |
| 案件登録・編集画面 | `/projects/new`、`/projects/{id}/edit` | GET | Nログイン、A表示、U403 | 新規テスト3役割 | なし・成功 |
| 案件登録・編集・削除 | `/projects`、`/projects/{id}/edit`、`/projects/{id}/delete` | POST | Nログイン、A操作、U403 | 新規テストN/U拒否、A正常操作は`ProjectDatabaseTest`・業務シナリオ | 新規テスト拒否後に案件名をDB照合・成功 |
| タスク一覧・詳細・登録画面・編集画面 | `/tasks`、`/tasks/{id}`、`/tasks/new`、`/tasks/{id}/edit` | GET | Nログイン、A/U表示 | 新規テスト3役割 | なし・成功 |
| タスク登録・更新 | `/tasks`、`/tasks/{id}/update` | POST | Nログイン、A/U操作 | 新規テストはU登録・更新、Aは`TaskDatabaseTest`、NのPOST自体は未実測 | 登録・更新をDB確認、Nは設定上のみ |
| タスク削除 | `/tasks/{id}/delete` | POST | Nログイン、A操作、U403 | 新規テストN/U拒否、Aは`TaskDatabaseTest.taskCrudRefreshesGantt` | 拒否後レコード保持・成功 |
| ユーザー一覧・詳細・登録・編集・パスワード画面 | `/users`、`/users/{id}`、`/users/new`、`/users/{id}/edit`、`/users/{id}/password` | GET | Nログイン、A表示、U403 | 新規テスト3役割 | なし・成功 |
| ユーザー登録・更新・削除・パスワード | `/users`、`/users/{id}/update`、`/users/{id}/delete`、`/users/{id}/password` | POST | Nログイン、A操作、U403 | 新規テストN/U拒否、Aは`UserControllerTest`のモックと`UserManagementDatabaseTest`のService実DB | 拒否後ユーザー存在確認。Aの各HTTP→実DB成功は全て未実測 |

拒否要求は空フォームを送信しているため、認可フィルター到達・対象レコード保持は証明するが、各列の全値の不変や、正しい変更内容を伴う権限外リクエストは未確認。登録拒否時の全件数確認も追加で必要。GETの削除確認専用URLはなく、詳細内のダイアログを使用。

## セキュリティ・性能

- 自動：`HomeControllerTest`はログイン失敗・ログアウト・セッションID変更、`SessionExpirationTest`は実サーバーの短縮タイムアウト、`UserManagementDatabaseTest`はBCryptと新旧パスワードのログイン、`AccountStateFilterTest`は認証情報変更後の旧セッション拒否を検証。後者はフィルター単体であり、実DBコミットと複数ブラウザの端から端までではない。
- CSRFなし・不正値の403は新規テストで案件削除についてDBレコード保持まで確認。ほかの操作は既存Controllerテストの一部。`assignee=me`は認証IDを用いることをControllerと実DBで別々に検証。
- HTMLは`ProjectDatabaseTest.createAndDisplayAreRolledBack`・`TaskDatabaseTest.registrationAndProjectRulesAreRolledBack`で入力の`<`をエスケープした出力を確認。全フィールド・エラー画面・全ペイロードは未監査。検索条件の不正・重複・矛盾は`ListFilterControllerTest.invalidConditionsNeverQueryResults`等。Mapper XMLの`${...}`とテンプレートの`th:utext`は検索で検出なし、SQLパラメータは`#{...}`を静的確認。SQLインジェクション全面試験ではない。
- 設定は30分、HttpOnly、SameSite=Lax、Secureは`SESSION_COOKIE_SECURE`で指定し既定false。セッション固定化は`changeSessionId`。本番HTTPS・実Cookieヘッダーや公開環境は未検証。
- Phase 1の代表EXPLAINは少量開発DBで納期検索`idx_tasks_status_due`とfilesort、案件集約`idx_tasks_project_start`。ダッシュボードはコード上8〜9 SQLと推定、SQL回数実測ではない。ガントの`measureLongGanttRendering`はモックDB・3か月〜5年・10/50/100件でHTML生成を検証、実DB・ブラウザの応答ではない。
- SQL回数・実DB応答時間・大規模負荷、同時更新/二重送信、DB停止・通信障害は未実施。競合の上書き・部分失敗・長期表示の遅延があり得る。安全な専用環境を設け、本人が対応時期を判断する。正式な延期承認はない。

## 仕様照合（範囲別）

| 参照資料・章 | 要件 | 実装・証跡 | 判定・残課題 |
|---|---|---|---|
| 仕様03・05章 F01–08 | 認証、管理者のユーザー管理 | SecurityConfig、UserController、上記自動テスト | 主要範囲確認、HTTP→実DBの全連続操作未完 |
| 仕様03・06章 F09–14 | 集計・納期・本人・進捗 | DashboardMapperDatabaseTest、HomeControllerTest、Phase 1結果 | 自動確認、実画面は本人待ち。F11–14の分類は変更しない |
| 仕様03・07–08章 F15–21・27–34 | 案件/タスクCRUD・状態・進捗 | Project/TaskDatabaseTest、Controller | 主要範囲確認、不正入力と全権限組合せは上記の残り |
| 仕様03章 F22–26・35–43 | 検索・任意ソート・ページ分割・CSV・添付等 | 今回対象の一覧条件以外は後続候補 | Should/Couldの未実装をMust不具合としない |
| 仕様03・入力/エラー F44–50 | 検証、表示、削除確認、ナビ、レスポンシブ | form、Controller、テンプレート、既存自動テスト | 異常系・画面・キーボードに未確認あり。独自エラー画面はShould |
| 仕様ガント F51–55 | 案件別日軸・文字と色・今日・遷移・最新データ | GanttChartTest、TaskDatabaseTest、ProjectControllerTest | モデル/HTML確認、実描画は本人確認。空表示文言は仕様「タスクが登録されていません。」に対し実装「関連タスクはありません。」で差異あり。意味は近いが未承認の文言差として判断待ち |
| 仕様 F56–61 | 週/月切替、担当絞込、複数案件、マイルストーン等 | Must外 | 後続候補、正式延期の承認なし |
| DB設計 users/projects/tasks | UNIQUE、CHECK、外部キー、索引 | schema.sql、DatabaseConstraintsTest、実DB定義3環境比較 | 自動比較・制約のテスト範囲で確認、全DDL項目の逐条照合は未完 |
| 仕様URL・サイトマップ | 画面遷移と権限 | 上記URL表、`?tab=gantt`と`/schedule`両対応 | 旧来のガントURL差は両対応。全リンクのブラウザ操作は未確認 |
| デザインガイド・正式カンプ・Phase 3 | PC/SP、共通メニュー、追加決定5点 | Phase 3本人正式承認済み：サマリー色、納期案件名、進捗状態色、状況カードリンク右下、本人タスク案件名 | 意図的変更として履歴維持。今回の表示は未撮影・本人確認待ち |
| Phase 1・2最終決定 | 東京日付、優先度NULL=中、一覧AND、through7、400 | Mapper/Controllerテスト、Day13整合性確認 | 自動確認、実画面と細かな全条件は未確認 |

本表は主要機能を範囲ごとに照合したもので、資料の各章・全項目・画面文言の完全な逐条照合は未完。空表示文言差の修正・承認は本人判断を要する。

## 本人確認の準備案

現セッションにブラウザ操作ツールは提供されておらず、Chrome・Edge・Safari・実機・スクリーンショットは未実施。以下は本人に向けた手順案であり、上記の必須自動検証・逐条照合が残る現時点で「本人確認のみで完了できる」とは判定しない。JavaScriptを有効にする。開発DBの操作は読み取りのみ。画面幅はChrome開発者ツールで1440、1024、768、375、320 CSS pxに設定し、ブラウザ倍率100%で確認する。

2026-12-07 Asia/Tokyo、開発DBの読取値：projects 4（進行中3・未着手1）、tasks 9（完了4・未完了5）。未完了の納期は12/02、12/07、12/18、2027/01/15、03/20各1。超過1、今日1、明日〜7日後0、「すべて」（超過〜7日後）2。担当者選択後の値は選択者に依存。日付・DBが変われば再計算する。

| No. | 優先度 | 対象DB・権限 | URL | 操作 | 期待結果 | 撮影 |
|---|---|---|---|---|---|---|
| 1 | 高 | 開発・両権限 | `/dashboard` | Chromeで5幅、サマリー・納期・本人タスク・進捗・状況を確認 | 数字と文字、リンク、共通ナビが欠けず、5決定が反映 | 各幅 |
| 2 | 高 | 開発・両権限 | `/projects`、`/tasks` | Chromeで両一覧を5幅、状態・担当・納期を選択して適用/クリア | 件数、選択条件、PC表/SPカード、0件案内に矛盾なし | 各幅、絞込 |
| 3 | 高 | 開発・両権限 | `/dashboard` → `/tasks` | 超過・今日・翌日〜7日後、担当者を切替え対象一覧リンクを開く | 日付と担当条件が引き継がれ件数と一致、0件は正常表示 | 絞込1枚 |
| 4 | 高 | 開発・両権限 | `/projects/93?tab=gantt` | 詳細→ガント→タスク→詳細、横スクロール | 日付とバー・状態が一致し色と文字で区別、リンクが動作 | ガント |
| 5 | 高 | 開発・両権限 | `/tasks?status=bad` | 不正URLを開き表示を修正/クリア | HTTP 400、一覧内に安全なエラー、修正後復帰 | エラー |
| 6 | 高 | 開発・各権限 | `/dashboard`、`/users`、`/projects/new` | 管理者と一般でメニューを比較し一般で直接URLを開く | 管理者メニューあり、一般はユーザー/案件管理が見えず直接URLも403 | 権限別各1 |
| 7 | 高 | 開発・両権限 | 主要3画面 | 375pxでメニュー開閉、Tab/Shift+Tab/Enter/Escapeを使用 | フォーカス位置を視認でき、画面とメニューが操作可能 | SPメニュー・フォーカス |
| 8 | 高 | 開発・両権限 | 主要画面 | Edgeでログイン、一覧絞込、詳細・ガント・ログアウト | Chrome同様の基本操作、ログアウト後は認証要求 | 必要時 |
| 9 | 任意 | 開発・両権限 | 主要画面 | 利用可能ならSafariとスマートフォン実機で表示・タップ | 状態・リンク・メニュー・横スクロールが使用可能 | 問題時 |
| 10 | 高 | 分離・管理者/一般 | `/projects/new`、`/tasks/new` | 以下の接続先確認後、検証用案件と4タスクを登録し、完了・取消・担当変更、一覧/ガント/ダッシュボードへ移動 | 0/25/50/100%、集計・担当・制約が一致 | 進捗・シナリオ |
| 11 | 高 | 分離・両権限 | 検証用フォーム | 必須未入力、日付逆転、期間外、関連あり削除禁止、一般の削除拒否を検証 | エラーが表示され既存値は保持。操作は自分の検証データだけ | 入力エラー |

### 分離DBの準備・確認・終了

以下は既存の `kumitate_day2_validation` が既にあり、専用アカウントでログインできる場合の案。接続先やアカウントが不明なら書き込みを始めない。既存の分離DBデータも削除・初期化せず、検証時に作った名前に「本人確認」を付け、終了後は残して対象を記録する。別のアプリを同じポートで起動しない。

1. プロジェクトのPowerShellで `docker compose ps` によりDBがhealthyであることを確認する。通常アプリが起動中なら、そのプロセスだけをCtrl+Cで停止する。
2. 同じPowerShellで `$env:MYSQL_DATABASE='kumitate_day2_validation'`、`$env:KUMITATE_DB_TEST='true'` を設定し、`.\mvnw.cmd '-Dtest=DatabaseConnectionTest' test` を実行する。このテストは実際の接続のcatalogが指定値であることを照合する。成功しなければ中止する。
3. 同じPowerShellで `$env:MYSQL_DATABASE` が `kumitate_day2_validation` であることを表示して再確認し、`.\mvnw.cmd spring-boot:run` で起動する。別のターミナルやIDEの起動構成を使う場合は同じ環境変数が渡ることを別途確認し、不明なら変更操作しない。`http://localhost:8080/login` で分離DBの検証用ユーザーにログインする。実データが見える場合は中止し接続先を再確認する。
4. 自分で作成した検証用案件・タスクだけでNo.10–11を実施する。パスワードは記録・撮影しない。画面ではDB名が表示されないため、起動元と環境変数を必ず確認する。
5. アプリをCtrl+Cで停止し、`Remove-Item Env:MYSQL_DATABASE, Env:KUMITATE_DB_TEST` でこのPowerShellの指定を解除する。DBコンテナ・ボリュームは削除しない。検証用データは残存し、後片付けが必要なら別途対象を明確にして本人が判断する。

スクリーンショットは既存画像を上書きせず、リポジトリ外の `Kumitate_screenshots` に新規保存する。例：`phase4_dashboard_1440.png`、`phase4_dashboard_1024.png`、`phase4_dashboard_768.png`、`phase4_dashboard_375.png`、`phase4_dashboard_320.png`、同様に `phase4_projects_<幅>.png`、`phase4_tasks_<幅>.png`、`phase4_gantt.png`、`phase4_progress_25.png`・`50.png`・`100.png`、`phase4_filter.png`、`phase4_error400.png`、`phase4_input_error.png`、`phase4_admin_menu.png`、`phase4_user_menu.png`、`phase4_sp_menu.png`、`phase4_keyboard_focus.png`。これらは撮影指示であり、取得済みではない。

## 受入基準25件の再判定

| ID・基準 | 前回 | 今回 | 方法・証跡 | 残作業 |
|---|---|---|---|---|
| AC-01 基準 | 合格 | 合格 | 開始時HEAD・92ファイルSHA照合 | なし |
| AC-02 5シナリオ | 未検証 | 未検証 | 実DB結合・単体 | 4の連続操作と5の個別不変 |
| AC-03 画面連携 | 未検証 | 未検証 | 1〜3のMockMvc・Mapper | 全連携の前提・本人操作 |
| AC-04 進捗・完了 | 合格 | 合格 | 新旧実DBテスト | 実画面 |
| AC-05 一覧連携 | 合格 | 合格 | Controller・Mapper | 実画面 |
| AC-06 納期・優先度 | 合格 | 合格 | 固定日DBテスト | 実画面 |
| AC-07 権限 | 未検証 | 未検証 | 上記URL表・新規DBテスト | 未認証タスクPOST、AのユーザーHTTP→実DB、全列不変 |
| AC-08 不正操作 | 未検証 | 未検証 | Controller・DBの一部 | 指定ケースの個別DB不変 |
| AC-09 セキュリティ | 未検証 | 未検証 | 上記自動・静的確認 | 全指定ケースとエラー画面 |
| AC-10 DB制約 | 合格 | 合格 | DatabaseConstraintsTest | 制約試験範囲外は保証しない |
| AC-11 分離DB回帰 | 合格 | 合格 | 最終97件・下記回帰記録 | なし |
| AC-12 開発DB回帰 | 合格 | 合格 | 下記回帰記録 | なし |
| AC-13 DB保全 | 合格 | 合格 | 前後行・定義・索引指紋 | 採番増加は保持 |
| AC-14 最終SHA | 合格 | 合格 | 最終93ファイル照合 | 変更時は再検証 |
| AC-15 正式デザイン | 本人確認待ち | 本人確認待ち | Phase 3承認・確認案 | 今回の実画面 |
| AC-16 5幅 | 本人確認待ち | 本人確認待ち | 具体的手順案 | Chrome実画面 |
| AC-17 Chrome・Edge | 未検証 | 未検証 | 手順案 | 上記前提検証と本人操作 |
| AC-18 Safari・実機 | 未検証 | 未検証 | 手順案 | 実際の利用環境 |
| AC-19 キーボード等 | 本人確認待ち | 本人確認待ち | テンプレート・手順案 | 実操作 |
| AC-20 証跡・画像 | 合格 | 合格 | 実施・未取得を区別 | 撮影後追記 |
| AC-21 性能・障害記録 | 合格 | 合格 | 測定限界と候補を記録 | 本人による時期判断 |
| AC-22 仕様全件 | 未検証 | 未検証 | 範囲別照合 | 逐条照合・文言差判断 |
| AC-23 不具合判定 | 未検証 | 未検証 | 差異と未検証を明記 | 必須残件・本人結果 |
| AC-24 記録・手順 | 合格 | 合格 | 本資料と前回資料 | 結果追記 |
| AC-25 Git | 合格 | 合格 | add/commit/pushなし | 正式承認待ち |

前回の未検証9件は全て維持。確認範囲は広がったが、未検証を単に本人確認待ち・後続課題へ移していない。実ブラウザの未提供だけを理由に他の未完を隠していない。

## 今回の回帰・保全・ハッシュ

分離DB `kumitate_day2_validation` は最終版 `clean verify` 97件成功・失敗/エラー/スキップ0、BUILD SUCCESS、2026-12-07 10:39:19 JST。DB・制約・3スキーマ比較・分離DB専用・ガント性能の5フラグを有効。開発DB `kumitate` は最終版97件中70件成功・失敗/エラー0・27件スキップ、BUILD SUCCESS、10:40:51 JST。スキップは分離DB専用と性能のためで、開発DBで分離DB専用の2テストは実行していない。`target/surefire-reports/` は最後に実行した開発DB分。

開発DBの前後全行・定義・索引のSHA-256はそれぞれ前回の記録と一致。今回の2回の開発DB回帰でAUTO_INCREMENTはprojects 221→229→237、tasks 171→178→185、users 206→213→220。これらはロールバックされた挿入でも進み、元に戻していない。件数はusers 3・projects 4・tasks 9。照合方法と全ハッシュは[前回結果](Day13_Phase4_総合検証結果.md)の方法・値と同じ。

対象はsrc/main・src/test全ファイルをパス順、末尾にpom.xml。各相対パス・各ファイルのSHA-256を半角空白で連結してLF区切り、UTF-8文字列をSHA-256にする。[93ファイルの一覧と個別ハッシュ](Day13_Phase4_ソース一覧.txt)。再開時92ファイル `2c52c9ebce07ecdca4bcc2cc0dcaf85e8868d21c08cb83e1c1971a077b62f55d`、権限テスト追加後・業務テスト補強前93ファイル `70f89696a910c2d3e24afada4a05bdc1dd29a1c1c2c2e526b39ef14d3917d897`。業務テスト補強後、最終分離DB回帰実行中および最終開発DB回帰前と両回帰終了後の93ファイルは `1508bb2a6dd7489e401265f9b672369d8352333ed6e1cc61f9a104ea24e2d144`。分離DB回帰開始直前の独立したハッシュ採取はしていない。実行中から終了後の一致を確認した。93件に増えた理由は新規権限テスト1ファイル。既存の分離DB専用業務テストに3項目を追加。アプリケーションコード、pom・Wrapper・Composeに変更なし。機密環境ファイルの内容・完全一致は確認していない。
