package com.app.dockeep.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    onGoBack: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    var query by remember { mutableStateOf("") }
    val results by viewModel.results.collectAsState()
    var lastJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search") },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    lastJob?.cancel()
                    if (it.isNotBlank()) {
                        lastJob = scope.launch {
                            delay(300)
                            viewModel.search(it)
                        }
                    }
                },
                label = { Text("Search files, notes, messages, passwords...") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))

            val r = results
            when {
                r == null || query.isBlank() -> {
                    Text("Type to search...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                r.isEmpty -> {
                    Text("No results",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {
                    LazyColumn {
                        if (r.metadata.isNotEmpty()) {
                            item { SectionTitle("File metadata") }
                            items(r.metadata) { m ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(m.title ?: "(untitled)",
                                            style = MaterialTheme.typography.titleSmall)
                                        if (!m.description.isNullOrBlank()) {
                                            Text(m.description,
                                                style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                        if (r.folderMessages.isNotEmpty()) {
                            item { SectionTitle("Folder messages") }
                            items(r.folderMessages) { m ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(m.content.ifBlank { "(empty)" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 3)
                                    }
                                }
                            }
                        }
                        if (r.folderMessageFields.isNotEmpty()) {
                            item { SectionTitle("Message fields") }
                            items(r.folderMessageFields) { f ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("${f.label}: ${f.value}",
                                            style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                        if (r.notes.isNotEmpty()) {
                            item { SectionTitle("Saved Messages") }
                            items(r.notes) { n ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(n.title.ifBlank { "Untitled" },
                                            style = MaterialTheme.typography.titleSmall)
                                        Text(n.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 3)
                                    }
                                }
                            }
                        }
                        if (r.noteFields.isNotEmpty()) {
                            item { SectionTitle("Note fields") }
                            items(r.noteFields) { f ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("${f.label}: ${f.value}",
                                            style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                        if (r.fields.isNotEmpty()) {
                            item { SectionTitle("File fields") }
                            items(r.fields) { f ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("${f.label}: ${f.value}",
                                            style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                        if (r.passwords.isNotEmpty()) {
                            item { SectionTitle("Passwords") }
                            items(r.passwords) { p ->
                                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(p.data.siteName, style = MaterialTheme.typography.titleSmall)
                                        Text(p.data.username,
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.primary)
}
