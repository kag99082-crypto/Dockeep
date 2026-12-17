package com.app.dockeep.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface FileMetadataDao {
    @Query("SELECT * FROM file_metadata WHERE fileUri = :uri")
    suspend fun get(uri: String): FileMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FileMetadataEntity)

    @Query("DELETE FROM file_metadata WHERE fileUri = :uri")
    suspend fun delete(uri: String)

    @Query("SELECT * FROM file_metadata")
    suspend fun getAll(): List<FileMetadataEntity>

    @Query("""
        SELECT * FROM file_metadata
        WHERE title LIKE '%' || :q || '%' OR description LIKE '%' || :q || '%'
    """)
    suspend fun search(q: String): List<FileMetadataEntity>
}

@Dao
interface CustomFieldDao {
    @Query("SELECT * FROM custom_fields WHERE fileUri = :uri ORDER BY `order` ASC")
    suspend fun getForFile(uri: String): List<CustomFieldEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomFieldEntity): Long

    @Update
    suspend fun update(entity: CustomFieldEntity)

    @Query("DELETE FROM custom_fields WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM custom_fields WHERE fileUri = :uri")
    suspend fun deleteForFile(uri: String)

    @Query("SELECT * FROM custom_fields")
    suspend fun getAll(): List<CustomFieldEntity>

    @Query("SELECT * FROM custom_fields WHERE label LIKE '%' || :q || '%'")
    suspend fun search(q: String): List<CustomFieldEntity>
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY name ASC")
    suspend fun getAll(): List<TemplateEntity>

    @Query("SELECT * FROM template_fields WHERE templateId = :templateId ORDER BY `order` ASC")
    suspend fun getFields(templateId: Long): List<TemplateFieldEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(entity: TemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertField(entity: TemplateFieldEntity): Long

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun deleteTemplate(id: Long)

    @Query("DELETE FROM template_fields WHERE templateId = :templateId")
    suspend fun deleteFieldsForTemplate(templateId: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE fileUri IS NULL ORDER BY updatedAt DESC")
    suspend fun getStandalone(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE fileUri = :uri ORDER BY updatedAt DESC")
    suspend fun getForFile(uri: String): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NoteEntity): Long

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM notes")
    suspend fun getAll(): List<NoteEntity>

    @Query("""
        SELECT * FROM notes
        WHERE title LIKE '%' || :q || '%' OR content LIKE '%' || :q || '%'
    """)
    suspend fun search(q: String): List<NoteEntity>
}

@Dao
interface NoteFieldDao {
    @Query("SELECT * FROM note_fields WHERE noteId = :noteId ORDER BY `order` ASC")
    suspend fun getForNote(noteId: Long): List<NoteFieldEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NoteFieldEntity): Long

    @Query("DELETE FROM note_fields WHERE noteId = :noteId")
    suspend fun deleteForNote(noteId: Long)

    @Query("SELECT * FROM note_fields")
    suspend fun getAll(): List<NoteFieldEntity>

    @Query("""
        SELECT * FROM note_fields
        WHERE label LIKE '%' || :q || '%' OR value LIKE '%' || :q || '%'
    """)
    suspend fun search(q: String): List<NoteFieldEntity>
}

@Dao
interface FolderMessageDao {
    // ASC: oldest first, newest last (newest at bottom)
    @Query("SELECT * FROM folder_messages WHERE folderUri = :folderUri ORDER BY createdAt ASC")
    suspend fun getForFolder(folderUri: String): List<FolderMessageEntity>

    @Query("SELECT * FROM folder_messages WHERE id = :id")
    suspend fun get(id: Long): FolderMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FolderMessageEntity): Long

    @Query("DELETE FROM folder_messages WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM folder_messages")
    suspend fun getAll(): List<FolderMessageEntity>

    @Query("SELECT * FROM folder_messages WHERE content LIKE '%' || :q || '%'")
    suspend fun search(q: String): List<FolderMessageEntity>
}

@Dao
interface FolderMessageFieldDao {
    @Query("SELECT * FROM folder_message_fields WHERE messageId = :messageId ORDER BY `order` ASC")
    suspend fun getForMessage(messageId: Long): List<FolderMessageFieldEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FolderMessageFieldEntity): Long

    @Query("DELETE FROM folder_message_fields WHERE messageId = :messageId")
    suspend fun deleteForMessage(messageId: Long)

    @Query("SELECT * FROM folder_message_fields")
    suspend fun getAll(): List<FolderMessageFieldEntity>

    @Query("""
        SELECT * FROM folder_message_fields
        WHERE label LIKE '%' || :q || '%' OR value LIKE '%' || :q || '%'
    """)
    suspend fun search(q: String): List<FolderMessageFieldEntity>
}

@Dao
interface PasswordEntryDao {
    @Query("SELECT * FROM password_entries ORDER BY updatedAt DESC")
    suspend fun getAll(): List<PasswordEntryEntity>

    @Query("SELECT * FROM password_entries WHERE id = :id")
    suspend fun get(id: Long): PasswordEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PasswordEntryEntity): Long

    @Query("DELETE FROM password_entries WHERE id = :id")
    suspend fun delete(id: Long)
}
