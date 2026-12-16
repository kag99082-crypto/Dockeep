package com.app.dockeep.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.dockeep.data.db.NoteEntity
import com.app.dockeep.data.db.NoteFieldEntity
import com.app.dockeep.data.repository.NoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val repo: NoteRepository,
) : ViewModel() {
    private val _notes = MutableStateFlow<List<NoteEntity>>(emptyList())
    val notes = _notes.asStateFlow()

    private val _fieldsByNote = MutableStateFlow<Map<Long, List<NoteFieldEntity>>>(emptyMap())
    val fieldsByNote = _fieldsByNote.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            val allNotes = repo.getStandalone()
            _notes.value = allNotes
            val map = mutableMapOf<Long, List<NoteFieldEntity>>()
            allNotes.forEach { note ->
                map[note.id] = repo.getFields(note.id)
            }
            _fieldsByNote.value = map
        }
    }

    suspend fun loadNoteWithFields(noteId: Long): Pair<NoteEntity?, List<NoteFieldEntity>> {
        return if (noteId == 0L) {
            null to emptyList()
        } else {
            repo.get(noteId) to repo.getFields(noteId)
        }
    }

    suspend fun saveNoteWithFields(note: NoteEntity, fields: List<NoteFieldEntity>): Long {
        val noteId = repo.save(note)
        repo.saveFields(noteId, fields)
        load()
        return noteId
    }

    suspend fun deleteNoteWithFields(noteId: Long) {
        repo.delete(noteId)
        load()
    }
}
