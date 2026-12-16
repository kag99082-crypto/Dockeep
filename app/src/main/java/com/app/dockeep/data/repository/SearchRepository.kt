package com.app.dockeep.data.repository

import com.app.dockeep.data.db.AppDatabase
import com.app.dockeep.data.db.CustomFieldEntity
import com.app.dockeep.data.db.FileMetadataEntity
import com.app.dockeep.data.db.FolderMessageEntity
import com.app.dockeep.data.db.FolderMessageFieldEntity
import com.app.dockeep.data.db.NoteEntity
import com.app.dockeep.data.db.NoteFieldEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepository @Inject constructor(
    private val db: AppDatabase,
    private val passwordRepository: PasswordRepository,
) {
    data class Results(
        val metadata: List<FileMetadataEntity>,
        val fields: List<CustomFieldEntity>,
        val notes: List<NoteEntity>,
        val noteFields: List<NoteFieldEntity>,
        val folderMessages: List<FolderMessageEntity>,
        val folderMessageFields: List<FolderMessageFieldEntity>,
        val passwords: List<PasswordRepository.PasswordItem>,
    ) {
        val isEmpty: Boolean
            get() = metadata.isEmpty() && fields.isEmpty() &&
                    notes.isEmpty() && noteFields.isEmpty() &&
                    folderMessages.isEmpty() && folderMessageFields.isEmpty() &&
                    passwords.isEmpty()
    }

    suspend fun search(query: String): Results {
        val q = query.trim()
        if (q.isEmpty()) {
            return Results(emptyList(), emptyList(), emptyList(), emptyList(),
                emptyList(), emptyList(), emptyList())
        }
        val metadata = db.fileMetadataDao().search(q)
        val fields = db.customFieldDao().search(q)
        val notes = db.noteDao().search(q)
        val noteFields = db.noteFieldDao().search(q)
        val folderMessages = db.folderMessageDao().search(q)
        val folderMessageFields = db.folderMessageFieldDao().search(q)
        val passwords = passwordRepository.getAll().filter { item ->
            val d = item.data
            d.siteName.contains(q, true) ||
            d.username.contains(q, true) ||
            d.url.contains(q, true) ||
            d.notes.contains(q, true)
        }
        return Results(
            metadata, fields, notes, noteFields,
            folderMessages, folderMessageFields, passwords
        )
    }
}
