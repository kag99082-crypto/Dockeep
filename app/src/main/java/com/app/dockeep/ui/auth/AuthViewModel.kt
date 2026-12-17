package com.app.dockeep.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.dockeep.utils.MasterPasswordManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val masterPasswordManager: MasterPasswordManager,
) : ViewModel() {

    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val isSet = masterPasswordManager.isMasterPasswordSet()
            _state.value = if (isSet) AuthState.Locked else AuthState.NeedsSetup
        }
    }

    fun setupPassword(password: String) {
        viewModelScope.launch {
            masterPasswordManager.setupMasterPassword(password)
            _state.value = AuthState.Unlocked
        }
    }

    fun tryUnlock(password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = masterPasswordManager.verifyPassword(password)
            if (ok) {
                _state.value = AuthState.Unlocked
            }
            onResult(ok)
        }
    }

    fun lock() {
        masterPasswordManager.lock()
        _state.value = AuthState.Locked
    }

    fun refresh() {
        viewModelScope.launch {
            if (!masterPasswordManager.isMasterPasswordSet()) {
                _state.value = AuthState.NeedsSetup
            } else if (!masterPasswordManager.isUnlocked()) {
                _state.value = AuthState.Locked
            }
        }
    }
}
