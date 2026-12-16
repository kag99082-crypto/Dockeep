package com.app.dockeep.data.repository

import com.app.dockeep.data.db.AppDatabase
import com.app.dockeep.data.db.PasswordEntryEntity
import com.app.dockeep.utils.CryptoManager
import com.app.dockeep.utils.SessionManager
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: SessionManager,
) {
    data class PasswordData(
        val siteName: String = "",
        val username: String = "",
        val password: String = "",
        val url: String = "",
        val notes: String = "",
    )

    data class PasswordItem(
        val id: Long,
        val data: PasswordData,
    )

    suspend fun getAll(): List<PasswordItem> {
        val key = session.getKey() ?: return emptyList()
        return db.passwordEntryDao().getAll().mapNotNull { entity ->
            try {
                val json = CryptoManager.decrypt(entity.encryptedData, key)
                entity.id to parseJson(json)
            } catch (_: Exception) { null }
        }.map { PasswordItem(it.first, it.second) }
    }

    suspend fun save(id: Long?, data: PasswordData): Long {
        val key = session.getKey() ?: return 0
        val json = toJson(data)
        val encrypted = CryptoManager.encrypt(json, key)
        val now = System.currentTimeMillis()
        return db.passwordEntryDao().upsert(
            PasswordEntryEntity(
                id = id ?: 0,
                encryptedData = encrypted,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    suspend fun delete(id: Long) = db.passwordEntryDao().delete(id)

    private fun toJson(d: PasswordData): String =
        JSONObject().apply {
            put("siteName", d.siteName)
            put("username", d.username)
            put("password", d.password)
            put("url", d.url)
            put("notes", d.notes)
        }.toString()

    private fun parseJson(s: String): PasswordData {
        val o = JSONObject(s)
        return PasswordData(
            siteName = o.optString("siteName"),
            username = o.optString("username"),
            password = o.optString("password"),
            url = o.optString("url"),
            notes = o.optString("notes"),
        )
    }
}
