/**
 * Binder IPC セキュアな実装パターン
 */

import android.os.Binder
import android.os.Process
import android.content.Context
import android.content.pm.PackageManager

// ✅ 正しい例：呼び出し元の検証を行うBinderサービス
class SecureBinderService : IMyService.Stub() {

    companion object {
        private const val REQUIRED_PERMISSION = "com.example.permission.MY_PERMISSION"
        // TODO: 許可されたUID/パッケージ名を定義
        private val ALLOWED_UIDS = setOf(Process.SYSTEM_UID)
    }

    private val context: Context
        get() = TODO("コンテキストの取得方法を実装")

    override fun sensitiveOperation(param: String): String {
        // 1. 呼び出し元のUIDを取得
        val callingUid = Binder.getCallingUid()
        val callingPid = Binder.getCallingPid()

        // 2. UID/PIDベースの検証
        if (!isAllowedCaller(callingUid)) {
            throw SecurityException(
                "Caller UID $callingUid is not authorized to call sensitiveOperation"
            )
        }

        // 3. 権限ベースの検証
        if (!hasRequiredPermission(callingUid)) {
            throw SecurityException(
                "Caller does not have required permission: $REQUIRED_PERMISSION"
            )
        }

        // 4. 入力値の検証
        require(param.isNotBlank()) { "Parameter must not be blank" }
        require(param.length <= 1000) { "Parameter too long" }

        // 5. 呼び出し元のIDをクリアして自身の権限で実行
        val token = Binder.clearCallingIdentity()
        try {
            return performSensitiveOperation(param)
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    private fun isAllowedCaller(uid: Int): Boolean {
        // システムUIDは常に許可
        if (uid == Process.SYSTEM_UID) return true

        // 明示的に許可されたUIDを確認
        return uid in ALLOWED_UIDS
    }

    private fun hasRequiredPermission(uid: Int): Boolean {
        return context.checkPermission(
            REQUIRED_PERMISSION,
            Binder.getCallingPid(),
            uid
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun performSensitiveOperation(param: String): String {
        // 実際の処理
        return "Result for: $param"
    }
}

// ✅ 正しい例：DeathRecipient の実装
class ServiceConnectionManager(
    private val binder: IBinder,
    private val onDisconnected: () -> Unit
) : IBinder.DeathRecipient {

    init {
        try {
            binder.linkToDeath(this, 0)
        } catch (e: RemoteException) {
            onDisconnected()
        }
    }

    override fun binderDied() {
        // サービスが死んだ時の処理
        onDisconnected()
    }

    fun release() {
        binder.unlinkToDeath(this, 0)
    }
}

// ❌ NG例：検証なしのBinderサービス
/*
class InsecureBinderService : IMyService.Stub() {
    override fun sensitiveOperation(param: String): String {
        // ❌ 呼び出し元の検証なし
        // ❌ 入力値の検証なし
        return performDangerousOperation(param)
    }
}
*/

// ❌ NG例：DeathRecipient なしの接続
/*
class BadServiceConnection {
    private var service: IMyService? = null

    fun connect(binder: IBinder) {
        // ❌ サービス死亡時の対応なし
        service = IMyService.Stub.asInterface(binder)
    }
}
*/
