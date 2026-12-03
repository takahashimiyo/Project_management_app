# Day 13 Phase 1 実装結果（2026-12-03）

**現在の状態：Phase 1は2026-12-03に本人が正式承認し、正式完了。** 本人による確認・承認の記録とPhase 2引継ぎは第20節を参照。第1〜19節の確認待ち等は、それぞれの実施時点の履歴として保持する。

## 1. 実装概要
集計取得と確認用仮UIを追加。本人確認・正式承認は未実施。後述の追加検証が残るため受入基準の全件達成は未判定。

## 2. 開始時Git状態
main、HEAD `8d28ad366d745aad768abda4ac88ca1fd4e7b65a`、origin/mainとの差0/0。ステージ・未ステージ・未追跡なし。基準 `d3172391` からHEADへの差分は確認資料と進捗資料のみ。

## 3. 参照資料
仕様書v1.2、DB設計v1.1、デザインガイド、サイトマップ、整合性確認、実装前確認、DEVELOPMENT_PLAN、README。確定資料は変更していない。

## 4. 採用方法と理由
既存StatusCountsを維持。未完了と日付の条件を集約SQLで取得し、全件数と最大5行を分離。担当者はIDで識別し本人は認証情報から得る。新規依存やDB構造の変更なし。

## 5. 機能別実装
全体の重要情報4項目、担当者別タブ件数と納期順の一覧、本人の未完了タスク、未完了案件の進捗を表示する。担当者条件は納期欄のみ。NULL優先度は表示・並びのみ中、HIGH→MEDIUM/NULL→LOW、同順位はID順。案件0件は0%、100%でも状態を変更しない。仮UIには正式な一覧絞り込み連携を設けていない。

## 6. 日付基準
ServiceがClockからAsia/Tokyoの日付を一度取得し各SQLへ渡す。固定Clockによるテストが可能。本番の日付は固定しない。

## 7. Controller・Service・DTO・Mapper
Controllerは認証済みID・条件検証・Model設定を担当。不正値・重複・不存在IDはHTTP 400。Serviceは読み取り専用トランザクションで集計を統括。DTOは画面に必要な項目のみでパスワードを含まない。進捗率は既存の `Math.round` を共通化。

## 8. SQL・性能
条件付きCOUNT、JOIN、タスク集約、LIMITを使いN+1を避ける。MyBatisのバインド変数を使用。サービス内SQLは全担当者で推定8回、担当者指定で9回（認証処理は別）。実測ではない。実行計画と大規模データでの性能は未確認。

## 9. 変更ファイル
DashboardData、DashboardMapper.java/xml、DashboardMapperDatabaseTest、DashboardServiceTestを追加。DashboardService、HomeController、ProjectService、dashboard.html、既存テスト3ファイル、README、DEVELOPMENT_PLAN、本資料を変更。

## 10. 自動テスト
固定日・年またぎ・完了除外・優先度とSQL順序・表示上限・NULL維持、東京日付、同姓同名、空集計、進捗0/33/100%、不正条件、実DB読み取りとの照合を追加。既存テストは画面DTO変更に追随し従来の状態集計検証を維持。分離DBのみ使用するデータはロールバックする。

## 11. 開発DB・分離DBの結果
| 環境 | 改修前成功 | 今回総数 | 成功 | 失敗 | エラー | スキップ |
|---|---:|---:|---:|---:|---:|---:|
| 開発DB | 50 | 66 | 53 | 0 | 0 | 13 |
| 分離DB | 59 | 68 | 68 | 0 | 0 | 0 |

開発DBは `MYSQL_DATABASE=kumitate`, `KUMITATE_DB_TEST=true` で `mvnw.cmd clean verify`、BUILD SUCCESS、42.594秒。スキップは既存の分離DB専用制約7、独立トランザクション1、性能1、今回の分離DB専用4。その後、分離DB専用2テストを追加したため、開発DBの数字はその追加前の実行結果。

分離DBは `MYSQL_DATABASE=kumitate_day2_validation`、`KUMITATE_DB_TEST`、`KUMITATE_CONSTRAINT_TEST`、`KUMITATE_COMPARE_SCHEMAS`、`KUMITATE_ISOLATED_CACHE_TEST`、`KUMITATE_GANTT_BENCH` をtrueで `mvnw.cmd clean verify`、BUILD SUCCESS、41.664秒。途中、進捗テストがJDBC更新後のMyBatisキャッシュを再使用して失敗したため、テスト側で更新後にキャッシュをクリアし再実行した。

