package com.app.dockeep.utils

import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * کلید مشتق‌شده از Master Password فقط تا وقتی برنامه باز و آنلاک است در حافظه نگه داشته می‌شود.
 * با بستن کامل اپ (یا فراخوانی lock)، کلید پاک می‌شود و باید مجدداً آنلاک شود.
 */
@Singleton
class SessionManager @Inject constructor() {

    @Volatile
    private var key: SecretKey? = null

    fun setKey(newKey: SecretKey) {
        key = newKey
    }

    fun getKey(): SecretKey? = key

    fun isUnlocked(): Boolean = key != null

    fun lock() {
        key = null
    }
}
