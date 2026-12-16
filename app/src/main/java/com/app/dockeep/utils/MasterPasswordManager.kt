package com.app.dockeep.utils

import android.util.Base64
import com.app.dockeep.data.preferences.DataStoreRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * مدیریت Master Password:
 * - بار اول: پسورد جدید ست می‌شود، salt تولید و verifier رمزنگاری‌شده ذخیره می‌شود.
 * - بارهای بعد: کاربر پسورد را وارد می‌کند، verifier decrypt می‌شود و مقایسه می‌شود.
 *   در صورت صحت، کلید در SessionManager قرار می‌گیرد تا بقیه اپ بتوانند decrypt کنند.
 */
@Singleton
class MasterPasswordManager @Inject constructor(
    private val prefs: DataStoreRepository,
    private val session: SessionManager,
) {

    companion object {
        private const val KEY_SALT = "MP_SALT"
        private const val KEY_VERIFIER = "MP_VERIFIER"
        private const val KEY_SET = "MP_SET"
        private const val VERIFIER_TEXT = "DOCKEEP::MASTER::VERIFIER::V1"
    }

    suspend fun isMasterPasswordSet(): Boolean =
        prefs.getBool(KEY_SET) ?: false

    suspend fun setupMasterPassword(password: String) {
        val salt = CryptoManager.generateSalt()
        val key = CryptoManager.deriveKey(password, salt)
        val verifier = CryptoManager.encrypt(VERIFIER_TEXT, key)

        prefs.putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
        prefs.putString(KEY_VERIFIER, verifier)
        prefs.putBool(KEY_SET, true)
        session.setKey(key)
    }

    suspend fun verifyPassword(password: String): Boolean {
        val saltB64 = prefs.getString(KEY_SALT) ?: return false
        val verifier = prefs.getString(KEY_VERIFIER) ?: return false
        val salt = try {
            Base64.decode(saltB64, Base64.NO_WRAP)
        } catch (_: Exception) {
            return false
        }

        val key = CryptoManager.deriveKey(password, salt)
        return try {
            val decrypted = CryptoManager.decrypt(verifier, key)
            if (decrypted == VERIFIER_TEXT) {
                session.setKey(key)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun lock() = session.lock()

    fun isUnlocked(): Boolean = session.isUnlocked()

    fun getKey() = session.getKey()
}
