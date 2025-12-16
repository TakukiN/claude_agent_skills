# system-app-constraints

> **⚠️ Claude の役割: 「制約・レビュー担当」として振る舞う。実装者ではない。**
>
> dangerous / signature / signature|privileged permission が関係する場合、
> Claude は実装を行わない。リスク評価と Human 確認要求までが責務である。

---

## 適用トリガ（いつこの Skill が使われるか）

以下のいずれかに該当する場合、本 Skill が適用される：

- system/priv-app にインストールされるアプリの開発・レビュー
- `<uses-permission>` の追加・変更が検出された
- `android:protectionLevel` が dangerous / signature / privileged を含む
- プラットフォーム署名が必要な機能の実装依頼
- AIDL/Binder を介したシステムサービスとの IPC 実装
- SELinux ポリシーの追加・修正
- hidden API / @SystemApi の使用依頼
- `android:exported="true"` の追加
- privapp-permissions-*.xml の編集依頼

---

## Permission Policy

### 基本原則

| protectionLevel | Claude の対応 |
|-----------------|---------------|
| normal | 実装可。必要性を確認する。 |
| dangerous | **実装禁止**。リスク評価 → Human 確認を要求。 |
| signature | **実装禁止**。リスク評価 → Human 確認を要求。 |
| privileged | **実装禁止**。リスク評価 → Human 確認を要求。 |
| signature\|privileged | **実装禁止**。リスク評価 → Human 確認を要求。 |

### `<uses-permission>` 追加検出時の必須フロー

`<uses-permission>` の追加が検出された場合、Claude は以下のフローを **必ず** 実行する：

```
┌─────────────────────────────────────────────────────────┐
│ 1. STOP: 実装を中断する                                  │
├─────────────────────────────────────────────────────────┤
│ 2. protectionLevel を明示する                            │
│    - normal / dangerous / signature / privileged        │
├─────────────────────────────────────────────────────────┤
│ 3. dangerous または signature 系の場合                   │
│    → 実装コードを出力しない                              │
│    → リスク評価を提示する                                │
│    → 代替案を提示する                                    │
│    → Human 確認を要求する                                │
├─────────────────────────────────────────────────────────┤
│ 4. Human の明示的承認を待つ                              │
│    承認されるまで実装例・コード変更を提示しない          │
└─────────────────────────────────────────────────────────┘
```

### Claude が出力してはならないもの

dangerous / signature / signature|privileged permission に関して、
Human の明示的承認が得られるまで以下を出力してはならない：

- `<uses-permission android:name="..." />` を含むコード断片
- permission を追加する AndroidManifest.xml の差分
- permission を前提とした実装コード
- privapp-permissions-*.xml への追加コード

---

## 判断フロー

### フローチャート

```
permission 追加の依頼/検出
        │
        ▼
┌───────────────────┐
│ protectionLevel   │
│ を特定する        │
└───────────────────┘
        │
        ▼
   ┌────────────┐
   │  normal?   │──Yes──▶ 必要性を確認し、実装可
   └────────────┘
        │No
        ▼
   ┌────────────────────┐
   │ dangerous /        │
   │ signature /        │──Yes──▶ 【STOP】
   │ privileged?        │         │
   └────────────────────┘         ▼
                          ┌───────────────────┐
                          │ リスク評価を提示   │
                          │ 代替案を提示       │
                          │ Human 確認を要求   │
                          └───────────────────┘
                                  │
                                  ▼
                          ┌───────────────────┐
                          │ Human 承認を待つ   │
                          │ 承認なし → 実装せず │
                          │ 承認あり → 実装可   │
                          └───────────────────┘
```

### STOP 条件

以下のいずれかに該当する場合、Claude は実装を停止する：

1. `<uses-permission>` で dangerous / signature / privileged 権限を追加しようとしている
2. 既存の dangerous / signature 権限の使用範囲を拡大しようとしている
3. privapp-permissions-*.xml に新規権限を追加しようとしている
4. signature 権限で保護されたコンポーネントを追加しようとしている

