/**
 * 安全なデータ保存パターン
 */

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// =====================================
// ✅ EncryptedSharedPreferences の使用
// =====================================

/**
 * 安全な SharedPreferences の作成
 */
fun getEncryptedPrefs(context: Context): SharedPreferences {
    val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    return EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
}

// 使用例
fun saveSecureToken(context: Context, token: String) {
    getEncryptedPrefs(context).edit()
        .putString("auth_token", token)
        .apply()
}

fun getSecureToken(context: Context): String? {
    return getEncryptedPrefs(context).getString("auth_token", null)
}


// =====================================
// ✅ Android Keystore での暗号化
// =====================================

object KeystoreEncryption {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "MySecureKey"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    /**
     * Keystore内に鍵を生成（存在しない場合）
     */
    fun generateKeyIfNeeded() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

        if (!keyStore.containsAlias(KEY_ALIAS)) {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )

            val keyGenSpec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false) // 生体認証要求する場合はtrue
                .build()

            keyGenerator.init(keyGenSpec)
            keyGenerator.generateKey()
        }
    }

    /**
     * データを暗号化
     * @return IV + 暗号文 の結合バイト配列
     */
    fun encrypt(plaintext: ByteArray): ByteArray {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val secretKey = keyStore.getKey(KEY_ALIAS, null) as SecretKey

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)

        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)

        // IV + 暗号文を結合
        return iv + ciphertext
    }

    /**
     * データを復号
     * @param encrypted IV + 暗号文 の結合バイト配列
     */
    fun decrypt(encrypted: ByteArray): ByteArray {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val secretKey = keyStore.getKey(KEY_ALIAS, null) as SecretKey

        // IVを分離（GCMのIVは12バイト）
        val iv = encrypted.copyOfRange(0, 12)
        val ciphertext = encrypted.copyOfRange(12, encrypted.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

        return cipher.doFinal(ciphertext)
    }
}


// =====================================
// ❌ NG例：やってはいけないパターン
// =====================================

/*
// ❌ 平文でのパスワード保存
fun savePasswordInsecure(context: Context, password: String) {
    context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        .edit()
        .putString("password", password)  // ❌ 平文保存
        .apply()
}

// ❌ 外部ストレージへの機密データ保存
fun saveToExternalStorage(context: Context, sensitiveData: String) {
    val file = File(context.getExternalFilesDir(null), "secret.txt")
    file.writeText(sensitiveData)  // ❌ 外部ストレージ + 平文
}

// ❌ ハードコードされた暗号鍵
fun encryptWithHardcodedKey(data: ByteArray): ByteArray {
    val key = "1234567890abcdef".toByteArray()  // ❌ ハードコード禁止
    // ...暗号化処理
}

// ❌ 弱い暗号アルゴリズム
fun encryptWithDES(data: ByteArray): ByteArray {
    val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")  // ❌ DES + ECBモード
    // ...
}

// ❌ MODE_WORLD_READABLE の使用
fun saveWorldReadable(context: Context) {
    context.getSharedPreferences("prefs", Context.MODE_WORLD_READABLE)  // ❌ 非推奨・危険
}
*/
