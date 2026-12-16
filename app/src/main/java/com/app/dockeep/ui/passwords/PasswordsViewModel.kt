package com.app.dockeep.ui.passwords

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.dockeep.data.repository.PasswordRepository
import com.app.dockeep.utils.ExportUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PasswordsViewModel @Inject constructor(
    private val repo: PasswordRepository,
) : ViewModel() {
    private val _items = MutableStateFlow<List<PasswordRepository.PasswordItem>>(emptyList())
    val items = _items.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _items.value = repo.getAll()
        }
    }

    fun save(id: Long?, data: PasswordRepository.PasswordData, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.save(id, data)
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

    fun exportCsv(): String = ExportUtils.exportPasswordsCsv(items.value)
    fun exportJson(): String = ExportUtils.exportPasswordsJson(items.value)
    fun exportEncrypted(pass: String): String =
        ExportUtils.exportPasswordsEncryptedJson(items.value, pass)
}
