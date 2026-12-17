package com.app.dockeep.ui.auth

sealed interface AuthState {
    data object Loading : AuthState
    data object NeedsSetup : AuthState
    data object Locked : AuthState
    data object Unlocked : AuthState
}
