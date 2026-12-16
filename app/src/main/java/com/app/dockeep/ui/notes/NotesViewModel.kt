package com.app.dockeep.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.dockeep.data.db.NoteEntity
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

    init { load() }

    fun load() {
        viewModelScope.launch {
            _notes.value = repo.getStandalone()
        }
    }

    fun save(note: NoteEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.save(note)
            load()
            onDone()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repo.delete(id)
            load()
        }
    }
}
