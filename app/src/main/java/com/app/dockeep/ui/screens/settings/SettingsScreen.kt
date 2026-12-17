package com.app.dockeep.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import com.app.dockeep.ui.MainViewModel
import com.app.dockeep.ui.auth.AuthViewModel
import com.app.dockeep.ui.components.ThemeSelectionDialog
import com.app.dockeep.utils.Helper.getAppVersion
import com.app.dockeep.utils.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onGoBack: () -> Unit,
) {
    val activity = LocalActivity.current as ComponentActivity
    val mainVM: MainViewModel = hiltViewModel(activity)
    val authVM: AuthViewModel = hiltViewModel(activity)
    val theme by mainVM.theme.collectAsState()
    var deleteOrig by mainVM.deleteOriginal
    val context = LocalContext.current

    val contentPathLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            mainVM.setContentPathUri(result)
        }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            mainVM.exportBackup(uri) { ok, msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            mainVM.importBackup(uri) { ok, msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                if (ok) {
                    // بعد از restore، session lock شده — کاربر باید آنلاک کنه
                    authVM.refresh()
                }
            }
        }
    }

    var showRestoreConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") }, navigationIcon = {
                IconButton(onClick = onGoBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                }
            })
        }) {
        BackHandler { onGoBack() }

        Box(modifier = Modifier.padding(it)) {
            var openThemeDialog by remember { mutableStateOf(false) }
            val themeOptions = listOf(ThemeMode.AUTO, ThemeMode.DARK, ThemeMode.LIGHT)
            val uriHandler = LocalUriHandler.current

            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 15.dp)
                ) {

                    ListItem(
                        headlineContent = { Text("Save location") },
                        supportingContent = { Text("Choose where imported files will be stored") },
                        leadingContent = { Icon(Icons.Outlined.Folder, null) },
                        modifier = Modifier.clickable {
                            contentPathLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))
                        })

                    ListItem(
                        headlineContent = { Text("Delete originals") },
                        supportingContent = { Text("Remove source files after they are imported") },
                        trailingContent = {
                            Switch(
                                checked = deleteOrig,
                                onCheckedChange = { checked -> mainVM.setDeleteOriginal(checked) })
                        },
                        leadingContent = { Icon(Icons.Outlined.Delete, null) })

                    ListItem(
                        headlineContent = { Text("App theme") },
                        supportingContent = { Text("Switch between light, dark, or system default") },
                        leadingContent = { Icon(Icons.Outlined.Settings, null) },
                        modifier = Modifier.clickable { openThemeDialog = true })

                    ListItem(
                        headlineContent = { Text("Lock app now") },
                        supportingContent = { Text("Require password next time you open Dockeep") },
                        leadingContent = { Icon(Icons.Outlined.Lock, null) },
                        modifier = Modifier.clickable {
                            onGoBack()
                            authVM.lock()
                        })

                    // ==== Backup / Restore ====

                    ListItem(
                        headlineContent = { Text("Backup") },
                        supportingContent = { Text("Export all files, notes, passwords and settings to a zip") },
                        leadingContent = { Icon(Icons.Outlined.Backup, null) },
                        modifier = Modifier.clickable {
                            backupLauncher.launch("dockeep_backup_${System.currentTimeMillis()}.zip")
                        })

                    ListItem(
                        headlineContent = { Text("Restore from backup") },
                        supportingContent = { Text("Import a previous backup (replaces current data)") },
                        leadingContent = { Icon(Icons.Outlined.Restore, null) },
                        modifier = Modifier.clickable { showRestoreConfirm = true })

                    ListItem(
                        headlineContent = { Text("Share app") },
                        supportingContent = { Text("Let others know about Dockeep") },
                        leadingContent = { Icon(Icons.Outlined.Share, null) },
                        modifier = Modifier.clickable {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "https://github.com/mattgdot/Dockeep")
                                type = "text/plain"
                            }
                            try {
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            } catch (_: Exception) {
                                Toast.makeText(context, "Can't open link", Toast.LENGTH_SHORT).show()
                            }
                        })

                    ListItem(
                        headlineContent = { Text("Contact developer") },
                        supportingContent = { Text("Send feedback, report issues, or ask questions") },
                        leadingContent = { Icon(Icons.Outlined.Email, null) },
                        modifier = Modifier.clickable {
                            val emailIntent = Intent(
                                Intent.ACTION_SENDTO, "mailto:decosoftapps@gmail.com".toUri()
                            )
                            try {
                                context.startActivity(emailIntent)
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "Can't open", Toast.LENGTH_SHORT).show()
                            }
                        })

                    ListItem(
                        headlineContent = { Text("Terms & Conditions") },
                        supportingContent = { Text("Read the legal terms for using Dockeep") },
                        leadingContent = { Icon(Icons.Outlined.VerifiedUser, null) },
                        modifier = Modifier.clickable {
                            try {
                                uriHandler.openUri("https://github.com/mattgdot/Dockeep/blob/main/terms_conditions.md")
                            } catch (_: Exception) {
                                Toast.makeText(context, "Can't open link", Toast.LENGTH_SHORT).show()
                            }
                        })

                    ListItem(
                        headlineContent = { Text("Privacy Policy") },
                        supportingContent = { Text("Learn how your data is collected and used") },
                        leadingContent = { Icon(Icons.Outlined.Lock, null) },
                        modifier = Modifier.clickable {
                            try {
                                uriHandler.openUri("https://github.com/mattgdot/Dockeep/blob/main/privacy_policy.md")
                            } catch (_: Exception) {
                                Toast.makeText(context, "Can't open link", Toast.LENGTH_SHORT).show()
                            }
                        })
                }
            }

            if (openThemeDialog) {
                ThemeSelectionDialog(
                    onDismiss = { openThemeDialog = false },
                    onSubmit = { theme -> mainVM.setAppTheme(theme) },
                    themeOptions = themeOptions,
                    initialTheme = theme
                )
            }

            if (showRestoreConfirm) {
                AlertDialog(
                    onDismissRequest = { showRestoreConfirm = false },
                    title = { Text("Restore backup?") },
                    text = {
                        Text(
                            "This will REPLACE all current data (files, notes, passwords, messages) with the backup.\n\n" +
                            "After restore, you'll need to unlock with the password that was used when the backup was made."
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showRestoreConfirm = false
                            restoreLauncher.launch(arrayOf("application/zip"))
                        }) { Text("Choose backup") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRestoreConfirm = false }) {
                            Text("Cancel")
                        }
                    },
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
            ) {
                Text("Version: ${context.getAppVersion()?.versionName ?: ""}")
            }
        }
    }
}
