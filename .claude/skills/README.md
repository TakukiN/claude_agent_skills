# Android Skills 使い分けガイド

本ディレクトリには、Android（system/priv-app含む）向けの3つのSkillsが含まれています。
各Skillは単一責務（Single Responsibility）で設計されており、適切な場面で使い分けてください。

---

## Skills 一覧

| Skill名 | 主な用途 | 対象 | 種別 |
|---------|----------|------|------|
| [company-sdk-usage](./company-sdk-usage/SKILL.md) | 社内SDKの統合・利用 | 全Androidアプリ | 実装ガイド |
| [system-app-constraints](./system-app-constraints/SKILL.md) | システムアプリの制約管理 | system/priv-app | 実装ガイド |
| [android-security-review](./android-security-review/SKILL.md) | セキュリティレビュー | 全Androidアプリ | **レビュー専用** |

---

## 使い分けフローチャート

```
質問/タスク
    │
    ├─ 社内SDKの導入・設定・使い方？
    │   └─→ company-sdk-usage
    │
    ├─ system/priv-app の開発・ビルド？
    │   └─→ system-app-constraints
    │
    ├─ Binder IPC / SELinux / 署名の設定？
    │   └─→ system-app-constraints
    │
    ├─ セキュリティレビュー / 脆弱性チェック？
    │   └─→ android-security-review
    │
    ├─ 機密データの保存・暗号化？
    │   └─→ android-security-review
    │
    └─ 複合的な課題（システムアプリのセキュリティレビューなど）
        └─→ 複数のSkillを組み合わせて使用
```

---

## 詳細な使い分け

### 1. company-sdk-usage を使う場面

**トリガーキーワード:**
- 「社内SDK」「Auth SDK」「Analytics SDK」
- 「SDK導入」「SDK初期化」「SDK設定」
- 「ライブラリ依存関係」「Maven リポジトリ」

**具体例:**
- 社内認証SDKをアプリに導入したい
- SDKの初期化順序を確認したい
- APIキーの安全な管理方法を知りたい
- SDKバージョンアップ時の移行作業

**出力物:**
- SDK統合チェックリスト
- build.gradle.kts / AndroidManifest.xml の設定例
- 初期化コードのサンプル

---

### 2. system-app-constraints を使う場面

**トリガーキーワード:**
- 「system/priv-app」「システムアプリ」「特権アプリ」
- 「プラットフォーム署名」「platform key」
- 「privileged permission」「signature permission」
- 「Binder」「AIDL」「IPC」
- 「SELinux」「sepolicy」
- 「隠しAPI」「@hide」「@SystemApi」

**具体例:**
- priv-app にインストールするアプリを開発したい
- システムサービスとのBinder通信を実装したい
- SELinux ポリシーを追加したい
- privileged permission の申請・レビュー

**出力物:**
- システムアプリレビューチェックリスト
- Binder IPC の実装サンプル
- AndroidManifest.xml / SELinux ポリシーの設定例
- ブロック理由と代替案

---

### 3. android-security-review を使う場面

> ⚠️ **レビュー専用Skill** - コード生成ではなく、レビュー結果の出力に使用

**トリガーキーワード:**
- 「セキュリティレビュー」「脆弱性チェック」「監査」
- 「OWASP」「ペネトレーション」
- 「PR/MRレビュー」「差分レビュー」
- 「リスク評価」「攻撃シナリオ」

**具体例:**
- PRのセキュリティレビューを実施したい
- リリース前のセキュリティ監査
- 脆弱性の影響範囲と修正案の提示

**出力物:**
- 変更点サマリ（3行以内）
- リスク一覧（重大度: High/Med/Low、根拠、該当箇所）
- 攻撃シナリオ（成立条件、影響範囲）
- 推奨修正（具体案、差分案）
- 追加テスト観点（セキュリティ回帰テスト）

---

## 4. 実際の運用で効く「呼び出しプロンプト例」

Skillsをチームで使うときの標準コマンド例です。コピー&ペーストして使用してください。

### SDK導入・利用

```
このPRで company-sdk-usage skill を適用して、SDK利用が推奨パターンに沿っているか確認し、逸脱があれば修正案を出して。
```

```
この実装で社内SDKの初期化順序が正しいか company-sdk-usage で確認して。問題があれば正しい順序を示して。
```

```
company-sdk-usage を使って、Auth SDK と Analytics SDK の正しい統合方法を教えて。エラーハンドリングも含めて。
```

### system/priv-app 変更

```
この変更を system-app-constraints で評価して、危険な権限追加や公開面の拡大がないかチェックし、問題があればブロック理由と代替案を提示して。
```

```
system-app-constraints を適用して、この priv-app の AndroidManifest.xml をレビューして。署名、権限、exported の設定が適切か確認して。
```

```
system-app-constraints で、この Binder IPC 実装のセキュリティを評価して。呼び出し元検証が適切か、改善点があれば指摘して。
```