## 12. 改修前基準と回帰
改修前は開発DB59件中50成功・9スキップ、分離DB59件全成功。既存テストの削除・無効化なし。ログイン、認可、セッション、CRUD、ガント、DB制約等は既存自動テストの範囲で回帰確認。

## 13. 実DB期待値との照合
2026-12-02固定：進行中案件3、未完了5、本日1、超過0、すべて2、7日以内1。2026-12-03東京：3、5、0、1、2、1。Mapperと独立した行集計を固定日・当日および担当者ごとに照合。本人未完了は山田2、佐藤2、鈴木1。全担当者の納期一覧は佐藤の2件。案件46は0/0で0%、93は2/4で50%。

## 14. DB保全
開発DBテスト前後のID順全行SHA-256、SHOW CREATE TABLE（AUTO_INCREMENT値除外）、SHOW INDEXの指紋は一致。案件4・タスク9、状態別、priority HIGH3/MEDIUM6、46・93の状態は一致。情報スキーマによるテスト前採番値149/108/143（案件/タスク/ユーザー）はキャッシュされており実値と断定できない。キャッシュ無効後のテスト後値は157/115/150。正確な増分は不明で、採番値は戻していない。分離DBの全行指紋比較は未実施。

## 15. 本人によるブラウザ確認手順
以下はデータ変更がない場合の2026-12-03基準。日付が変わると納期件数は変わる。

1. Docker Desktopを起動し、プロジェクトのPowerShellで `docker compose up -d --wait`、続けて `./mvnw.cmd spring-boot:run`。既存 `.env` を使用し初期化・seedは実行しない。
2. `http://localhost:8080/dashboard` を開き既存管理者でログイン。重要情報は進行中3、未完了5、本日0、超過1。状態別は案件4（未着手1/進行中3/完了0）、タスク9（3/2/4）。
3. 納期タブはすべて2、超過1、今日0、7日以内1。超過は「入稿データ作成」、7日以内は「サインデザイン作成」。各タブを選んで確認。
4. 担当者を佐藤に変更するとタブ件数は2/1/0/1、山田または鈴木では0/0/0/0。他の集計、本人タスク、案件進捗が変わらないことを確認。
5. 管理者本人のタスクは年またぎ・長期制作の2件。ログアウトし一般ユーザー佐藤でログインすると本人タスクは入稿データ作成・サインデザイン作成の2件。「自分」選択で納期2件。鈴木は本人1件、納期0件。
6. 案件進捗でタスク未登録のDay 9確認用案件（46）が0/0・0%、Day 11長期スケジュール案件（93）が2/4・50%であることを確認。名前から詳細を開く。内部IDは画面に表示しない。
7. 一般ユーザーでユーザー管理へのアクセスが拒否されること、既存の案件・タスク詳細やガントを閲覧できることを確認。仮UIのためカンプ完全一致は対象外。既存データは変更しない。

## 16. 残課題・未検証
本人ブラウザ確認、同時更新・DB障害・大規模性能・実行計画は未検証。日付境界・上限・絞り込みの全組合せ、管理者と一般ユーザーそれぞれの本人欄の実DB詳細比較、0件状態別集計を含む受入基準の網羅性は追加確認が必要。正確なAUTO_INCREMENT増分は復元できない。レスポンシブ表示は未確認。

## 17. Phase 2への引継ぎ
ダッシュボード内部の `due` / `assignee` は一覧URLとの連携ではない。正式な一覧絞り込み・エラーUI・リンクはPhase 2、正式な見た目はPhase 3。未着手。

## 18. 正式承認待ち
Phase 1は正式完了ではない。残る検証と本人のブラウザ確認・承認が必要。Phase 2〜4とDay 13全体は未完了。コミット・pushは行っていない。

## 19. 追加検証（2026-12-03）

上記1〜18節は前回の実施時点の記録として保持する。今回、本人確認前に不足していた境界・条件の代表ケースを追加し、実装の変更なしで最終テストを実行した。開始時は `main`、HEAD `8d28ad366d745aad768abda4ac88ca1fd4e7b65a`、origin/mainと一致。前回のPhase 1変更は未ステージ、ステージ済み変更なし。

