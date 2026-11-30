# Kumitate 開発ルール

## プロジェクト・技術
空間デザイン会社のディレクター・制作スタッフ向け制作進行管理アプリ。個人開発、目安17日・各5時間。Mustと案件別ガントを優先し、Should/CouldはMust完成・確認後に検討する。Windows、VSCode、GitHub、Docker Compose、Java 21、Spring Boot、Spring Security、Thymeleaf、HTML/CSS/JavaScript、MyBatis、MySQL 8.0、Maven Wrapperを使用する。既存の依存バージョンを尊重し、変更時は理由を説明する。

## 資料と優先順位
- 機能、操作、URL、権限は `documents/Kumitate_仕様書_v1.2.html`。
- DB・初期データは `documents/Kumitate_DB_design_v1.1.html`。未検証事項は実DBで確認する。
- レイアウトとガントの視覚表現は `Kumitate_design_comps_16screens_PNG/`。機能要件は仕様書を優先する。色だけに依存しない。
- 配色・フォント・余白・部品は `documents/Kumitate_design_guideline.html`。画面画像と異なる場合は画面の完成イメージを優先し、識別性を確保する。
- `wireframe/` は情報構造・導線、`logo/` は素材。Figma原本は使用しない。企画書・サイトマップは背景資料。
- 未解決の矛盾・不足は勝手に仕様変更せず、差異と推奨案を利用者に提示する。資料は削除・上書きしない。

## 決定事項
認証必須、担当者はusers参照。案件状態は未着手・進行中・完了。工程テンプレート・公開サイト等、仕様書のMust外は必須対象外。PC優先でタブレット、スマートフォンにも対応。破壊的なDB操作は事前に利用者へ確認する。

## 構成と責務
Javaパッケージは `com.kumitate`。`controller` はHTTP受付と画面への受け渡し、`service` は業務ルールとトランザクション、`mapper` はMyBatisによるDB操作、`model` はドメインデータ、`form` は入力と検証、`dto` は画面向けデータ、`config` は設定。SQLはresources/mapper、画面はresources/templates、CSS・JS・画像はresources/static、テストはsrc/testに置く。必要なものから作り過度に抽象化しない。

## 実装・安全性
読みやすい命名と責務分離を心がけ、不要な依存を増やさない。日本語文言は資料に合わせる。Spring Securityでサーバー側認証・認可、BCrypt、CSRF対策を実装し、ThymeleafのエスケープとMyBatisのパラメータバインディングを使う。秘密情報・パスワードはGitやログに含めない。Day 1の仮の公開設定はDay 3で置き換える。

## Gitと進め方
作業前にブランチと `git status` を確認し、既存の未コミット変更を尊重する。commit・pushは利用者の確認後のみ。作業ごとに方針を説明し、実装、適切なビルド・テスト・動作確認、変更点と確認結果の報告を行う。未確認事項を明記し、初心者に必要な仕組みを平易に説明する。`DEVELOPMENT_PLAN.md` の進捗を作業終了時に更新し、次の作業を提案する。
