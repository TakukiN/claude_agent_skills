/**
 * Auth SDK 正しい最小実装
 *
 * このスニペットは認証SDKの推奨される最小実装パターンを示します。
 */

package com.example.app.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ============================================
// ✅ 最小実装例1: ViewModel での認証処理
// ============================================

/**
 * 認証状態を表すsealed class
 */
sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val userId: String) : AuthState()
    data class Error(val message: String, val isRetryable: Boolean) : AuthState()
}

/**
 * 認証ViewModel - Auth SDK を正しく使用する最小実装
 *
 * @param authSdk DI経由で注入されるAuth SDK インスタンス
 */
class AuthViewModel(
    private val authSdk: AuthSdk  // ✅ DIで注入
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    /**
     * ログイン処理
     */
    fun login(email: String, password: String) {
        // 入力検証
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("入力が不正です", isRetryable = false)
            return
        }

        _authState.value = AuthState.Loading

        viewModelScope.launch {
            // ✅ SDK経由で認証（直接HTTPを叩かない）
            authSdk.login(email, password)
                .onSuccess { result ->
                    _authState.value = AuthState.Success(result.userId)
                }
                .onFailure { error ->
                    _authState.value = AuthState.Error(
                        message = mapErrorMessage(error),
                        isRetryable = isRetryableError(error)
                    )
                }
        }
    }

    /**
     * ログアウト処理
     */
    fun logout() {
        viewModelScope.launch {
            authSdk.logout()
            _authState.value = AuthState.Idle
        }
    }

    /**
     * トークンリフレッシュ（自動で呼ばれることが多いが、手動も可能）
     */
    suspend fun refreshTokenIfNeeded(): Boolean {
        return authSdk.refreshTokenIfNeeded().isSuccess
    }

    private fun mapErrorMessage(error: Throwable): String {
        return when (error) {
            is AuthSdk.InvalidCredentialsException -> "メールアドレスまたはパスワードが正しくありません"
            is AuthSdk.NetworkException -> "ネットワークエラーが発生しました"
            is AuthSdk.RateLimitException -> "しばらく待ってから再試行してください"
            is AuthSdk.AccountLockedException -> "アカウントがロックされています"
            else -> "エラーが発生しました"
        }
    }

    private fun isRetryableError(error: Throwable): Boolean {
        return when (error) {
            is AuthSdk.NetworkException -> true
            is AuthSdk.RateLimitException -> true
            else -> false
        }
    }
}


// ============================================
// ✅ 最小実装例2: 認証状態の監視
// ============================================

/**
 * 認証状態を監視するユースケース
 */
class ObserveAuthStateUseCase(
    private val authSdk: AuthSdk
) {
    /**
     * 認証状態のFlowを取得
     */
    operator fun invoke() = authSdk.observeAuthState()
}


// ============================================
// ✅ 最小実装例3: DI設定（Hilt例）
// ============================================

/*
@Module
@InstallIn(SingletonComponent::class)
object AuthModule {

    @Provides
    @Singleton
    fun provideAuthSdk(
        @ApplicationContext context: Context
    ): AuthSdk {
        // ✅ SDKインスタンスはDIコンテナで管理
        return AuthSdk.getInstance(context)
    }

    @Provides
    fun provideAuthViewModel(authSdk: AuthSdk): AuthViewModel {
        return AuthViewModel(authSdk)
    }
}
*/


// ============================================
// SDK インターフェース（実際の型はSDKが提供）
// ============================================

// TODO: 実際の社内Auth SDKに置き換え
interface AuthSdk {
    suspend fun login(email: String, password: String): Result<LoginResult>
    suspend fun logout()
    suspend fun refreshTokenIfNeeded(): Result<Unit>
    fun observeAuthState(): kotlinx.coroutines.flow.Flow<Boolean>

    class InvalidCredentialsException : Exception()
    class NetworkException : Exception()
    class RateLimitException : Exception()
    class AccountLockedException : Exception()
}

data class LoginResult(val userId: String, val token: String)
