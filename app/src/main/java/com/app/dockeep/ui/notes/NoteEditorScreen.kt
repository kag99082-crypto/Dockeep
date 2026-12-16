package com.app.dockeep.ui.notes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.app.dockeep.data.db.FieldType
import com.app.dockeep.data.db.NoteEntity
import com.app.dockeep.data.db.NoteFieldEntity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteId: Long,
    onDone: () -> Unit,
    viewModel: NotesViewModel = hiltViewModel(),
) {
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    val fields = remember { mutableStateListOf<NoteFieldEntity>() }
    var existingCreatedAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var nextTempId by remember { mutableStateOf(-1L) }

    LaunchedEffect(noteId) {
        if (!loaded) {
            val (note, existingFields) = viewModel.loadNoteWithFields(noteId)
            if (note != null) {
                title = note.title
                content = note.content
                existingCreatedAt = note.createdAt
                fields.addAll(existingFields)
            }
            loaded = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (noteId == 0L) "New Message" else "Edit Message") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    if (noteId != 0L) {
                        IconButton(onClick = {
                            scope.launch {
                                viewModel.deleteNoteWithFields(noteId)
                                onDone()
                            }
                        }) {
                            Icon(Icons.Default.Delete, null)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Message") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
            )

            Spacer(Modifier.height(20.dp))
            Text("Fields", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Add tags (#tag), passwords, URLs, dates, or any other info",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            fields.forEachIndexed { index, field ->
                NoteFieldRow(
                    field = field,
                    onChange = { fields[index] = it },
                    onDelete = { fields.removeAt(index) },
                )
            }

            TextButton(
                onClick = {
                    fields.add(
                        NoteFieldEntity(
                            id = nextTempId--,
                            noteId = noteId,
                            label = "",
                            value = "",
                            type = FieldType.TEXT,
                            order = fields.size,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Add, null)
                Text("Add field")
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    scope.launch {
                        viewModel.saveNoteWithFields(
                            note = NoteEntity(
                                id = noteId,
                                fileUri = null,
                                title = title.trim(),
                                content = content.trim(),
                                isEncrypted = false,
                                createdAt = existingCreatedAt,
                                updatedAt = System.currentTimeMillis(),
                            ),
                            fields = fields.toList(),
                        )
                        onDone()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save")
            }
        }
    }
}

@Composable
private fun NoteFieldRow(
    field: NoteFieldEntity,
    onChange: (NoteFieldEntity) -> Unit,
    onDelete: () -> Unit,
) {
    var showValue by remember { mutableStateOf(field.type != FieldType.PASSWORD) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FieldTypeDropdown(
                    selected = field.type,
                    onSelect = { newType ->
                        onChange(field.copy(type = newType))
                        if (newType != FieldType.PASSWORD) showValue = true
                    },
                )
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = field.label,
                    onValueChange = { onChange(field.copy(label = it)) },
                    label = { Text("Label") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, null)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = field.value,
                    onValueChange = { onChange(field.copy(value = it)) },
                    label = { Text("Value") },
                    modifier = Modifier.weight(1f),
                    singleLine = field.type != FieldType.MULTILINE,
                    visualTransformation = if (field.type == FieldType.PASSWORD && !showValue)
                        PasswordVisualTransformation()
                    else
                        VisualTransformation.None,
                )
                if (field.type == FieldType.PASSWORD) {
                    IconButton(onClick = { showValue = !showValue }) {
                        Icon(
                            imageVector = if (showValue)
                                Icons.Default.VisibilityOff
                            else
                                Icons.Default.Visibility,
                            contentDescription = null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldTypeDropdown(
    selected: FieldType,
    onSelect: (FieldType) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(selected.name)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FieldType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.name) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    }
                )
            }
        }
    }
}
