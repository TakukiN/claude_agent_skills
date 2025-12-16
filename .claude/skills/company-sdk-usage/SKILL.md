# company-sdk-usage

## 適用トリガ（いつ使うか）
- 社内SDK（プロプライエタリライブラリ）の利用方法について質問されたとき
- 社内SDKを使ったコードを実装・レビューするとき
- 社内SDKの初期化、設定、依存関係の追加が必要なとき
- SDKバージョンアップ時の移行ガイダンスが必要なとき
- Android framework APIの直接利用を避けてSDK経由にすべきか判断するとき

## 出力形式（どう返すか）
- コード例：Kotlin/Java のスニペット形式
- 設定例：build.gradle.kts / AndroidManifest.xml の差分形式
- チェックリスト：Markdown チェックボックス形式
- 説明：箇条書き + コードブロック

## 代表ユースケース
1. 社内認証SDK（Auth SDK）のセットアップと利用
2. 社内ログ収集SDK（Analytics SDK）の導入
3. 社内ネットワークライブラリの設定
4. SDK間の依存関係解決
5. エラーハンドリングとリトライ戦略の実装

---

## 概要
社内プロプライエタリSDKの正しい利用方法、初期化パターン、設定手順をガイドするSkillです。

---

## 対象SDK一覧

> TODO: 社内で利用可能なSDKの一覧を記載してください

| SDK名 | 現行バージョン | 用途 | 必須/任意 | スレッド制約 |
|-------|---------------|------|----------|-------------|
| TODO: Auth SDK | TODO: x.y.z | 認証・認可 | TODO | TODO: Main/Any |
| TODO: Analytics SDK | TODO: x.y.z | ログ収集・分析 | TODO | TODO: Main/Any |
| TODO: Network SDK | TODO: x.y.z | API通信 | TODO | TODO: Main/Any |
| TODO: Crash SDK | TODO: x.y.z | クラッシュレポート | TODO | TODO: Main/Any |
| TODO: Push SDK | TODO: x.y.z | プッシュ通知 | TODO | TODO: Main/Any |

---

## SDK初期化手順

### 初期化順序

SDKは以下の順序で初期化してください。依存関係により順序が重要です。

```
1. Crash SDK        ← 最優先（他SDKのクラッシュもキャプチャするため）
2. Analytics SDK    ← Crash SDKに依存
3. Auth SDK         ← Analytics SDKにイベント送信
4. Network SDK      ← Auth SDKのトークンを使用
5. Push SDK         ← Auth SDK / Network SDKに依存
```

> TODO: 実際の社内SDK依存関係グラフを記載

### スレッド制約

| SDK | 初期化スレッド | API呼び出しスレッド | 備考 |
|-----|---------------|-------------------|------|
| TODO: Crash SDK | Main Thread 必須 | Any | TODO |
| TODO: Analytics SDK | Main Thread 必須 | Any | TODO |
| TODO: Auth SDK | Main Thread 推奨 | Any (コールバックはMain) | TODO |
| TODO: Network SDK | Any | Any | TODO |
| TODO: Push SDK | Main Thread 必須 | Main Thread 必須 | TODO |

### ライフサイクル連携

```kotlin
class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // ✅ Application.onCreate() で初期化するSDK
        initializeCrashSdk()      // 1. 最優先
        initializeAnalyticsSdk()  // 2. Crash後
        initializeAuthSdk()       // 3. Analytics後
    }

    // ✅ 遅延初期化が許容されるSDK（必要時に初期化）
    fun initializeNetworkSdkIfNeeded() {
        NetworkSdk.initializeIfNeeded(this)
    }
}

class MainActivity : AppCompatActivity() {

    override fun onStart() {
        super.onStart()
        // TODO: フォアグラウンド復帰時に必要な処理
    }

    override fun onStop() {
        super.onStop()
        // TODO: バックグラウンド移行時に必要な処理
    }
}
```

### ProcessLifecycleOwner との連携

```kotlin
class SdkLifecycleObserver : DefaultLifecycleObserver {

    override fun onStart(owner: LifecycleOwner) {
        // アプリがフォアグラウンドに
        // TODO: セッション開始などの処理
    }

    override fun onStop(owner: LifecycleOwner) {
        // アプリがバックグラウンドに
        // TODO: セッション終了、データフラッシュなど
    }
}

// Application.onCreate() で登録
ProcessLifecycleOwner.get().lifecycle.addObserver(SdkLifecycleObserver())
```

