/**
 * Analytics SDK 正しい最小実装
 *
 * このスニペットはイベント追跡SDKの推奨される最小実装パターンを示します。
 */

package com.example.app.analytics

import android.app.Activity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

// ============================================
// ✅ 最小実装例1: イベント定義（型安全）
// ============================================

/**
 * アプリ内で送信するすべてのイベントを型安全に定義
 * 新しいイベントはここに追加する
 */
sealed class AppEvent {
    // 画面表示
    data class ScreenView(val screenName: String) : AppEvent()

    // ユーザーアクション
    data class ButtonClick(val buttonId: String, val screenName: String) : AppEvent()
    data class SearchPerformed(val query: String, val resultCount: Int) : AppEvent()

    // ビジネスイベント
    data class ItemViewed(val itemId: String, val category: String) : AppEvent()
    data class AddToCart(val itemId: String, val quantity: Int) : AppEvent()
    data class Purchase(val orderId: String, val amount: Long, val currency: String) : AppEvent()

    // エラー
    data class ErrorOccurred(val errorCode: String, val message: String) : AppEvent()
}


// ============================================
// ✅ 最小実装例2: Analytics Tracker（SDK Wrapper）
// ============================================

/**
 * Analytics SDK のラッパー
 * すべてのイベント送信はこのクラスを経由する
 *
 * @param analyticsSdk DI経由で注入されるAnalytics SDK
 */
class AnalyticsTracker(
    private val analyticsSdk: AnalyticsSdk  // ✅ DIで注入
) {
    /**
     * イベントを送信
     * 型安全なAppEventを受け取り、SDKのフォーマットに変換して送信
     */
    fun track(event: AppEvent) {
        when (event) {
            is AppEvent.ScreenView -> {
                analyticsSdk.trackScreenView(event.screenName)
            }

            is AppEvent.ButtonClick -> {
                analyticsSdk.trackEvent(
                    name = "button_click",
                    params = mapOf(
                        "button_id" to event.buttonId,
                        "screen_name" to event.screenName
                    )
                )
            }

            is AppEvent.SearchPerformed -> {
                analyticsSdk.trackEvent(
                    name = "search",
                    params = mapOf(
                        "query" to event.query,
                        "result_count" to event.resultCount.toString()
                    )
                )
            }

            is AppEvent.ItemViewed -> {
                analyticsSdk.trackEvent(
                    name = "item_view",
                    params = mapOf(
                        "item_id" to event.itemId,
                        "category" to event.category
                    )
                )
            }

            is AppEvent.AddToCart -> {
                analyticsSdk.trackEvent(
                    name = "add_to_cart",
                    params = mapOf(
                        "item_id" to event.itemId,
                        "quantity" to event.quantity.toString()
                    )
                )
            }

            is AppEvent.Purchase -> {
                analyticsSdk.trackPurchase(
                    orderId = event.orderId,
                    amount = event.amount,
                    currency = event.currency
                )
            }

            is AppEvent.ErrorOccurred -> {
                analyticsSdk.trackEvent(
                    name = "error",
                    params = mapOf(
                        "error_code" to event.errorCode,
                        "message" to event.message
                    )
                )
            }
        }
    }

    /**
     * ユーザープロパティを設定
     */
    fun setUserProperty(key: String, value: String) {
        analyticsSdk.setUserProperty(key, value)
    }

    /**
     * ユーザーIDを設定（ログイン後に呼ぶ）
     */
    fun setUserId(userId: String?) {
        analyticsSdk.setUserId(userId)
    }
}


// ============================================
// ✅ 最小実装例3: 画面トラッキングの自動化
// ============================================

/**
 * Activity/Fragment のライフサイクルに連動して自動で画面表示イベントを送信
 */
class ScreenTrackingObserver(
    private val tracker: AnalyticsTracker,
    private val screenName: String
) : DefaultLifecycleObserver {

    override fun onResume(owner: LifecycleOwner) {
        tracker.track(AppEvent.ScreenView(screenName))
    }
}

// 使用例（Activity/Fragment）:
// lifecycle.addObserver(ScreenTrackingObserver(tracker, "HomeScreen"))


// ============================================
// ✅ 最小実装例4: 拡張関数での簡潔な利用
// ============================================

/**
 * Activity用の拡張関数
 */
fun Activity.trackScreenView(tracker: AnalyticsTracker) {
    val screenName = this::class.java.simpleName
    tracker.track(AppEvent.ScreenView(screenName))
}


// ============================================
// SDK インターフェース（実際の型はSDKが提供）
// ============================================

// TODO: 実際の社内Analytics SDKに置き換え
interface AnalyticsSdk {
    fun trackScreenView(screenName: String)
    fun trackEvent(name: String, params: Map<String, String>)
    fun trackPurchase(orderId: String, amount: Long, currency: String)
    fun setUserProperty(key: String, value: String)
    fun setUserId(userId: String?)
    fun flush()  // バッファをすぐに送信
}
