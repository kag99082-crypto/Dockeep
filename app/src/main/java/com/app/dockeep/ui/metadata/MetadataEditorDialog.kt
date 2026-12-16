package com.app.dockeep.ui.metadata

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.app.dockeep.data.db.CustomFieldEntity
import com.app.dockeep.data.db.FieldType
import com.app.dockeep.model.DocumentItem

@Composable
fun MetadataEditorDialog(
    item: DocumentItem,
    existingTitle: String?,
    existingDescription: String?,
    existingFields: List<CustomFieldEntity>,
    onSave: (title: String, description: String, fields: List<CustomFieldEntity>) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(existingTitle ?: "") }
    var description by remember { mutableStateOf(existingDescription ?: "") }
    val fields = remember {
        mutableStateListOf<CustomFieldEntity>().apply { addAll(existingFields) }
    }
    var nextTempId by remember { mutableStateOf(-1L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Metadata") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("Original file: ${item.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                Spacer(Modifier.height(12.dp))
                Text("Custom Fields", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                fields.forEachIndexed { index, field ->
                    CustomFieldRow(
                        field = field,
                        onChange = { updated ->
                            fields[index] = updated
                        },
                        onDelete = {
                            fields.removeAt(index)
                        },
                    )
                }
                TextButton(
                    onClick = {
                        fields.add(
                            CustomFieldEntity(
                                id = nextTempId--,
                                fileUri = item.uri.toString(),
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
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(title, description, fields.toList())
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun CustomFieldRow(
    field: CustomFieldEntity,
    onChange: (CustomFieldEntity) -> Unit,
    onDelete: () -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = field.label,
                onValueChange = { onChange(field.copy(label = it)) },
                label = { Text("Label (e.g. #tag, Password)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, null)
            }
        }
        OutlinedTextField(
            value = field.value,
            onValueChange = { onChange(field.copy(value = it)) },
            label = { Text("Value") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = field.type != FieldType.MULTILINE,
            visualTransformation = if (field.type == FieldType.PASSWORD)
                PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        )
        Spacer(Modifier.height(4.dp))
    }
}