---

## 典型ユースケース別パターン

### ユースケース1: 認証フロー

#### ✅ 推奨パターン

```kotlin
class LoginViewModel(
    private val authSdk: AuthSdk  // DI経由で注入
) : ViewModel() {

    fun login(email: String, password: String) {
        viewModelScope.launch {
            // SDK経由で認証
            authSdk.login(email, password)
                .onSuccess { token ->
                    // 成功時の処理
                }
                .onFailure { error ->
                    handleAuthError(error)
                }
        }
    }

    private fun handleAuthError(error: Throwable) {
        when (error) {
            is AuthSdk.InvalidCredentialsException -> { /* 認証情報エラー */ }
            is AuthSdk.NetworkException -> { /* ネットワークエラー */ }
            is AuthSdk.RateLimitException -> { /* レート制限 */ }
            else -> { /* 予期せぬエラー */ }
        }
    }
}
```

#### ❌ 禁止パターン

```kotlin
// ❌ SDK を使わずに直接 API を叩く
class BadLoginViewModel : ViewModel() {
    fun login(email: String, password: String) {
        // ❌ 禁止: OkHttp/Retrofit で直接認証APIを呼ぶ
        val client = OkHttpClient()
        val request = Request.Builder()
            .url("https://auth.example.com/login")  // ❌ 直接API呼び出し
            .build()
    }
}

// ❌ シングルトンで直接アクセス
class AnotherBadViewModel : ViewModel() {
    fun login() {
        // ❌ 禁止: グローバルインスタンス直接参照
        AuthSdk.getInstance().login(...)
    }
}
```

### ユースケース2: イベントログ送信

#### ✅ 推奨パターン

```kotlin
// SDK のイベント定義を使用
sealed class AnalyticsEvent {
    data class ScreenView(val screenName: String) : AnalyticsEvent()
    data class ButtonClick(val buttonId: String) : AnalyticsEvent()
    data class Purchase(val itemId: String, val amount: Long) : AnalyticsEvent()
}

class AnalyticsTracker(
    private val analyticsSdk: AnalyticsSdk
) {
    fun track(event: AnalyticsEvent) {
        when (event) {
            is AnalyticsEvent.ScreenView ->
                analyticsSdk.trackScreenView(event.screenName)
            is AnalyticsEvent.ButtonClick ->
                analyticsSdk.trackEvent("button_click", mapOf("id" to event.buttonId))
            is AnalyticsEvent.Purchase ->
                analyticsSdk.trackPurchase(event.itemId, event.amount)
        }
    }
}
```

#### ❌ 禁止パターン

```kotlin
// ❌ Firebase Analytics を直接使用（社内SDKをバイパス）
class BadTracker {
    fun track(eventName: String) {
        // ❌ 禁止: 社内Analytics SDKを使わない
        Firebase.analytics.logEvent(eventName, null)
    }
}
```

### ユースケース3: ネットワークリクエスト

#### ✅ 推奨パターン

```kotlin
interface ApiService {
    // SDK提供のRetrofitインスタンスを使用
}

class Repository(
    private val networkSdk: NetworkSdk
) {
    suspend fun fetchData(): Result<Data> {
        // SDK経由でリクエスト（認証ヘッダー自動付与）
        return networkSdk.get<Data>("/api/data")
    }
}
```

#### ❌ 禁止パターン

```kotlin
// ❌ 独自のOkHttpClient/Retrofitインスタンスを作成
class BadRepository {
    private val client = OkHttpClient.Builder().build()  // ❌ 禁止

    // ❌ 認証ヘッダーを手動で付与
    private fun addAuthHeader(request: Request): Request {
        return request.newBuilder()
            .addHeader("Authorization", "Bearer ${getToken()}")
            .build()
    }
}
```

---

## 互換性情報

### minSdk / targetSdk 互換性

> TODO: 各SDKの対応バージョンを記載

| SDK | minSdk | targetSdk | 備考 |
|-----|--------|-----------|------|
| TODO: Auth SDK | TODO: 21 | TODO: 34 | TODO |
| TODO: Analytics SDK | TODO: 21 | TODO: 34 | TODO |
| TODO: Network SDK | TODO: 21 | TODO: 34 | TODO |
| TODO: Crash SDK | TODO: 21 | TODO: 34 | TODO |
| TODO: Push SDK | TODO: 26 | TODO: 34 | TODO: API 26未満は非対応 |

