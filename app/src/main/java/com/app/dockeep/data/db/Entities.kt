package com.app.dockeep.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class FieldType { TEXT, PASSWORD, URL, DATE, NUMBER, MULTILINE, TAG }

@Entity(tableName = "file_metadata")
data class FileMetadataEntity(
    @PrimaryKey val fileUri: String,
    val title: String? = null,
    val description: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_fields")
data class CustomFieldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileUri: String,
    val label: String,
    val value: String,
    val type: FieldType = FieldType.TEXT,
    val order: Int = 0,
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "template_fields")
data class TemplateFieldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val label: String,
    val type: FieldType,
    val defaultValue: String = "",
    val order: Int = 0,
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileUri: String? = null,
    val title: String = "",
    val content: String = "",
    val isEncrypted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "note_fields")
data class NoteFieldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val label: String,
    val value: String,
    val type: FieldType = FieldType.TEXT,
    val order: Int = 0,
)

/**
 * پیام داخل پوشه (مثل Saved Messages تلگرام).
 * attachedFilesJson = JSON array of {uri, name, mimeType, size}
 */
@Entity(tableName = "folder_messages")
data class FolderMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderUri: String,
    val content: String = "",
    val attachedFilesJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "folder_message_fields")
data class FolderMessageFieldEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageId: Long,
    val label: String,
    val value: String,
    val type: FieldType = FieldType.TEXT,
    val order: Int = 0,
)

@Entity(tableName = "password_entries")
data class PasswordEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val encryptedData: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
