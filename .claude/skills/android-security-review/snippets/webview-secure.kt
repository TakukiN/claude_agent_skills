/**
 * WebView セキュアな実装パターン
 */

import android.annotation.SuppressLint
import android.webkit.*
import android.net.Uri

// =====================================
// ✅ 安全な WebView 設定
// =====================================

class SecureWebViewActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        configureSecureWebView(webView)
    }

    private fun configureSecureWebView(webView: WebView) {
        webView.settings.apply {
            // ✅ JavaScript は必要な場合のみ有効化
            javaScriptEnabled = false  // デフォルトで無効

            // ✅ ファイルアクセスを無効化
            allowFileAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            allowContentAccess = false

            // ✅ キャッシュ設定
            cacheMode = WebSettings.LOAD_NO_CACHE

            // ✅ その他のセキュリティ設定
            domStorageEnabled = false
            databaseEnabled = false
            setGeolocationEnabled(false)

            // ✅ 混合コンテンツをブロック
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }

        // ✅ WebViewClient でURL検証
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url ?: return true

                // 許可されたドメインのみロード
                if (isAllowedDomain(url)) {
                    return false // WebViewでロード
                }

                // 外部ブラウザで開くか、ブロック
                return true
            }

            @SuppressLint("WebViewClientOnReceivedSslError")
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                // ✅ SSL エラーは必ずキャンセル（本番では絶対に proceed しない）
                handler?.cancel()

                // ユーザーに通知
                showSslErrorDialog()
            }
        }
    }

    private fun isAllowedDomain(uri: Uri): Boolean {
        val allowedDomains = listOf(
            "example.com",
            "api.example.com"
        )
        val host = uri.host ?: return false
        return allowedDomains.any { host == it || host.endsWith(".$it") }
    }

    private fun showSslErrorDialog() {
        // SSL エラーをユーザーに通知
    }

    // ✅ 安全なURL読み込み
    fun loadUrlSecurely(url: String) {
        val uri = Uri.parse(url)

        // HTTPS のみ許可
        if (uri.scheme != "https") {
            throw SecurityException("Only HTTPS URLs are allowed")
        }

        // ドメイン検証
        if (!isAllowedDomain(uri)) {
            throw SecurityException("Domain not allowed: ${uri.host}")
        }

        webView.loadUrl(url)
    }
}


// =====================================
// ✅ JavaScript Interface を使う場合の安全な実装
// =====================================

class SecureJsInterface(private val context: Context) {

    // ✅ @JavascriptInterface アノテーションが必要
    // ✅ 公開するメソッドは最小限に
    @JavascriptInterface
    fun showToast(message: String) {
        // ✅ 入力値の検証
        val sanitized = message.take(100)  // 長さ制限
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        Toast.makeText(context, sanitized, Toast.LENGTH_SHORT).show()
    }

    // ❌ やってはいけない例（コメントアウト）
    /*
    @JavascriptInterface
    fun executeCommand(cmd: String) {
        // ❌ コマンド実行は絶対に公開してはいけない
        Runtime.getRuntime().exec(cmd)
    }

    @JavascriptInterface
    fun readFile(path: String): String {
        // ❌ ファイル読み取りは危険
        return File(path).readText()
    }
    */
}

// JavaScript Interface の設定
fun setupJsInterface(webView: WebView, context: Context) {
    // ✅ API 17+ でのみ使用（それ以前はリフレクション攻撃に脆弱）
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
        webView.settings.javaScriptEnabled = true
        webView.addJavascriptInterface(SecureJsInterface(context), "Android")
    }
}


// =====================================
// ❌ NG例：やってはいけないパターン
// =====================================

/*
class InsecureWebViewActivity : AppCompatActivity() {

    private fun configureInsecureWebView(webView: WebView) {
        webView.settings.apply {
            // ❌ 無条件で JavaScript 有効化
            javaScriptEnabled = true

            // ❌ ファイルアクセス有効化
            allowFileAccess = true
            allowFileAccessFromFileURLs = true  // ❌ 特に危険
            allowUniversalAccessFromFileURLs = true  // ❌ 特に危険
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                // ❌ SSL エラーを無視（絶対にやってはいけない）
                handler?.proceed()
            }
        }
    }

    // ❌ 外部からのURLを検証なしで読み込み
    fun loadUrlFromIntent() {
        val url = intent.getStringExtra("url")
        webView.loadUrl(url)  // ❌ 検証なし
    }
}
*/
