package com.app.dockeep.data.repository

import com.app.dockeep.data.db.AppDatabase
import com.app.dockeep.data.db.CustomFieldEntity
import com.app.dockeep.data.db.FileMetadataEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MetadataRepository @Inject constructor(
    private val db: AppDatabase
) {
    suspend fun getMetadata(uri: String): FileMetadataEntity? =
        db.fileMetadataDao().get(uri)

    suspend fun saveMetadata(
        uri: String, title: String?, description: String?
    ) {
        val existing = db.fileMetadataDao().get(uri)
        db.fileMetadataDao().upsert(
            FileMetadataEntity(
                fileUri = uri,
                title = title?.takeIf { it.isNotBlank() },
                description = description?.takeIf { it.isNotBlank() },
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteMetadata(uri: String) {
        db.fileMetadataDao().delete(uri)
        db.customFieldDao().deleteForFile(uri)
    }

    suspend fun getFields(uri: String): List<CustomFieldEntity> =
        db.customFieldDao().getForFile(uri)

    suspend fun addField(field: CustomFieldEntity): Long =
        db.customFieldDao().insert(field)

    suspend fun updateField(field: CustomFieldEntity) =
        db.customFieldDao().update(field)

    suspend fun deleteField(id: Long) =
        db.customFieldDao().delete(id)

    suspend fun deleteFieldForFile(uri: String) =
        db.customFieldDao().deleteForFile(uri)

    suspend fun getTitlesFor(uris: List<String>): Map<String, String> {
        if (uris.isEmpty()) return emptyMap()
        val all = db.fileMetadataDao().getAll()
        return all.filter { it.fileUri in uris && !it.title.isNullOrBlank() }
            .associate { it.fileUri to it.title!! }
    }
}
