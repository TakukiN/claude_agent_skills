# Claude Agent Skills for Android

Android system/priv-app 向けの Claude Code Skills および GitHub Copilot Instructions を提供するプロジェクトです。

## 目的

本プロジェクトは、Android システムアプリ開発における以下の課題を解決します：

1. **AI コード生成の安全性確保**
   - Claude Code / GitHub Copilot が危険なコードを生成しないようにする
   - セキュリティ制約を強制するルールを提供する

2. **社内 SDK 利用の標準化**
   - 社内 SDK の正しい利用パターンを定義する
   - Android Framework API の直接使用を制限する

3. **システムアプリ開発の制約管理**
   - system app / priv-app / platform 署名アプリの制約を明文化する
   - 危険な権限（dangerous / signature / privileged）の使用を制御する

4. **セキュリティレビューの標準化**
   - OWASP Mobile Top 10 に基づくレビュー観点を提供する
   - 統一されたレビュー出力フォーマットを定義する

## 構成

```
.
├── .claude/skills/                    # Claude Code Skills
│   ├── README.md                      # Skills 使い分けガイド
│   ├── company-sdk-usage/             # 社内 SDK 利用ガイド
│   │   ├── SKILL.md
│   │   ├── templates/
│   │   └── snippets/
│   ├── system-app-constraints/        # システムアプリ制約
│   │   ├── SKILL.md
│   │   ├── templates/
│   │   └── snippets/
│   └── android-security-review/       # セキュリティレビュー
│       ├── SKILL.md
│       ├── templates/
│       ├── snippets/
│       └── resources/
├── .github/
│   └── copilot-instructions.md        # GitHub Copilot Instructions
└── app/                               # サンプル Android アプリ（参照用）
```

## Skills 概要

| Skill | 用途 | 種別 |
|-------|------|------|
| company-sdk-usage | 社内 SDK の統合・利用ガイド | 実装ガイド |
| system-app-constraints | システムアプリの制約・権限管理 | 制約・レビュー |
| android-security-review | セキュリティレビュー | レビュー専用 |

### company-sdk-usage

- SDK 初期化手順（順序・スレッド制約・ライフサイクル）
- 推奨/禁止パターン
- エラーハンドリング指針
- 「Android Framework API を直接使わず SDK を使う」強制

### system-app-constraints

- **Claude は「制約・レビュー担当」として振る舞う（実装者ではない）**
- dangerous / signature / privileged permission が関係する場合、実装を行わない
- リスク評価と Human 確認要求までが責務
- アプリ種別ごとの制約整理（system app / priv-app / platform 署名）

### android-security-review

- レビュー専用 Skill
- 出力フォーマット：変更点サマリ → リスク一覧 → 攻撃シナリオ → 推奨修正 → テスト観点
- OWASP Mobile Top 10 に基づくレビュー観点

## 使用方法

### Claude Code での使用

```bash
# プロジェクトディレクトリで Claude Code を起動
claude

# Skills は自動的に読み込まれる
# 呼び出し例:
# - "company-sdk-usage で SDK 利用パターンを確認して"
# - "system-app-constraints で権限追加をチェックして"
# - "android-security-review のフォーマットでレビューして"
```

### GitHub Copilot での使用

`.github/copilot-instructions.md` が自動的に適用されます。

## カスタマイズ

### 社内固有情報の追加

各 SKILL.md 内の `TODO:` マーカーを検索し、社内固有の情報を追記してください：

- SDK 名・バージョン
- Maven リポジトリ URL
- 承認フロー・申請先
- 許可された権限リスト

### Skills の拡張

新しい Skill を追加する場合：

1. `.claude/skills/<skill-name>/` ディレクトリを作成
2. `SKILL.md` を作成（適用トリガ、出力形式、ユースケースを含める）
3. 必要に応じて `templates/`, `snippets/`, `resources/` を追加
4. `.claude/skills/README.md` を更新

## 注意事項

- 社外秘情報は `resources/` に記載しないでください
- セキュリティレビュー結果は適切なアクセス制御を行ってください
- `TODO:` マーカーの情報は推測で埋めず、正確な情報を記載してください

## ライセンス

社内利用専用

## 関連ドキュメント

- [Android Source - Privileged Permission Allowlisting](https://source.android.com/docs/core/permissions/perms-allowlist)
- [Android Source - SELinux](https://source.android.com/docs/security/features/selinux)
- [OWASP Mobile Top 10](https://owasp.org/www-project-mobile-top-10/)