### 受入基準とテストの対応

表の略称：`DB` = `DashboardMapperDatabaseTest`（分離DB）、`Svc` = `DashboardServiceTest`、`Home` = `HomeControllerTest`、`MI` = `MapperIntegrationTest`、`PS` = `ProjectServiceTest`。各行の結果はテストの確認範囲を示し、実ブラウザの操作確認は別途必要。

| 受入基準・テスト観点 | 対応するテストクラス・メソッド | 検証結果 | 不足内容 | 追加対応 |
|---|---|---|---|---|
| 4項目と担当者選択の独立性 | Svc `assigneeChangesOnlyDueSectionAndUsesOneDate`、MI `dashboardReadQueriesMatchIndependentRowsForFixedAndTokyoDates`、DB `zeroStatusCategoriesAndDueCountsAreZero` | 自動テストで検証済み | 実表示は本人確認待ち | 全体・選択担当・空集計を比較 |
| 昨日・今日・翌日・7日後・8日後・完了除外 | DB `boundariesAndCompletionAcrossYear` | 自動テストで検証済み | なし | 固定日でSQLを検証 |
| 月・年またぎ、UTCと東京の差 | DB `monthBoundaryAndAllIsUnion`、`boundariesAndCompletionAcrossYear`、Svc `tokyoDateAndAssigneeAreIndependentFromOtherSections` | 自動テストで検証済み | なし | 11月末と12月末、UTC 15:30を使用 |
| 同一表示の基準日・すべての和集合 | Svc `assigneeChangesOnlyDueSectionAndUsesOneDate`、DB `monthBoundaryAndAllIsUnion` | 自動テストで検証済み | なし | 各Mapper引数と集合・件数を照合 |
| 納期・優先度・ID順、NULL維持 | DB `priorityOrderLimitAndNullUnchanged`、`priorityLabelsAndOrderForBothSqlLists` | 自動テストで検証済み | なし | 両SQLの結果、ラベル、DBのNULLを照合 |
| 納期・本人欄の0/1/5/6件以上、全件数と上限 | DB `emptyAssigneeHasZeroCounts`、`oneAndFiveRowsAndSameNameUsersRemainSeparate`、`eachTabCountsAllBeforeLimitAndAssigneeAndDateAreCombined` | 自動テストで検証済み | なし | 3分類それぞれ6件と本人18件を検証 |
| 案件0/1/5/6件以上・日付/ID順 | DB `projectZeroOneFiveSixAndProgressCalculations`、`projectOrderAndLimit` | 自動テストで検証済み | なし | 分離DBのみで既存案件を一時的に完了扱いしロールバック |
| 担当者全員・自分・登録ユーザー・同姓同名・0件・AND | Svc `assigneeChangesOnlyDueSectionAndUsesOneDate`、DB `oneAndFiveRowsAndSameNameUsersRemainSeparate`、`eachTabCountsAllBeforeLimitAndAssigneeAndDateAreCombined`、MI `dashboardReadQueriesMatchIndependentRowsForFixedAndTokyoDates` | 自動テストで検証済み | 実際のプルダウン操作は本人確認待ち | 分岐、ID、4タブ件数を代表ケースで確認 |
| タブ切替時の担当者と担当者変更時のタブ | Home `tabAndAssigneePersistAndDatesAreEscaped` | 自動テストで検証済み | 実ブラウザ操作は本人確認待ち | リンクと送信時hidden値を確認 |
| 担当者変更が他の項目に影響しない | Svc `assigneeChangesOnlyDueSectionAndUsesOneDate` | 自動テストで検証済み | 実ブラウザ操作は本人確認待ち | 状態集計・全体件数・本人欄・案件欄を比較 |
| 管理者・一般ユーザーの認証IDと本人抽出 | Home `authenticatedIdCannotBeOverriddenForEitherRole`、DB `mineIsUnfinishedAndIndependentOfDueWindowForEachUser` | 自動テストで検証済み | 役割ごとの実ブラウザ表示は本人確認待ち | ControllerのIDとMapperの本人抽出を分離して検証 |
| 本人欄の完了除外・過去・8日後・他人除外 | DB `mineIsUnfinishedAndIndependentOfDueWindowForEachUser`、`boundariesAndCompletionAcrossYear` | 自動テストで検証済み | なし | 両担当者の結果と件数を照合 |
| 案件進捗0/途中/50/丸め/100・100%で状態維持 | DB `projectProgressIncludesEmptyAndDoesNotChangeStatus`、`projectZeroOneFiveSixAndProgressCalculations`、PS `progressRoundsAndHandlesEmpty`、MI `dashboardReadQueriesMatchIndependentRowsForFixedAndTokyoDates` | 自動テストで検証済み | なし | 既存詳細画面と同じ共通計算を使用 |
| 案件完了除外・JOINの件数重複防止 | DB `projectProgressIncludesEmptyAndDoesNotChangeStatus`、`projectZeroOneFiveSixAndProgressCalculations` | 自動テストで検証済み | なし | 4件中2件と完了案件除外を確認 |
| 案件の昨日は超過・当日は超過でない | Home `tabAndAssigneePersistAndDatesAreEscaped` | 自動テストで検証済み | 実ブラウザの視認性は本人確認待ち | 固定日で2案件のHTMLを確認 |
| 状態別件数・合計・存在しない状態 | MI `dashboardCountsMatchActualRowsWithoutJoinMultiplication`、DB `zeroStatusCategoriesAndDueCountsAreZero` | 自動テストで検証済み | なし | 実行結果と行数・空の状態を比較 |
| 全件0の割合・空一覧・0件画面 | Svc `emptyStateAndPriorityLabelsAreSafe`、Home `emptyDashboardRendersAndModelContainsOnlyDisplayData` | 自動テストで検証済み | 実ブラウザ表示は本人確認待ち | 空データを画面へ渡しゼロ除算なしを確認 |
| 未認証・管理者・一般・管理画面・CSRF・XSS | Home `loginAndProtectedResources`、`navigationAndAdminPathsRespectRoles`、`tabAndAssigneePersistAndDatesAreEscaped`、既存認証・CRUDテスト | 自動テストで検証済み | 実ブラウザ操作は本人確認待ち | 認可、CSRF、エスケープを確認 |
| 不正・不存在・重複・注入文字列・HTTP 400 | Home `rejectsInvalidAndRepeatedDashboardConditions`、`invalidValuesNeverCauseUnfilteredSearch`、Svc `assigneeChangesOnlyDueSectionAndUsesOneDate` | 自動テストで検証済み | 実ブラウザのエラー表示は本人確認待ち | 不正時に無条件検索を呼ばないことを確認 |
| Modelへの認証情報の混入防止 | Home `emptyDashboardRendersAndModelContainsOnlyDisplayData` | 自動テストで検証済み | なし | ModelにUser/Principalを渡さず候補DTOはID・氏名のみ |
| SQLバインド・N+1・索引・一貫性 | Mapper XML・Serviceのコード確認、代表EXPLAIN | 一部検証済み | SQL回数は未実測、大規模・競合は未検証 | 固定回数の構造と索引候補を確認 |
| 正式な一覧絞り込み・デザイン・総合検証 | Phase 2〜4 | 後続Phaseで検証予定 | 今回の対象外 | 後続へ引継ぎ |
| 本人による画面操作と正式承認 | 下記確認表 | 本人のブラウザ確認待ち | 未実施 | 実画面で確認後に承認判断 |

