package com.app.dockeep.data.repository

import com.app.dockeep.data.db.AppDatabase
import com.app.dockeep.data.db.NoteEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    private val db: AppDatabase
) {
    suspend fun getStandalone(): List<NoteEntity> = db.noteDao().getStandalone()
    suspend fun getForFile(uri: String): List<NoteEntity> = db.noteDao().getForFile(uri)
    suspend fun get(id: Long): NoteEntity? = db.noteDao().get(id)
    suspend fun save(note: NoteEntity): Long = db.noteDao().upsert(note)
    suspend fun delete(id: Long) = db.noteDao().delete(id)
    suspend fun getAll(): List<NoteEntity> = db.noteDao().getAll()
}