```
この SELinux ポリシー変更を system-app-constraints でチェックして。過剰な権限や neverallow 違反がないか確認して。
```

### セキュリティレビュー

```
この差分を android-security-review のフォーマットでセキュリティレビューして。High が1つでも出たら修正案まで提示して。
```

```
android-security-review を使って、この PR のセキュリティリスクを評価して。変更点サマリ、リスク一覧、攻撃シナリオ、推奨修正、テスト観点を出力して。
```

```
android-security-review のレビュー観点で、このコードの IPC セキュリティを重点的にチェックして。exported components、Binder、PendingIntent を確認して。
```

```
android-security-review を適用して、この WebView 実装の脆弱性を評価して。JavaScript、ファイルアクセス、URL検証を確認して。
```

### 組み合わせ利用

```
この priv-app の変更について:
1. system-app-constraints でシステム制約の観点からチェック
2. android-security-review のフォーマットでセキュリティレビュー
両方の結果を出力して。
```

```
社内 Network SDK を使った実装について:
1. company-sdk-usage で SDK 利用パターンの適切性を確認
2. android-security-review で通信セキュリティをレビュー
問題があれば修正案を出して。
```

---

## 組み合わせパターン

### パターン1: システムアプリのセキュリティレビュー

1. **system-app-constraints** でシステム固有の制約を確認
   - 署名、権限、SELinux、Binder IPC

2. **android-security-review** で一般的なセキュリティ項目を確認
   - データ保存、通信、入力検証

### パターン2: 社内SDKを使ったアプリのセキュリティレビュー

1. **company-sdk-usage** でSDKの正しい統合を確認
   - 初期化、設定、認証情報管理、エラーハンドリング

2. **android-security-review** でアプリ全体のセキュリティを確認
   - SDK以外の部分も含めた総合レビュー

### パターン3: システムアプリでの社内SDK利用

1. **system-app-constraints** でシステムアプリの制約を確認

2. **company-sdk-usage** でSDK統合方法を確認
   - システムアプリ特有の初期化タイミングに注意

---

## ディレクトリ構成

```
.claude/skills/
├── README.md                          # このファイル
├── company-sdk-usage/
│   ├── SKILL.md                       # メインドキュメント
│   ├── templates/
│   │   └── sdk-integration-checklist.md
│   ├── snippets/
│   │   ├── sdk-initialization.kt      # 既存
│   │   ├── build-config-secrets.gradle.kts
│   │   ├── auth-sdk-minimal.kt        # 最小実装例
│   │   ├── analytics-sdk-minimal.kt   # 最小実装例
│   │   └── network-sdk-minimal.kt     # 最小実装例
│   └── resources/
├── system-app-constraints/
│   ├── SKILL.md                       # メインドキュメント
│   ├── templates/
│   │   ├── system-app-review-checklist.md
│   │   └── system-app-change-checklist.md  # 事前確認チェックリスト
│   ├── snippets/
│   │   ├── binder-ipc-secure.kt
│   │   └── manifest-system-app.xml
│   └── resources/
└── android-security-review/
    ├── SKILL.md                       # メインドキュメント（レビュー専用）
    ├── templates/
    │   ├── security-review-checklist.md
    │   └── security-review-report.md  # レポート雛形
    ├── snippets/
    │   ├── secure-data-storage.kt
    │   ├── network-security-config.xml
    │   └── webview-secure.kt
    └── resources/
        └── common-vulnerabilities.md
```

---

## 注意事項

1. **TODOマーカーについて**
   - 各SKILL.md内の `TODO:` は、社内固有の情報を後から追記する箇所です
   - 社外秘情報は resources/ に記載しないでください

2. **Skillの拡張**
   - 新しいSkillを追加する場合は、単一責務を維持してください
   - 既存Skillとの重複を避け、このREADMEを更新してください

3. **レビュープロセス**
   - チェックリストは網羅的ですが、プロジェクト固有の要件を追加してください
   - セキュリティレビュー結果は適切な権限を持つ担当者のみがアクセスできるようにしてください

4. **android-security-review の出力フォーマット**
   - レビュー結果は必ず SKILL.md で定義されたフォーマットに従って出力してください
   - High リスクが検出された場合は、必ず修正案を提示してください

---

## クイックリファレンス

| やりたいこと | 使うSkill | プロンプト例 |
|-------------|----------|-------------|
| SDK導入確認 | company-sdk-usage | 「company-sdk-usage で SDK利用パターンを確認して」 |
| SDK初期化順序 | company-sdk-usage | 「SDK初期化順序が正しいか確認して」 |
| priv-app 権限確認 | system-app-constraints | 「system-app-constraints で権限追加をチェックして」 |
| SELinux 確認 | system-app-constraints | 「SELinux ポリシーを評価して」 |
| PR セキュリティ | android-security-review | 「android-security-review のフォーマットでレビューして」 |
| 脆弱性チェック | android-security-review | 「セキュリティリスクを評価して」 |