### SDKバージョン別差分

> TODO: メジャーバージョン間の破壊的変更を記載

#### Auth SDK

| バージョン | 変更内容 | 移行方法 |
|-----------|---------|----------|
| TODO: 2.x → 3.x | TODO: 変更内容 | TODO: 移行手順 |
| TODO: 1.x → 2.x | TODO: 変更内容 | TODO: 移行手順 |

#### Analytics SDK

| バージョン | 変更内容 | 移行方法 |
|-----------|---------|----------|
| TODO: 2.x → 3.x | TODO: 変更内容 | TODO: 移行手順 |

#### Network SDK

| バージョン | 変更内容 | 移行方法 |
|-----------|---------|----------|
| TODO: 2.x → 3.x | TODO: 変更内容 | TODO: 移行手順 |

### 非推奨API一覧

> TODO: 各SDKの非推奨APIを記載

| SDK | 非推奨API | 代替API | 削除予定バージョン |
|-----|----------|---------|------------------|
| TODO: Auth SDK | TODO: `login(callback)` | TODO: `suspend fun login()` | TODO: 4.0 |
| TODO: Analytics SDK | TODO | TODO | TODO |

---

## エラーハンドリング指針

### 例外 vs 戻り値

| SDK | エラー表現 | 備考 |
|-----|-----------|------|
| TODO: Auth SDK | TODO: `Result<T>` / 例外 | TODO |
| TODO: Analytics SDK | TODO: 例外なし（失敗は無視） | TODO |
| TODO: Network SDK | TODO: `Result<T>` | TODO |

### 共通エラー型

```kotlin
// TODO: 社内SDK共通のエラー型を記載
sealed class SdkError : Exception() {
    // ネットワーク系
    data class NetworkError(val cause: Throwable) : SdkError()
    data class TimeoutError(val timeoutMs: Long) : SdkError()

    // 認証系
    object UnauthorizedError : SdkError()
    object TokenExpiredError : SdkError()

    // サーバー系
    data class ServerError(val code: Int, val message: String) : SdkError()

    // クライアント系
    data class ValidationError(val field: String, val reason: String) : SdkError()
}
```

### リトライ戦略

```kotlin
// ✅ 推奨: SDK提供のリトライ機能を使用
suspend fun <T> retryWithSdk(
    maxRetries: Int = 3,
    block: suspend () -> Result<T>
): Result<T> {
    var lastError: Throwable? = null

    repeat(maxRetries) { attempt ->
        val result = block()
        if (result.isSuccess) return result

        lastError = result.exceptionOrNull()

        // リトライ可能なエラーか判定
        if (!isRetryable(lastError)) {
            return result
        }

        // Exponential backoff
        delay(calculateBackoff(attempt))
    }

    return Result.failure(lastError ?: Exception("Unknown error"))
}

private fun isRetryable(error: Throwable?): Boolean {
    return when (error) {
        is SdkError.NetworkError -> true
        is SdkError.TimeoutError -> true
        is SdkError.ServerError -> error.code in 500..599
        else -> false
    }
}

private fun calculateBackoff(attempt: Int): Long {
    // TODO: 社内SDKのバックオフ推奨値を記載
    return minOf(1000L * (1 shl attempt), 30_000L)
}
```

### フォールバック戦略

```kotlin
// ✅ 推奨: 段階的フォールバック
suspend fun fetchDataWithFallback(): Data {
    // 1. プライマリ: SDK経由
    networkSdk.get<Data>("/api/data")
        .onSuccess { return it }

    // 2. フォールバック: キャッシュ
    cacheRepository.get<Data>("data")
        ?.let { return it }

    // 3. 最終フォールバック: デフォルト値
    return Data.DEFAULT
}

// ❌ 禁止: SDK失敗時に直接API呼び出しにフォールバック
suspend fun badFallback(): Data {
    return try {
        networkSdk.get<Data>("/api/data").getOrThrow()
    } catch (e: Exception) {
        // ❌ 禁止: SDKをバイパスして直接呼び出し
        directApiCall()
    }
}
```

