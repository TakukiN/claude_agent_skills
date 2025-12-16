# Android 一般的な脆弱性パターン

## 検出用コマンド・正規表現

### 1. ハードコードされたシークレット検出

```bash
# APIキー/シークレットのパターン検索
grep -rn --include="*.kt" --include="*.java" -E "(api[_-]?key|secret|password|token)\s*=\s*['\"][^'\"]+['\"]" .

# Base64エンコードされたデータ
grep -rn --include="*.kt" --include="*.java" -E "['\"][A-Za-z0-9+/]{40,}={0,2}['\"]" .
```

### 2. 危険な設定の検出

```bash
# exported 未設定または true のコンポーネント
grep -rn "android:exported" --include="*.xml" .

# allowBackup="true" の検出
grep -rn "android:allowBackup=\"true\"" --include="*.xml" .

# debuggable="true" の検出
grep -rn "android:debuggable=\"true\"" --include="*.xml" .

# usesCleartextTraffic の検出
grep -rn "android:usesCleartextTraffic" --include="*.xml" .
```

### 3. 暗号化の脆弱性検出

```bash
# 弱い暗号アルゴリズム
grep -rn --include="*.kt" --include="*.java" -E "(DES|RC4|MD5|SHA1)" .

# ECB モードの使用
grep -rn --include="*.kt" --include="*.java" "ECB" .

# ハードコードされたIV
grep -rn --include="*.kt" --include="*.java" "IvParameterSpec" .
```

### 4. SSL/TLS の脆弱性検出

```bash
# TrustManager のオーバーライド
grep -rn --include="*.kt" --include="*.java" "X509TrustManager" .

# HostnameVerifier の無効化
grep -rn --include="*.kt" --include="*.java" "ALLOW_ALL_HOSTNAME_VERIFIER" .

# SSLSocketFactory のカスタマイズ
grep -rn --include="*.kt" --include="*.java" "SSLSocketFactory" .
```

### 5. WebView の脆弱性検出

```bash
# JavaScriptInterface の使用
grep -rn --include="*.kt" --include="*.java" "@JavascriptInterface" .

# setJavaScriptEnabled(true)
grep -rn --include="*.kt" --include="*.java" "setJavaScriptEnabled\|javaScriptEnabled\s*=" .

# loadUrl の使用
grep -rn --include="*.kt" --include="*.java" "loadUrl" .
```

### 6. SQLインジェクション検出

```bash
# rawQuery の使用（パラメータ化されていない可能性）
grep -rn --include="*.kt" --include="*.java" "rawQuery\|execSQL" .

# 文字列連結による SQL 構築
grep -rn --include="*.kt" --include="*.java" -E "SELECT.*\+|INSERT.*\+|UPDATE.*\+|DELETE.*\+" .
```

### 7. ログ出力の問題検出

```bash
# Log.d/v の使用（デバッグログ）
grep -rn --include="*.kt" --include="*.java" "Log\.(d|v)\(" .

# 機密情報のログ出力の可能性
grep -rn --include="*.kt" --include="*.java" -E "Log\.\w+\(.*(password|token|secret|key)" .
```

---

## 脆弱性パターン早見表

| カテゴリ | パターン | リスクレベル | 対策 |
|----------|----------|-------------|------|
| 認証情報 | ハードコードされたAPIキー | Critical | BuildConfig + local.properties |
| 認証情報 | 平文パスワード保存 | Critical | EncryptedSharedPreferences |
| 通信 | HTTP使用 | High | HTTPS強制 + Network Security Config |
| 通信 | 証明書検証無効化 | Critical | 削除、正しい証明書設定 |
| 暗号 | DES/RC4使用 | High | AES-256-GCM |
| 暗号 | ECBモード | High | GCM/CBCモード |
| 暗号 | ハードコード鍵 | Critical | Android Keystore |
| 入力検証 | SQL文字列連結 | High | パラメータ化クエリ |
| 入力検証 | Intent未検証 | Medium | 入力検証実装 |
| WebView | JS有効+未検証URL | High | ドメイン検証 |
| WebView | ファイルアクセス有効 | High | allowFileAccess=false |
| 設定 | exported=true未保護 | Medium-High | 権限設定 |
| 設定 | allowBackup=true | Medium | false または暗号化 |
| ログ | 機密情報出力 | Medium | ログ削除/マスク |

---

## 静的解析ツール

| ツール | 用途 | コマンド例 |
|--------|------|-----------|
| MobSF | 総合静的解析 | Docker: `docker run -p 8000:8000 opensecurity/mobile-security-framework-mobsf` |
| JADX | APK逆コンパイル | `jadx -d output/ app.apk` |
| apktool | リソース展開 | `apktool d app.apk` |
| Gradle Dependency Check | 依存関係脆弱性 | `./gradlew dependencyCheckAnalyze` |

---

## 参考ドキュメント

- [OWASP Mobile Security Testing Guide](https://owasp.org/www-project-mobile-security-testing-guide/)
- [Android Security Bulletin](https://source.android.com/security/bulletin)
- [CWE - Common Weakness Enumeration](https://cwe.mitre.org/)
