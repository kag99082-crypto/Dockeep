package com.app.dockeep.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onNewFolder: () -> Unit,
    onImportFile: () -> Unit,
    onNewNote: () -> Unit,
    onNewPassword: () -> Unit,
) {
    if (expanded) {
        Card(
            modifier = Modifier
                .width(220.dp)
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                TextButton(
                    onClick = { onExpandedChange(false); onNewFolder() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Folder, null)
                    Text("New Folder", modifier = Modifier.padding(start = 8.dp))
                }
                TextButton(
                    onClick = { onExpandedChange(false); onImportFile() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.FileUpload, null)
                    Text("Import File", modifier = Modifier.padding(start = 8.dp))
                }
                TextButton(
                    onClick = { onExpandedChange(false); onNewNote() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Description, null)
                    Text("New Note", modifier = Modifier.padding(start = 8.dp))
                }
                TextButton(
                    onClick = { onExpandedChange(false); onNewPassword() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Lock, null)
                    Text("New Password", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
    FloatingActionButton(
        onClick = { onExpandedChange(!expanded) },
    ) {
        Icon(
            imageVector = if (expanded) Icons.Default.Close else Icons.Default.Add,
            contentDescription = null
        )
    }
}
