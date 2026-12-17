package com.app.dockeep.ui.screens.files.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesTopBar(
    title: String,
    displayBackIcon: Boolean,
    isRoot: Boolean,
    scrollBehaviour: TopAppBarScrollBehavior,
    onCreateFolder: () -> Unit,
    onGoBack: () -> Unit,
    onNavigateSettings: () -> Unit,
    onSort: () -> Unit,
    onSearch: () -> Unit,
) {
    TopAppBar(
        scrollBehavior = scrollBehaviour,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = if (isRoot) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
            },
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        actions = {
            if (isRoot) {
                IconButton(onClick = onCreateFolder) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = "New folder")
                }
                IconButton(onClick = onSort) {
                    Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort")
                }
                IconButton(onClick = onNavigateSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                }
            } else {
                var showMenu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Search") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            onClick = {
                                showMenu = false
                                onSearch()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("New Folder") },
                            leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, null) },
                            onClick = {
                                showMenu = false
                                onCreateFolder()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sort") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Sort, null) },
                            onClick = {
                                showMenu = false
                                onSort()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                            onClick = {
                                showMenu = false
                                onNavigateSettings()
                            }
                        )
                    }
                }
            }
        },
        navigationIcon = {
            if (displayBackIcon) {
                IconButton(onClick = onGoBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
    )
}
