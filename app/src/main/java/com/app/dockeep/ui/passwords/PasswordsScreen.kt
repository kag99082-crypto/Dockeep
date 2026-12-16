package com.app.dockeep.ui.passwords

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.app.dockeep.data.repository.PasswordRepository
import com.app.dockeep.utils.ExportUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordsScreen(
    onGoBack: () -> Unit,
    viewModel: PasswordsViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsState()
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PasswordRepository.PasswordItem?>(null) }
    var showExport by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Password Vault") },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = { showExport = true }) {
                        Icon(Icons.Default.Share, null)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showEditor = true
            }) { Icon(Icons.Default.Add, null) }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
        ) {
            items(items) { item ->
                PasswordCard(
                    item = item,
                    onClick = { editing = item; showEditor = true },
                    onDelete = { viewModel.delete(item.id) },
                )
            }
        }
    }

    if (showEditor) {
        PasswordEditorDialog(
            initial = editing?.data,
            onSave = { data ->
                viewModel.save(editing?.id, data) { showEditor = false }
            },
            onDismiss = { showEditor = false }
        )
    }

    if (showExport) {
        ExportDialog(
            onCsv = {
                ExportUtils.shareText(context, viewModel.exportCsv(), "Passwords CSV")
                showExport = false
            },
            onJson = {
                ExportUtils.shareText(context, viewModel.exportJson(), "Passwords JSON")
                showExport = false
            },
            onEncrypted = { pass ->
                ExportUtils.shareText(context, viewModel.exportEncrypted(pass), "Passwords Encrypted")
                showExport = false
            },
            onDismiss = { showExport = false }
        )
    }
}

@Composable
private fun PasswordCard(
    item: PasswordRepository.PasswordItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    var showPass by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.data.siteName.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.titleMedium)
                if (item.data.username.isNotBlank())
                    Text(item.data.username, style = MaterialTheme.typography.bodySmall)
                Row {
                    Text(
                        if (showPass) item.data.password else "••••••••",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(
                            if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            null
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null) }
        }
    }
}

@Composable
private fun PasswordEditorDialog(
    initial: PasswordRepository.PasswordData?,
    onSave: (PasswordRepository.PasswordData) -> Unit,
    onDismiss: () -> Unit,
) {
    var siteName by remember { mutableStateOf(initial?.siteName ?: "") }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var url by remember { mutableStateOf(initial?.url ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var showPass by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Password" else "Edit Password") },
        text = {
            Column {
                OutlinedTextField(value = siteName, onValueChange = { siteName = it },
                    label = { Text("Site Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = username, onValueChange = { username = it },
                    label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("Password") }, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (showPass) VisualTransformation.None
                                           else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility, null
                            )
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = url, onValueChange = { url = it },
                    label = { Text("URL") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it },
                    label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(PasswordRepository.PasswordData(siteName, username, password, url, notes))
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ExportDialog(
    onCsv: () -> Unit,
    onJson: () -> Unit,
    onEncrypted: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var showEncryptPrompt by remember { mutableStateOf(false) }
    var pass by remember { mutableStateOf("") }

    if (showEncryptPrompt) {
        AlertDialog(
            onDismissRequest = { showEncryptPrompt = false },
            title = { Text("Encrypt Export") },
            text = {
                Column {
                    Text("Enter a password to encrypt the export:")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pass, onValueChange = { pass = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pass.isNotBlank()) { onEncrypted(pass); showEncryptPrompt = false }
                }) { Text("Export") }
            },
            dismissButton = {
                TextButton(onClick = { showEncryptPrompt = false }) { Text("Cancel") }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Export Passwords") },
            text = {
                Column {
                    TextButton(onClick = onCsv, modifier = Modifier.fillMaxWidth()) {
                        Text("CSV (plain)")
                    }
                    TextButton(onClick = onJson, modifier = Modifier.fillMaxWidth()) {
                        Text("JSON (plain)")
                    }
                    TextButton(onClick = { showEncryptPrompt = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("JSON (encrypted)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Close") }
            },
        )
    }
}