担当者は全員・本人・別ID・同姓同名・該当なしを選び、各納期条件はSQLでANDと件数を検証した。全条件を直積にする代わりに、Controllerの条件保持、Serviceの影響範囲、Mapperの抽出を分けて検証し、各境界の不具合を検出する構成としている。

### 最終テストとデータ保全

| 環境 | 改修前成功 | 前回成功 | 今回総数 | 今回成功 | 失敗 | エラー | スキップ |
|---|---:|---:|---:|---:|---:|---:|---:|
| 開発DB | 50 | 53 | 80 | 59 | 0 | 0 | 21 |
| 分離DB | 59 | 68 | 80 | 80 | 0 | 0 | 0 |

両者とも同一の最終ソースで `mvnw.cmd clean verify`、BUILD SUCCESS。分離DBは36.776秒、開発DBは30.665秒。分離DBは `MYSQL_DATABASE=kumitate_day2_validation` と `KUMITATE_DB_TEST`・`KUMITATE_CONSTRAINT_TEST`・`KUMITATE_COMPARE_SCHEMAS`・`KUMITATE_ISOLATED_CACHE_TEST`・`KUMITATE_GANTT_BENCH` をtrue。開発DBは `MYSQL_DATABASE=kumitate`、`KUMITATE_DB_TEST=true`、残る4フラグは解除。開発DBのスキップ21件は分離DBのダッシュボード境界12、制約7、独立トランザクション1、性能1。前回の既存59テストは維持。今回の追加テストは12メソッド。

