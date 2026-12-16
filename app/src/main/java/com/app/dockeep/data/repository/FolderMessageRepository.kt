package com.app.dockeep.data.repository

import com.app.dockeep.data.db.AppDatabase
import com.app.dockeep.data.db.FieldType
import com.app.dockeep.data.db.FolderMessageEntity
import com.app.dockeep.data.db.FolderMessageFieldEntity
import com.app.dockeep.utils.CryptoManager
import com.app.dockeep.utils.SessionManager
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FolderMessageRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: SessionManager,
) {
    data class AttachedFile(
        val uri: String,
        val name: String,
        val mimeType: String,
        val size: Long? = null,
    )

    data class MessageWithAttachments(
        val message: FolderMessageEntity,
        val attachments: List<AttachedFile>,
        val fields: List<FolderMessageFieldEntity>,
    )

    suspend fun getForFolder(folderUri: String): List<MessageWithAttachments> {
        val messages = db.folderMessageDao().getForFolder(folderUri)
        return messages.map { m ->
            val attachments = parseAttachments(m.attachedFilesJson)
            val fields = getFieldsDecrypted(m.id)
            MessageWithAttachments(m, attachments, fields)
        }
    }

    private suspend fun getFieldsDecrypted(messageId: Long): List<FolderMessageFieldEntity> {
        val key = session.getKey()
        return db.folderMessageFieldDao().getForMessage(messageId).map { f ->
            if (f.type == FieldType.PASSWORD && key != null && f.value.isNotBlank()) {
                try { f.copy(value = CryptoManager.decrypt(f.value, key)) }
                catch (_: Exception) { f.copy(value = "") }
            } else f
        }
    }

    suspend fun save(
        id: Long?,
        folderUri: String,
        content: String,
        attachments: List<AttachedFile>,
        fields: List<FolderMessageFieldEntity> = emptyList(),
    ): Long {
        val now = System.currentTimeMillis()
        val existing = if (id != null && id > 0) db.folderMessageDao().get(id) else null
        val entity = FolderMessageEntity(
            id = id ?: 0,
            folderUri = folderUri,
            content = content,
            attachedFilesJson = serializeAttachments(attachments),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val msgId = db.folderMessageDao().upsert(entity)

        if (fields.isNotEmpty()) {
            val key = session.getKey()
            db.folderMessageFieldDao().deleteForMessage(msgId)
            fields.forEachIndexed { i, f ->
                val value = if (f.type == FieldType.PASSWORD && key != null && f.value.isNotBlank()) {
                    CryptoManager.encrypt(f.value, key)
                } else f.value
                db.folderMessageFieldDao().insert(
                    f.copy(messageId = msgId, order = i, value = value)
                )
            }
        }
        return msgId
    }

    suspend fun delete(id: Long) {
        db.folderMessageFieldDao().deleteForMessage(id)
        db.folderMessageDao().delete(id)
    }

    private fun serializeAttachments(list: List<AttachedFile>): String {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(JSONObject().apply {
                put("uri", f.uri)
                put("name", f.name)
                put("mimeType", f.mimeType)
                if (f.size != null) put("size", f.size) else put("size", JSONObject.NULL)
            })
        }
        return arr.toString()
    }

    private fun parseAttachments(json: String): List<AttachedFile> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AttachedFile(
                    uri = o.getString("uri"),
                    name = o.getString("name"),
                    mimeType = o.getString("mimeType"),
                    size = if (o.isNull("size")) null else o.getLong("size"),
                )
            }
        } catch (_: Exception) { emptyList() }
    }
}