---

## 禁止事項

### 1. Android Framework API の直接使用

以下の機能は**必ずSDK経由**で利用すること。直接のAndroid Framework API呼び出しは禁止。

| 機能 | 禁止するAPI | 使用すべきSDK |
|------|------------|--------------|
| 認証 | AccountManager, 直接HTTP | Auth SDK |
| 分析 | Firebase Analytics直接 | Analytics SDK |
| 通信 | OkHttpClient直接生成 | Network SDK |
| クラッシュ | ACRA, Bugsnag直接 | Crash SDK |
| プッシュ | FCM直接 | Push SDK |

### 2. ハードコードされた認証情報

- SDK初期化時にAPIキー/シークレットをソースコードに直接記述しない
- BuildConfigまたは暗号化されたlocal.propertiesを使用する

### 3. 本番環境用設定のコミット

- 本番APIエンドポイントやキーをバージョン管理に含めない

### 4. SDK初期化のスキップ

- 必須SDKの初期化を省略してはならない

### 5. 初期化順序の変更

- 依存関係に基づく初期化順序を勝手に変更しない

---

## 許可条件

### 1. デバッグビルドでのモック使用

- `BuildConfig.DEBUG` 条件下でのみモックSDKの利用を許可

### 2. SDK機能の部分的無効化

- リリース設定で明示的に許可された機能のみ無効化可能

### 3. Framework API 直接使用の例外

以下の場合のみ、セキュリティレビュー承認後に直接API使用を許可：
- [ ] SDKが対応していない機能
- [ ] SDKにバグがあり回避が必要（Issue番号を記載）
- [ ] パフォーマンス要件を満たせない（計測データを添付）

> TODO: 例外承認フローのリンクを記載

---

## レビュー観点

### 初期化
- [ ] SDKの初期化順序が正しいか
- [ ] 必須SDKがすべて初期化されているか
- [ ] スレッド制約を守っているか
- [ ] ライフサイクル連携が適切か

### SDK使用の強制
- [ ] **Android Framework APIを直接叩かず、SDKを使用しているか**
- [ ] 独自のOkHttpClient/Retrofitインスタンスを作成していないか
- [ ] Firebase/サードパーティSDKを直接使用していないか
- [ ] 認証ヘッダーを手動で付与していないか

### 認証情報
- [ ] 認証情報がハードコードされていないか
- [ ] BuildConfig経由でキーを注入しているか

### エラーハンドリング
- [ ] SDKの戻り値/例外を適切にハンドリングしているか
- [ ] リトライ戦略が適切か
- [ ] フォールバック時にSDKをバイパスしていないか

### 互換性
- [ ] SDKバージョンが推奨バージョン以上か
- [ ] 非推奨APIを使用していないか
- [ ] ProGuard/R8ルールが適切に設定されているか

---

## 依存関係の追加

### build.gradle.kts への追加

```kotlin
dependencies {
    // TODO: 社内Mavenリポジトリの設定とSDK座標を記載
    // implementation("com.example.company:auth-sdk:x.y.z")
    // implementation("com.example.company:analytics-sdk:x.y.z")
    // implementation("com.example.company:network-sdk:x.y.z")
}
```

### settings.gradle.kts でのリポジトリ設定

```kotlin
dependencyResolutionManagement {
    repositories {
        // TODO: 社内Mavenリポジトリの設定
        // maven {
        //     url = uri("https://maven.internal.example.com/releases")
        //     credentials { ... }
        // }
    }
}
```

---

## トラブルシューティング

### よくあるエラー

| エラー | 原因 | 解決方法 |
|--------|------|----------|
| `SdkNotInitializedException` | 初期化前にSDKを使用 | Application.onCreate()で初期化 |
| `IllegalStateException: Must be called on main thread` | スレッド制約違反 | Main Threadで呼び出す |
| `TokenExpiredException` | トークン有効期限切れ | Auth SDK のリフレッシュ処理確認 |
| TODO: その他エラー | TODO: 原因 | TODO: 解決方法 |

---

## 参考リンク

> TODO: 社内ドキュメントへのリンク（社外秘情報は記載しない）

- TODO: 社内SDK公式ドキュメント
- TODO: 社内Confluenceページ
- TODO: SDK変更履歴・リリースノート
- TODO: 例外承認申請フロー