開発DBのID順全行SHA-256、AUTO_INCREMENT値を除いたSHOW CREATE TABLE、SHOW INDEXの指紋は各テスト前後で一致。users 3・projects 4・tasks 9、案件状態1/3/0、タスク状態3/2/4、priority HIGH3/MEDIUM6、案件46の0/0と93の2/4も一致。情報スキーマの読み取りセッションで `information_schema_stats_expiry=0` を指定。今回2回の開発DBテストを通じ、採番値は案件157→165→173、タスク115→122→129、ユーザー150→157→164。戻していない。分離DB用テストは接続先名を検証しトランザクションをロールバックする。分離DBの全行指紋比較は未実施。

### SQLと性能

サービス内の推定8回は担当者候補1、状態別2、全体納期集計1、表示タスク1、本人件数1、本人一覧1、案件進捗1。担当者指定時はタブ用集計1回を追加し9回。件数・行ごとのクエリはなく、SQL回数の実測はしていない。各一覧はORDER BY後にLIMIT、集計件数は別のCOUNT。案件タスクを先に集約しLEFT JOINし、登録なしも含む。

開発DBで担当者付き納期SQLのEXPLAINは `idx_tasks_status_due` を使用し `Using filesort`、案件タスク集約は `idx_tasks_project_start` を使用。少量データの結果であり大規模時の性能は未検証。DB分離レベルは `REPEATABLE-READ`、サービスは読み取り専用トランザクションで同一の基準日を渡すため、通常の一貫読み取りでは同じスナップショットを参照する。競合や設定変更時の挙動は未検証。

### 本人によるブラウザ確認表

以下は2026-12-03東京の実DB読取結果。日付・データが変わると納期判定も変わる。パスワードは既存の安全な管理方法で参照し、DBの変更は不要。正式なデザイン一致は対象外。

| No. | 確認項目 | 操作手順 | 期待される結果 |
|---:|---|---|---|
| 1 | 起動 | Docker Desktop起動後、PowerShellで `docker compose up -d --wait`、`./mvnw.cmd spring-boot:run` | MySQLとアプリが起動。既存 `.env` を使用し初期化しない |
| 2 | 未認証 | ログアウト状態で `http://localhost:8080/dashboard` を開く | ログイン画面へ移動 |
| 3 | 管理者の初期表示 | 既存管理者でログインしダッシュボードを開く | 進行中案件3、未完了5、本日0、超過1。すべて2、超過1、今日0、7日以内1 |
| 4 | 納期4タブ・優先度 | 各タブをクリック | すべては「入稿データ作成」（12/02・高）、「サインデザイン作成」（12/07・中）の順。超過は前者1件、今日0件、7日以内は後者1件 |
| 5 | 担当者 | プルダウンで佐藤、山田、鈴木を順に選び変更 | 佐藤の4件数は2/1/0/1、山田・鈴木は0/0/0/0。0件案内を表示 |
| 6 | 条件保持と影響範囲 | 佐藤を選びタブを切替、タブ選択後に別担当へ変更 | 担当者と選択タブはそれぞれ維持。重要情報、本人欄、案件進捗、状態別集計は変わらない |
| 7 | 管理者の本人欄 | 管理者で本人欄を見る | 「【Day11確認】年またぎ」（2027/01/15）、「【Day11確認】長期制作」（2027/03/20）の順で2件。いずれも中 |
| 8 | 一般ユーザー佐藤 | ログアウトし佐藤でログイン、「自分」を選択 | 重要情報・状態別は管理者と同じ。本人欄2件は入稿データ作成→サインデザイン作成。納期件数2/1/0/1 |
| 9 | 一般ユーザー鈴木 | 鈴木でログインし「自分」を選択 | 本人欄は「制作・現地施工」（12/18・中）1件。納期欄は4タブすべて0件 |
| 10 | 案件別進捗 | いずれかの利用者で一覧を確認 | 展示会ブース制作50%、新店舗サイン制作0%、【Day9確認用】タスク登録テスト0%・タスク未登録、【Day11確認用】長期スケジュール50%の納期順 |
| 11 | 案件46・93 | 上記Day9・Day11の案件名から詳細を開く | 46は0/0・0%、93は2/4・50%。内部IDはダッシュボードに表示しない |
| 12 | 状態別 | 画面下の案件・タスク状態を確認 | 案件4（未着手1/進行中3/完了0）、タスク9（3/2/4） |
| 13 | 不正条件 | ログイン後 `/dashboard?due=bad`、`/dashboard?assignee=0`、`/dashboard?due=today&due=all` を開く | HTTP 400。無条件の一覧にはならない。正式なエラーUIはPhase 2対象 |
| 14 | 既存機能 | タスク・案件名から詳細、案件のガントを開く。一般ユーザーで `/users` を開く | 詳細とガントを閲覧でき、一般ユーザーのユーザー管理は403 |

