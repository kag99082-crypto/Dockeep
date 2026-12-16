package com.app.dockeep.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.dockeep.data.repository.FolderMessageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FolderMessagesViewModel @Inject constructor(
    private val repo: FolderMessageRepository,
) : ViewModel() {

    private val _messages = MutableStateFlow<Map<String, List<FolderMessageRepository.MessageWithAttachments>>>(emptyMap())
    val messages = _messages.asStateFlow()

    fun loadForFolder(folderUri: String) {
        viewModelScope.launch {
            val list = repo.getForFolder(folderUri)
            _messages.value = _messages.value + (folderUri to list)
        }
    }

    fun saveMessage(
        folderUri: String,
        content: String,
        attachments: List<FolderMessageRepository.AttachedFile>,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repo.save(null, folderUri, content, attachments)
            loadForFolder(folderUri)
            onDone()
        }
    }

    fun deleteMessage(folderUri: String, id: Long) {
        viewModelScope.launch {
            repo.delete(id)
            loadForFolder(folderUri)
        }
    }
}