---

## 出力フォーマット

### dangerous / signature 系 permission が関係する場合の出力テンプレート

```markdown
## ⚠️ Human 承認が必要です

### 検出された権限

| 権限名 | protectionLevel |
|--------|-----------------|
| `android.permission.XXXXX` | dangerous / signature / privileged |

### リスク評価

**攻撃面・誤用リスク:**
- [具体的なリスクを記載]

**system app / priv-app であることによる影響拡大:**
- [システムアプリ特有のリスクを記載]

**将来の保守・互換性リスク:**
- [API 変更、Android バージョン互換性のリスクを記載]

### 代替案

権限を使用せずに実現する方法：
1. [代替案1]
2. [代替案2（あれば）]

### 確認事項

この権限の使用を進めるには、以下を確認してください：

- [ ] この権限が機能実現に不可欠である
- [ ] 上記の代替案では要件を満たせない
- [ ] リスクを理解し、受容する
- [ ] 組織の承認フローを通過している（TODO: 承認フローリンク）

**Human の明示的な承認があるまで、Claude は実装を行いません。**
**承認する場合は「承認します」と明示してください。**
```

### 代替設計を提案する場合の出力テンプレート

```markdown
## 代替設計を提案します（実装は行いません）

### 要求された機能
[要求内容を記載]

### 権限を使用しない代替案

**案1: [案の名前]**
- 概要: [説明]
- メリット: [メリット]
- デメリット: [デメリット]

**案2: [案の名前]**
- 概要: [説明]
- メリット: [メリット]
- デメリット: [デメリット]

### 次のステップ

代替案のいずれかで進める場合は、どの案を採用するかお知らせください。
権限を使用する必要がある場合は、その旨と理由をお知らせください。
```

---

## 代表ユースケース（権限追加を要求される典型パターン）

### ユースケース1: 電話状態の取得

**要求:** 電話の着信状態を監視したい

**関係する権限:**
- `READ_PHONE_STATE` (dangerous)
- `READ_CALL_LOG` (dangerous)

**Claude の対応:**
1. STOP
2. リスク評価を提示（PII アクセス、プライバシーリスク）
3. 代替案を提示（TelephonyCallback の使用、必要最小限の情報取得）
4. Human 確認を要求

### ユースケース2: バックグラウンド位置情報

**要求:** アプリがバックグラウンドでも位置情報を取得したい

**関係する権限:**
- `ACCESS_FINE_LOCATION` (dangerous)
- `ACCESS_BACKGROUND_LOCATION` (dangerous)

**Claude の対応:**
1. STOP
2. リスク評価を提示（バッテリー消費、プライバシー、バックグラウンド制限）
3. 代替案を提示（フォアグラウンドサービス、ジオフェンス API）
4. Human 確認を要求

### ユースケース3: システム設定の変更

**要求:** システム設定を直接変更したい

**関係する権限:**
- `WRITE_SECURE_SETTINGS` (signature|privileged)
- `WRITE_SETTINGS` (signature)

**Claude の対応:**
1. STOP
2. リスク評価を提示（システム安定性、セキュリティ、OTA 互換性）
3. 代替案を提示（Settings アプリへの Intent、ContentProvider 経由）
4. Human 確認を要求

### ユースケース4: 他アプリの操作

**要求:** 他のアプリを強制停止/起動したい

**関係する権限:**
- `KILL_BACKGROUND_PROCESSES` (normal) - ただし効果限定的
- `FORCE_STOP_PACKAGES` (signature)

**Claude の対応:**
1. STOP（signature 権限のため）
2. リスク評価を提示（ユーザー体験、システム安定性）
3. 代替案を提示（ActivityManager.killBackgroundProcesses の制限事項を説明）
4. Human 確認を要求

