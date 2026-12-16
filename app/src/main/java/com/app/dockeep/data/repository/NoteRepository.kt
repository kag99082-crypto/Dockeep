package com.app.dockeep.data.repository

import com.app.dockeep.data.db.AppDatabase
import com.app.dockeep.data.db.FieldType
import com.app.dockeep.data.db.NoteEntity
import com.app.dockeep.data.db.NoteFieldEntity
import com.app.dockeep.utils.CryptoManager
import com.app.dockeep.utils.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: SessionManager,
) {
    suspend fun getStandalone(): List<NoteEntity> = db.noteDao().getStandalone()
    suspend fun getForFile(uri: String): List<NoteEntity> = db.noteDao().getForFile(uri)
    suspend fun get(id: Long): NoteEntity? = db.noteDao().get(id)
    suspend fun save(note: NoteEntity): Long = db.noteDao().upsert(note)
    suspend fun getAll(): List<NoteEntity> = db.noteDao().getAll()

    suspend fun delete(id: Long) {
        db.noteFieldDao().deleteForNote(id)
        db.noteDao().delete(id)
    }

    /**
     * load fields با decrypt کردن مقادیر PASSWORD.
     * اگه session قفل باشه، مقادیر PASSWORD خالی برمی‌گردن.
     */
    suspend fun getFields(noteId: Long): List<NoteFieldEntity> {
        val key = session.getKey()
        return db.noteFieldDao().getForNote(noteId).map { f ->
            if (f.type == FieldType.PASSWORD && key != null && f.value.isNotBlank()) {
                try {
                    f.copy(value = CryptoManager.decrypt(f.value, key))
                } catch (_: Exception) {
                    f.copy(value = "")
                }
            } else f
        }
    }

    /**
     * save fields با encrypt کردن مقادیر PASSWORD.
     * کل فیلدهای قبلی این note حذف و فیلدهای جدید insert می‌شن.
     */
    suspend fun saveFields(noteId: Long, fields: List<NoteFieldEntity>) {
        val key = session.getKey()
        db.noteFieldDao().deleteForNote(noteId)
        fields.forEachIndexed { i, f ->
            val value = if (f.type == FieldType.PASSWORD && key != null && f.value.isNotBlank()) {
                CryptoManager.encrypt(f.value, key)
            } else f.value
            db.noteFieldDao().insert(f.copy(noteId = noteId, order = i, value = value))
        }
    }
}
