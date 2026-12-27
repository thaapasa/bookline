package fi.pomeranssi.bookline.data.repository

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import fi.pomeranssi.bookline.data.network.PendingSignIn
import fi.pomeranssi.bookline.data.network.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the Hardcover session in SharedPreferences, encrypted with an AES-256-GCM key in the Android
 * Keystore. The key never leaves the Keystore.
 */
class SettingsRepository(
    private val context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)

    /** Only for requests to Hardcover. The UI uses [isConnected]. */
    @Volatile
    var session: Session? = getDecrypted<Session>(KEY_SESSION)
        private set

    private val _isConnected = MutableStateFlow(session != null)

    /** Tells whether the user has signed in. */
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    /** The sign-in that the user is doing in the browser. Saved, because Android can stop the app meanwhile. */
    var pendingSignIn: PendingSignIn?
        get() = getDecrypted<PendingSignIn>(KEY_PENDING_SIGN_IN)
        set(value) {
            if (value == null) prefs.edit { remove(KEY_PENDING_SIGN_IN) } else putEncrypted(KEY_PENDING_SIGN_IN, value)
        }

    fun saveSession(newSession: Session) {
        putEncrypted(KEY_SESSION, newSession)
        session = newSession
        _isConnected.value = true
    }

    fun removeSession() {
        prefs.edit(commit = true) { remove(KEY_SESSION) }
        session = null
        _isConnected.value = false
    }

    /**
     * Deletes what older versions left: the API token that the user pasted, the Goodreads preferences,
     * and the cookies of the Goodreads browser, which have the user's login.
     */
    fun deleteOldData() {
        prefs.edit {
            remove("hardcover_token")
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

    private inline fun <reified T> putEncrypted(
        key: String,
        value: T,
    ) {
        val plaintext = Json.encodeToString(value)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        // Store as "base64(iv):base64(ciphertext)"
        val encoded =
            Base64.encodeToString(iv, Base64.NO_WRAP) +
                ":" +
                Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        // Waits for the disk. A used refresh token is worthless, so losing the new one would sign the
        // user out.
        prefs.edit(commit = true) { putString(key, encoded) }
    }

    private inline fun <reified T> getDecrypted(key: String): T? {
        val encoded = prefs.getString(key, null) ?: return null
        return try {
            val parts = encoded.split(":")
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_LENGTH, iv))
            Json.decodeFromString<T>(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
        } catch (_: Exception) {
            // If decryption fails (e.g. key was wiped), treat as missing.
            null
        }
    }

    companion object {
        private const val PREFS_FILE = "bookline_settings"
        private const val KEY_SESSION = "hardcover_session"
        private const val KEY_PENDING_SIGN_IN = "hardcover_pending_sign_in"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "bookline_settings_key"
        private const val AES_KEY_SIZE = 256
        private const val GCM_TAG_LENGTH = 128
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
