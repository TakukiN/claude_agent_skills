/**
 * Network SDK 正しい最小実装
 *
 * このスニペットはネットワーク通信SDKの推奨される最小実装パターンを示します。
 */

package com.example.app.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

// ============================================
// ✅ 最小実装例1: Repository パターン
// ============================================

/**
 * データ取得のRepository
 * Network SDK を正しく使用する最小実装
 *
 * @param networkSdk DI経由で注入されるNetwork SDK
 */
class UserRepository(
    private val networkSdk: NetworkSdk  // ✅ DIで注入
) {
    /**
     * ユーザー情報を取得
     * SDK経由でリクエスト（認証ヘッダーは自動付与）
     */
    suspend fun getUser(userId: String): Result<User> {
        return networkSdk.get(
            path = "/api/users/$userId",
            responseType = User::class.java
        )
    }

    /**
     * ユーザー情報を更新
     */
    suspend fun updateUser(userId: String, request: UpdateUserRequest): Result<User> {
        return networkSdk.put(
            path = "/api/users/$userId",
            body = request,
            responseType = User::class.java
        )
    }

    /**
     * ユーザー一覧を取得（ページネーション）
     */
    suspend fun getUsers(page: Int, pageSize: Int): Result<PaginatedResponse<User>> {
        return networkSdk.get(
            path = "/api/users",
            queryParams = mapOf(
                "page" to page.toString(),
                "size" to pageSize.toString()
            ),
            responseType = PaginatedResponse::class.java
        )
    }
}


// ============================================
// ✅ 最小実装例2: エラーハンドリング付きUseCase
// ============================================

/**
 * ユーザー取得ユースケース
 * エラーハンドリングとリトライロジックを含む
 */
class GetUserUseCase(
    private val repository: UserRepository
) {
    /**
     * ユーザーを取得（リトライ付き）
     */
    suspend operator fun invoke(userId: String): Result<User> {
        return retryOnNetworkError(maxRetries = 3) {
            repository.getUser(userId)
        }
    }

    /**
     * ネットワークエラー時のリトライ
     */
    private suspend fun <T> retryOnNetworkError(
        maxRetries: Int,
        block: suspend () -> Result<T>
    ): Result<T> {
        var lastError: Throwable? = null

        repeat(maxRetries) { attempt ->
            val result = block()

            if (result.isSuccess) {
                return result
            }

            val error = result.exceptionOrNull()
            lastError = error

            // リトライ可能なエラーか判定
            if (error !is NetworkSdk.NetworkException &&
                error !is NetworkSdk.TimeoutException) {
                return result  // リトライ不可
            }

            // Exponential backoff
            kotlinx.coroutines.delay(1000L * (1 shl attempt))
        }

        return Result.failure(lastError ?: Exception("Unknown error"))
    }
}


// ============================================
// ✅ 最小実装例3: Flow でのデータ取得
// ============================================

/**
 * リアルタイムデータ取得ユースケース
 */
class ObserveDataUseCase(
    private val networkSdk: NetworkSdk
) {
    /**
     * データをFlowとして取得（ポーリング）
     */
    operator fun invoke(interval: Long = 30_000L): Flow<Result<Data>> = flow {
        while (true) {
            val result = networkSdk.get(
                path = "/api/data",
                responseType = Data::class.java
            )
            emit(result)
            kotlinx.coroutines.delay(interval)
        }
    }
}


// ============================================
// ✅ 最小実装例4: キャッシュ付きRepository
// ============================================

/**
 * キャッシュ戦略を含むRepository
 */
class CachedUserRepository(
    private val networkSdk: NetworkSdk,
    private val cache: Cache<String, User>  // メモリキャッシュ
) {
    /**
     * キャッシュ優先でユーザーを取得
     */
    suspend fun getUser(userId: String, forceRefresh: Boolean = false): Result<User> {
        // キャッシュチェック
        if (!forceRefresh) {
            cache.get(userId)?.let { return Result.success(it) }
        }

        // ネットワークから取得
        return networkSdk.get<User>("/api/users/$userId")
            .onSuccess { user ->
                cache.put(userId, user)
            }
    }

    /**
     * キャッシュをクリア
     */
    fun clearCache() {
        cache.clear()
    }
}


// ============================================
// データクラス
// ============================================

data class User(
    val id: String,
    val name: String,
    val email: String
)

data class UpdateUserRequest(
    val name: String?,
    val email: String?
)

data class PaginatedResponse<T>(
    val items: List<T>,
    val totalCount: Int,
    val page: Int,
    val pageSize: Int
)

data class Data(val value: String)


// ============================================
// SDK インターフェース（実際の型はSDKが提供）
// ============================================

// TODO: 実際の社内Network SDKに置き換え
interface NetworkSdk {
    suspend fun <T> get(
        path: String,
        queryParams: Map<String, String> = emptyMap(),
        responseType: Class<T>? = null
    ): Result<T>

    suspend fun <T, R> post(
        path: String,
        body: T,
        responseType: Class<R>? = null
    ): Result<R>

    suspend fun <T, R> put(
        path: String,
        body: T,
        responseType: Class<R>? = null
    ): Result<R>

    suspend fun delete(path: String): Result<Unit>

    class NetworkException : Exception()
    class TimeoutException : Exception()
    class ServerException(val code: Int, message: String) : Exception(message)
}

interface Cache<K, V> {
    fun get(key: K): V?
    fun put(key: K, value: V)
    fun clear()
}