実DBにないLOW・NULLや6件以上は分離DB自動テストで確認した。本人によるブラウザ確認と正式承認は未実施。大規模性能、実DB停止・競合、Phase 2〜4の正式な一覧連携・UI・総合確認は引継ぎ事項であり、今回のテストで検証した範囲に未解決の失敗はない。

## 20. 本人確認・正式完了記録（2026-12-03）

利用者本人が2026-12-03（Asia/Tokyo）に確認用仮UIのブラウザ確認41項目すべてを確認し、不具合0件、気になった点は特になしと報告した。これは本人の確認結果であり、Codexによるブラウザ操作の結果ではない。同日、正式完了承認リスト8項目すべてを本人が承認し、Phase 1の実装・受入基準を満たしたものとして正式完了した。記録更新日も2026-12-03。Phase 2は別途指示待ち、Phase 2〜4は未着手、Day 13全体は未完了。

| 確認分類 | 項目数 | 本人確認済み | 不具合 |
|---|---:|---:|---:|
| 管理者での初期表示 | 5 | 5 | 0 |
| 納期タブの切り替え | 5 | 5 | 0 |
| 担当者絞り込み | 6 | 6 | 0 |
| 自分の担当タスク | 5 | 5 | 0 |
| プロジェクト別進捗一覧 | 5 | 5 | 0 |
| 優先度・詳細リンク | 4 | 4 | 0 |
| 一般ユーザー・セキュリティ | 5 | 5 | 0 |
| 既存機能の回帰確認 | 6 | 6 | 0 |
| 合計 | 41 | 41 | 0 |

本人確認済みの各項目は次のとおり。いずれも問題なし。

1. **管理者の初期表示（5）**：ダッシュボードの正常表示；重要情報が3・5・0・1件；初期担当者が「すべて」；初期タブが「すべて」；案件・タスクの状態別集計が正しい。
2. **納期タブ（5）**：「すべて」2件；「超過」は入稿データ作成1件；「今日」は0件と空案内；「7日以内」はサインデザイン作成1件；切替後も他の集計は不変。
3. **担当者絞り込み（6）**：すべて・自分・登録ユーザーの選択肢；山田太郎は4タブ0件；佐藤花子は2・1・0・1件；鈴木健太は4タブ0件；選択状態でタブ切替可能；他のサマリー・本人欄・進捗・状態別集計に影響しない。
4. **自分の担当タスク（5）**：管理者2件；佐藤花子2件；鈴木健太1件；他人・完了タスクが混在しない；8日以上先の未完了タスクも表示。
5. **案件進捗（5）**：4案件が納期順；展示会ブース制作50%・2/4；新店舗サイン制作0%・0/1；タスク未登録案件0%・0/0と未登録表示；長期スケジュール案件50%・2/4。
6. **優先度・詳細リンク（4）**：実DBに存在する優先度の日本語表記；タスク名・案件名が正しい；内部IDを利用者向けに表示しない；実装済み詳細リンクが正しい画面へ遷移。LOW・NULLはブラウザ実DBではなく分離DBの自動テストで確認。
7. **一般ユーザー・セキュリティ（5）**：一般ユーザーが閲覧可能；管理者と全体集計が一致；一般ユーザーはユーザー管理へアクセス不可；未認証時はログイン画面へ誘導；不正な担当者・納期条件はHTTP 400。
8. **既存機能（6）**：案件一覧・詳細；タスク一覧・詳細；タスク一覧・詳細に未承認の優先度表示なし；ガント表示；長期間・年またぎガント；ログアウト。

