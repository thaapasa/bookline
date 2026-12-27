package fi.pomeranssi.bookline.data.repository

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the Hardcover token in SharedPreferences, encrypted with an AES-256-GCM key in the Android
 * Keystore. The key never leaves the Keystore.
 */
class SettingsRepository(
    private val context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    /** Only for requests to Hardcover. The UI uses [isConnected]. */
    @Volatile
    var token: String? = getDecrypted(KEY_TOKEN).ifEmpty { null }
        private set

    private val _isConnected = MutableStateFlow(token != null)

    /** Tells whether the user has set a token. */
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    fun saveToken(newToken: String) {
        putEncrypted(KEY_TOKEN, newToken)
        token = newToken
        _isConnected.value = true
    }

    fun removeToken() {
        prefs.edit { remove(KEY_TOKEN) }
        token = null
        _isConnected.value = false
    }

    /**
     * Deletes what the versions that used Goodreads left in the preferences, and the cookies of their
     * browser, which have the user's Goodreads login.
     */
    fun deleteGoodreadsData() {
        prefs.edit {
            remove("goodreads_feed_url")
            remove("last_sync_epoch_ms")
        }
        File(context.dataDir, "app_webview").deleteRecursively()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.getEntry(KEYSTORE_ALIAS, null)?.let { entry ->
            return (entry as KeyStore.SecretKeyEntry).secretKey
        }
        val keyGen =
            KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE,
            )
        keyGen.init(
            KeyGenParameterSpec
                .Builder(
                    KEYSTORE_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(AES_KEY_SIZE)
                .build(),
        )
        return keyGen.generateKey()
    }

    private fun putEncrypted(
        key: String,
        plaintext: String,
    ) {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        // Store as "base64(iv):base64(ciphertext)"
        val encoded =
            Base64.encodeToString(iv, Base64.NO_WRAP) +
                ":" +
                Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        prefs.edit { putString(key, encoded) }
    }

    private fun getDecrypted(key: String): String {
        val encoded = prefs.getString(key, null) ?: return ""
        return try {
            val parts = encoded.split(":")
            if (parts.size != 2) return ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            // If decryption fails (e.g. key was wiped), treat as empty.
            ""
        }
    }

    companion object {
        private const val PREFS_FILE = "bookline_settings"
        private const val KEY_TOKEN = "hardcover_token"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "bookline_settings_key"
        private const val AES_KEY_SIZE = 256
        private const val GCM_TAG_LENGTH = 128
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
