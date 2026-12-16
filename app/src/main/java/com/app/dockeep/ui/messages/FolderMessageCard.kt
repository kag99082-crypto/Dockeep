package com.app.dockeep.ui.messages

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.dockeep.data.repository.FolderMessageRepository
import com.app.dockeep.utils.Helper.getTimeAgo
import com.app.dockeep.utils.Helper.humanReadableSize

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderMessageCard(
    item: FolderMessageRepository.MessageWithAttachments,
    onDelete: () -> Unit,
    onFileClick: (FolderMessageRepository.AttachedFile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .combinedClickable(
                onClick = { },
                onLongClick = onDelete,
            )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (item.message.content.isNotBlank()) {
                Text(
                    text = item.message.content,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            if (item.attachments.isNotEmpty()) {
                if (item.message.content.isNotBlank()) Spacer(Modifier.height(8.dp))
                item.attachments.forEach { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onFileClick(file) },
                                onLongClick = { },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            file.size?.let {
                                Text(
                                    text = humanReadableSize(it),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = getTimeAgo(item.message.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