正式完了承認リスト8項目：①ブラウザ確認41項目に問題なし、②Phase 1の実装・受入基準、③開発DB59成功・分離DB80成功をPhase 2の回帰基準とする、④DBデータ・構造を維持し採番値を戻さない、⑤大規模性能測定等を後続課題として維持、⑥完了記録の更新、⑦Phase 1を独立した1コミットでGitHub mainへ通常push、⑧Phase 2着手は別途指示待ち。本人が全8項目を承認した。

正式な最終自動テスト結果は第19節の同一ソースによる開発DB **80件中59成功・21スキップ**、分離DB **80件全成功**、両環境とも失敗・エラー0、BUILD SUCCESS。改修前の既存59テストを維持し、追加21件（初回68件から追加検証で12件増）。開発DBのスキップは境界12・DB制約7・独立トランザクション1・性能1。これらをPhase 2の回帰基準とし、既存80テストの検証を維持したうえで必要なテストを追加する。今回の完了記録作業ではテストを再実行していない。

機能範囲は第4〜10節および第19節のとおり。重要情報4項目、担当者と納期のANDによる4タブ・全件数・最大5件、認証済み本人の期間制限のない未完了タスク、未完了案件最大5件の進捗・未登録・超過、東京の同一基準日、優先度順・日本語表示、状態別集計、HTTP 400、認証・認可、確認用仮UIを実装済み。タスク0件は0%、100%でも案件状態を自動変更しない。

第13・14・19節に記録した2026-12-02固定日の一致、2026-12-03の実DB集計・各担当者・案件進捗、および開発DBの行・定義・索引の保全結果を維持する。最終検証での採番値はprojects 157→165→173、tasks 115→122→129、users 150→157→164であり、本人承認どおり元に戻さない。数値は当時の実データ・日付に依存し、アプリの値を固定しない。今回DBへの新規接続・測定は行っていない。

### Phase 2への引継ぎ（実装は別途指示待ち）

- 案件一覧は `completion=incomplete` と `status=NOT_STARTED/IN_PROGRESS/COMPLETED`、タスク一覧はこれらに加え `assignee=me/登録ユーザーID`、`due=overdue/today/upcoming/through7` を確定仕様に従い実装する。through7は超過・今日・明日〜7日後の和集合で、due未指定は全期間、due指定時は未完了に限定する。
- 複合条件はAND、URLと選択状態、絞り込み前後の件数、適用・クリア、正常0件、不正・重複・矛盾・不存在担当者のHTTP 400を扱う。ダッシュボードから条件を引き継ぎ、同一データ・基準日で一覧件数を一致させる。詳細リンクを維持し日付判定・納期条件を可能な範囲で再利用する。
- 登録・編集の `assigneeId` とガントの既存パラメータ、既存一覧の納期・ID順を維持し、一覧に優先度ソートを追加しない。正式デザインはPhase 3。

第8・16・19節等に記録したSQL回数8/9回は推定値で、実測・大規模性能・優先度ソートの追加ソート評価は後続。ガント長期描画、DB・ネットワーク応答、CPU負荷、DB停止・通信障害、競合、分離DB全行比較も未検証。Phase 3・4のカンプ反映、共通アイコン、SPカード、レスポンシブ、総合自動・回帰・本人ブラウザ確認は未着手。キーワード検索、任意ソート、ページネーション、優先度登録・編集や一覧・詳細表示、CSV、ファイル、メール、2028年以降の祝日更新等も既存の後続課題として維持する。今回の本人確認は仮UIの機能確認であり、正式カンプへの完全一致・正式レスポンシブ・Phase 2連携の確認ではない。
