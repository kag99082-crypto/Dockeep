package com.app.dockeep.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.app.dockeep.model.DocumentItem
import com.app.dockeep.utils.Helper.humanReadableSize

@Composable
fun FileInfoDialog(
    item: DocumentItem,
    path: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        title = { Text("File Info") },
        text = {
            Column {
                InfoRow("Name", item.name)
                InfoRow("Location", "Dockeep/$path")
                InfoRow("Type", if (item.isFolder) "Folder" else item.mimeType)
                if (!item.isFolder) {
                    item.size?.let { InfoRow("Size", humanReadableSize(it)) }
                }
                item.date?.let {
                    InfoRow("Modified", java.util.Date(it).toString())
                }
                InfoRow("URI", item.uri.toString())
            }
        },
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
    }
}
