package com.app.dockeep.ui.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.compose.rememberNavController
import com.app.dockeep.ui.MainViewModel
import com.app.dockeep.ui.auth.AuthState
import com.app.dockeep.ui.auth.AuthViewModel
import com.app.dockeep.ui.auth.LoadingScreen
import com.app.dockeep.ui.auth.LockScreen
import com.app.dockeep.ui.auth.SetupMasterPasswordScreen
import com.app.dockeep.ui.navigation.NavGraph
import com.app.dockeep.ui.theme.DockeepTheme
import com.app.dockeep.utils.ThemeMode
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val authVM: AuthViewModel = hiltViewModel()
            val mainVM: MainViewModel = hiltViewModel()
            val authState by authVM.state.collectAsState()
            val theme by mainVM.theme.collectAsState()
            val firstStart by mainVM.firstStart

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                authVM.refresh()
            }

            DockeepTheme(
                darkTheme = when (theme) {
                    ThemeMode.AUTO -> isSystemInDarkTheme()
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                }
            ) {
                when (authState) {
                    AuthState.Loading -> LoadingScreen()
                    AuthState.NeedsSetup -> SetupMasterPasswordScreen(authVM)
                    AuthState.Locked -> LockScreen(authVM)
                    AuthState.Unlocked -> {
                        val navController = rememberNavController()
                        NavGraph(navController, firstStart)
                    }
                }
            }
        }
    }
}