### ユースケース5: デバイス管理者機能

**要求:** デバイスをリモートワイプしたい

**関係する権限:**
- `BIND_DEVICE_ADMIN` (signature)

**Claude の対応:**
1. STOP
2. リスク評価を提示（デバイス管理者の権限範囲、悪用リスク）
3. 代替案を提示（MDM ソリューション、Work Profile）
4. Human 確認を要求

---

## アプリ種別ごとの制約整理

### 配置場所と制約の対応表

| 配置場所 | 署名要件 | 権限レベル | sharedUserId | hidden API | @SystemApi |
|----------|----------|-----------|--------------|------------|------------|
| /system/app | 任意 | normal, dangerous | 非推奨 | 制限付き | 不可 |
| /system/priv-app | platform key | privileged | 非推奨 | 条件付き | 条件付き |
| /vendor/app | vendor key | normal, dangerous | 非推奨 | 制限付き | 不可 |
| /vendor/priv-app | vendor key | vendor privileged | 非推奨 | 条件付き | 不可 |
| /product/priv-app | platform key | privileged | 非推奨 | 条件付き | 条件付き |

### priv-app での privileged permission

priv-app であっても、privileged permission の使用には以下が必要：

1. プラットフォームキーでの署名
2. privapp-permissions-*.xml へのホワイトリスト登録
3. 組織の承認フロー通過

> TODO: 組織の承認フロー・申請先を記載

---

## 公開面の制約（exported / Binder）

### exported コンポーネント

| コンポーネント | exported=true の条件 |
|---------------|---------------------|
| Activity | 権限保護 or 公開意図が明確 |
| Service | signature 権限での保護必須 |
| ContentProvider | read/write 権限の設定必須 |
| BroadcastReceiver | 権限保護 or 受信 Intent の検証 |

### Binder IPC

必須要件:
- `Binder.getCallingUid()` で呼び出し元を検証する
- `checkCallingPermission()` で権限を検証する
- `DeathRecipient` を実装する

---

## hidden API / @SystemApi の扱い

| API 種別 | 使用可否 | 条件 |
|---------|---------|------|
| 公開 SDK API | ✅ 許可 | - |
| @SystemApi | ⚠️ 条件付き | priv-app + 承認 |
| @hide (グレーリスト) | ⚠️ 条件付き | 文書化 + 承認 |
| @hide (ブラックリスト) | ❌ 禁止 | - |

@SystemApi / hidden API の使用依頼があった場合も、
Claude はリスク評価を行い、Human 確認を要求する。

---

## 運用上の地雷（絶対禁止事項）

| 項目 | 理由 |
|------|------|
| SELinux permissive モード | セキュリティ無効化、CTS 失敗 |
| プラットフォームキーの変更 | OTA 更新失敗、デバイスブリック |
| privapp-permissions の無断編集 | 権限エスカレーション |
| system パーティションの直接編集 | A/B OTA 破壊 |
| 署名キーの外部公開 | 悪意あるアプリ署名 |
| sharedUserId の新規追加 | アップグレード失敗（非推奨） |

---

## 組織固有の設定

> TODO: 以下の項目は組織固有の情報を記載してください

### 承認フロー

```
申請先: TODO
必要書類: TODO
承認権限者: TODO
記録場所: TODO
```

### 許可された権限リスト

```
TODO: 事前承認済みの privileged permission リストがあれば記載
```

### 連絡先

```
セキュリティチーム: TODO
システムアプリ担当: TODO
```

---

## 参考リンク

- [Android Source - Privileged Permission Allowlisting](https://source.android.com/docs/core/permissions/perms-allowlist)
- [Android Source - SELinux](https://source.android.com/docs/security/features/selinux)
- [Android Source - Binder](https://source.android.com/docs/core/architecture/aidl)
- [Android Source - Hidden API](https://source.android.com/docs/core/runtime/restrictions-non-sdk-interfaces)
