/**
 * SDK初期化パターン - 安全なサンプルコード
 */

// ✅ 正しい例：BuildConfig経由でキーを注入
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        // 1. クラッシュレポートSDKを最初に初期化（他のSDKのクラッシュもキャプチャするため）
        // CrashSdk.initialize(this, BuildConfig.CRASH_SDK_KEY)

        // 2. 認証SDKを初期化
        // AuthSdk.initialize(
        //     context = this,
        //     config = AuthConfig.Builder()
        //         .setApiKey(BuildConfig.AUTH_API_KEY)
        //         .setEnvironment(if (BuildConfig.DEBUG) Environment.STAGING else Environment.PRODUCTION)
        //         .build()
        // )

        // 3. 分析SDKを初期化（認証後のユーザー情報が必要な場合は遅延初期化）
        // AnalyticsSdk.initialize(this)
    }
}

// ❌ NG例：ハードコードされた認証情報
/*
class BadApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        // 絶対にやってはいけない！
        AuthSdk.initialize(
            context = this,
            apiKey = "sk-1234567890abcdef"  // ❌ ハードコード禁止
        )
    }
}
*/

// ✅ 正しい例：遅延初期化パターン
object SdkInitializer {
    @Volatile
    private var isInitialized = false

    fun initializeIfNeeded(context: Context) {
        if (isInitialized) return

        synchronized(this) {
            if (isInitialized) return
            // SDK初期化処理
            isInitialized = true
        }
    }
}

// ✅ 正しい例：エラーハンドリング付き初期化
fun initializeSdkSafely(context: Context): Result<Unit> {
    return runCatching {
        // SDK初期化
        // SomeSdk.initialize(context)
    }.onFailure { error ->
        // エラーログ記録（本番では適切なログ基盤へ）
        Log.e("SdkInit", "SDK initialization failed", error)
    }
}
