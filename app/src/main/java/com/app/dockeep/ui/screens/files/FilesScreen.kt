package com.app.dockeep.ui.screens.files

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.app.dockeep.data.db.CustomFieldEntity
import com.app.dockeep.data.repository.FolderMessageRepository
import com.app.dockeep.model.DocumentItem
import com.app.dockeep.ui.MainViewModel
import com.app.dockeep.ui.components.AppSearchBar
import com.app.dockeep.ui.components.FabMenu
import com.app.dockeep.ui.components.FileInfoDialog
import com.app.dockeep.ui.components.LoadingDialog
import com.app.dockeep.ui.components.OptionsBottomSheet
import com.app.dockeep.ui.components.SortBottomSheet
import com.app.dockeep.ui.components.TelegramBackground
import com.app.dockeep.ui.messages.FolderMessageCard
import com.app.dockeep.ui.messages.FolderMessagesViewModel
import com.app.dockeep.ui.messages.MessageComposer
import com.app.dockeep.ui.metadata.MetadataEditorDialog
import com.app.dockeep.ui.screens.files.components.Dialogs
import com.app.dockeep.ui.screens.files.components.FileListItem
import com.app.dockeep.ui.screens.files.components.FilesEmptyState
import com.app.dockeep.ui.screens.files.components.FilesTopBar
import com.app.dockeep.ui.screens.files.components.SelectAllCheckbox
import com.app.dockeep.ui.screens.files.components.SelectionTopBar
import com.app.dockeep.utils.Constants.NOTES_ROUTE
import com.app.dockeep.utils.Constants.PASSWORDS_ROUTE
import com.app.dockeep.utils.Constants.SETTINGS_ROUTE
import com.app.dockeep.utils.Helper.openDocument
import com.app.dockeep.utils.Helper.openDocumentIntent
import com.app.dockeep.utils.Helper.resolvePickedFile
import com.app.dockeep.utils.Helper.shareDocument
import com.app.dockeep.utils.Helper.takePersistablePermission
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(
    path: String,
    uri: String,
    navController: NavController,
    onNavigate: (uri: String, path: String) -> Unit,
) {
    val mainVM: MainViewModel = hiltViewModel(LocalActivity.current as ComponentActivity)
    val messagesVM: FolderMessagesViewModel = hiltViewModel(LocalActivity.current as ComponentActivity)

    val contentPathLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result -> mainVM.setContentPathUri(result) }

    val filePathLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result -> mainVM.loadAndCopyFiles(uri, result) }

    val context = LocalContext.current
    val scrollBehaviour = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showRenameFileDialog by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showFabMenu by remember { mutableStateOf(false) }
    var removeOnMove by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<DocumentItem?>(null) }
    var showMetadataEditor by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var metaTitle by remember { mutableStateOf<String?>(null) }
    var metaDesc by remember { mutableStateOf<String?>(null) }
    var metaFields by remember { mutableStateOf<List<CustomFieldEntity>>(emptyList()) }
    var pendingAttachments by remember { mutableStateOf<List<FolderMessageRepository.AttachedFile>>(emptyList()) }
    var messageToDelete by remember { mutableStateOf<FolderMessageRepository.MessageWithAttachments?>(null) }

    // NEW: root / search state
    var isRoot by remember(uri) { mutableStateOf(uri.isBlank()) }
    var searchMode by remember(uri) { mutableStateOf(uri.isBlank()) }
    var messageSent by remember { mutableStateOf(false) }

    val lazyListState = rememberLazyListState()

    val attachmentPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { context.takePersistablePermission(it) }
        pendingAttachments = pendingAttachments + uris.mapNotNull { u ->
            context.resolvePickedFile(u)?.let { pf ->
                FolderMessageRepository.AttachedFile(
                    uri = pf.uri.toString(),
                    name = pf.name,
                    mimeType = pf.mimeType,
                    size = pf.size,
                )
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val filesList by mainVM.filess.collectAsState()
    val titlesMap by mainVM.titlesFlow.collectAsState()
    val messagesMap by messagesVM.messages.collectAsState()
    val folderMessages = messagesMap[uri] ?: emptyList()
    val dirList by mainVM.folders
    val loading by mainVM.loading
    var queryString by remember { mutableStateOf("") }
    var isInSelectionMode by remember { mutableStateOf(false) }
    val selectedItems = remember { mutableStateListOf<DocumentItem>() }
    val scope = rememberCoroutineScope()

    val resetSelectionMode = {
        isInSelectionMode = false
        selectedItems.clear()
        selectedItem = null
    }
    val effectiveItems = selectedItems.ifEmpty {
        selectedItem?.let { listOf(it) } ?: emptyList()
    }

    // Determine root + search mode
    LaunchedEffect(uri) {
        val contentUri = mainVM.getContentPathUri()
        val root = uri.isBlank() || contentUri.isNullOrBlank() || contentUri == uri
        isRoot = root
        searchMode = root
    }

    LaunchedEffect(key1 = uri) {
        try {
            mainVM.loadFiles(uri)
            messagesVM.loadForFolder(uri)
            resetSelectionMode()
        } catch (_: Exception) { }
    }

    // Auto-scroll to newest message when user sends a message
    LaunchedEffect(messageSent, folderMessages.size) {
        if (messageSent && folderMessages.isNotEmpty()) {
            delay(200)
            try {
                val count = lazyListState.layoutInfo.totalItemsCount
                if (count > 0) {
                    lazyListState.animateScrollToItem(count - 1)
                }
            } catch (_: Exception) { }
            messageSent = false
        }
    }

    LaunchedEffect(key1 = isInSelectionMode, key2 = selectedItems.size) {
        if (isInSelectionMode && selectedItems.isEmpty()) isInSelectionMode = false
    }

    BackHandler(
        enabled = navController.previousBackStackEntry != null || isInSelectionMode || (searchMode && !isRoot)
    ) {
        when {
            searchMode && !isRoot -> {
                searchMode = false
                queryString = ""
                scope.launch { mainVM.searchFiles("", uri) }
            }
            isInSelectionMode -> resetSelectionMode()
            else -> navController.popBackStack()
        }
    }

    if (messageToDelete != null) {
        val msg = messageToDelete!!
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { messageToDelete = null },
            title = { androidx.compose.material3.Text("Delete message?") },
            text = { androidx.compose.material3.Text("This action can not be undone.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    messagesVM.deleteMessage(uri, msg.message.id)
                    messageToDelete = null
                }) { androidx.compose.material3.Text("Delete") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { messageToDelete = null }) {
                    androidx.compose.material3.Text("Cancel")
                }
            },
        )
    }

    val scaffoldContent: @Composable () -> Unit = {
        Scaffold(
            containerColor = if (isRoot) MaterialTheme.colorScheme.background else Color.Transparent,
            modifier = Modifier.nestedScroll(scrollBehaviour.nestedScrollConnection),
            floatingActionButton = {
                if (!isInSelectionMode && isRoot) {
                    FabMenu(
                        expanded = showFabMenu,
                        onExpandedChange = { showFabMenu = it },
                        onNewFolder = { showCreateFolderDialog = true },
                        onImportFile = { filePathLauncher.launch(openDocumentIntent) },
                        onNewNote = { navController.navigate(NOTES_ROUTE) },
                        onNewPassword = { navController.navigate(PASSWORDS_ROUTE) },
                    )
                }
            },
            bottomBar = {
                if (!isInSelectionMode && !isRoot) {
                    MessageComposer(
                        pendingAttachments = pendingAttachments,
                        onPickFiles = { attachmentPickerLauncher.launch(arrayOf("*/*")) },
                        onRemoveAttachment = { file ->
                            pendingAttachments = pendingAttachments - file
                        },
                        onSend = { text, attachments ->
                            messageSent = true
                            messagesVM.saveMessage(
                                folderUri = uri,
                                content = text,
                                attachments = attachments,
                            ) {
                                pendingAttachments = emptyList()
                            }
                        },
                    )
                }
            },
            topBar = {
                if (isInSelectionMode) {
                    SelectionTopBar(
                        selectedItems = selectedItems,
                        resetSelectionMode = resetSelectionMode,
                        openOptionsClick = {
                            showOptionsSheet = true
                            selectedItem = selectedItems.firstOrNull()
                        },
                    )
                } else {
                    FilesTopBar(
                        title = path.ifBlank { "Dockeep" },
                        displayBackIcon = navController.previousBackStackEntry != null,
                        isRoot = isRoot,
                        scrollBehaviour = scrollBehaviour,
                        onCreateFolder = { showCreateFolderDialog = true },
                        onNavigateSettings = { navController.navigate(SETTINGS_ROUTE) },
                        onGoBack = { navController.popBackStack() },
                        onSort = { showSortSheet = true },
                        onSearch = { searchMode = true },
                    )
                }
            },
        ) { innerPadding ->

            LaunchedEffect(lifecycleState) {
                if (lifecycleState == Lifecycle.State.RESUMED) {
                    if (mainVM.getContentPathUri().isNullOrBlank() || !mainVM.rootExists()) {
                        if (!mainVM.launched) {
                            contentPathLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))
                        }
                    } else if (queryString.isBlank()) {
                        mainVM.loadFiles(uri)
                        messagesVM.loadForFolder(uri)
                        resetSelectionMode()
                    }
                }
            }

            if (showSortSheet) {
                SortBottomSheet(
                    initial = mainVM.getSortType(),
                    onDismiss = { showSortSheet = false },
                    onSelect = { mainVM.sortFiles(it); showSortSheet = false }
                )
            }

            if (showOptionsSheet) {
                OptionsBottomSheet(
                    items = effectiveItems,
                    onDismiss = { showOptionsSheet = false },
                    onRename = { showRenameFileDialog = true },
                    onDelete = { showConfirmDelete = true },
                    onOpen = { item -> context.openDocument(item.uri, item.mimeType) },
                    onShare = { items ->
                        context.shareDocument(
                            uris = items.map { it.uri }.toList(),
                            mimeTypes = items.map { it.mimeType }
                        )
                    },
                    onMove = { _, delete -> removeOnMove = delete; showMoveDialog = true },
                    onCompress = { _ -> showArchiveDialog = true },
                    onEditMetadata = { item ->
                        selectedItem = item
                        scope.launch {
                            val (meta, fields) = mainVM.loadMetadata(item.uri.toString())
                            metaTitle = meta?.title
                            metaDesc = meta?.description
                            metaFields = fields
                            showMetadataEditor = true
                        }
                    },
                    onShowInfo = { item ->
                        selectedItem = item
                        showInfoDialog = true
                    },
                    onNotes = { _ -> navController.navigate(NOTES_ROUTE) },
                )
            }

            Dialogs(
                effectiveItems = effectiveItems,
                showConfirmDelete = showConfirmDelete,
                onDeleteConfirm = {
                    mainVM.deleteFiles(uri, effectiveItems.map { it.uri })
                    showConfirmDelete = false
                    resetSelectionMode()
                },
                dismissDelete = { showConfirmDelete = false },
                showCreateFolder = showCreateFolderDialog,
                onCreateFolderConfirm = {
                    mainVM.createFolder(uri, it)
                    showCreateFolderDialog = false
                },
                dismissCreateFolder = { showCreateFolderDialog = false },
                showRename = showRenameFileDialog,
                onConfirmRename = {
                    selectedItem?.uri?.let { doc -> mainVM.renameFile(uri, doc, it) }
                    showRenameFileDialog = false
                },
                dismissRename = { showRenameFileDialog = false },
                showMove = showMoveDialog,
                onMoveConfirm = { folderUri ->
                    mainVM.importFiles(
                        effectiveItems.map { it.uri }, folderUri, false, removeOnMove, uri
                    )
                    showMoveDialog = false
                    resetSelectionMode()
                },
                dismissMove = { showMoveDialog = false },
                dirList = dirList,
                rootUri = uri,
                removeOnMove = removeOnMove,
                showArchive = showArchiveDialog,
                onArchiveConfirm = {
                    mainVM.zipFiles(uri, effectiveItems.map { it.uri }, it)
                    showArchiveDialog = false
                    resetSelectionMode()
                },
                dismissArchive = { showArchiveDialog = false }
            )

            if (showMetadataEditor && selectedItem != null) {
                val sel = selectedItem!!
                MetadataEditorDialog(
                    item = sel,
                    existingTitle = metaTitle,
                    existingDescription = metaDesc,
                    existingFields = metaFields,
                    onSave = { title, desc, fields ->
                        scope.launch {
                            mainVM.saveMetadata(sel.uri.toString(), title, desc, fields)
                            showMetadataEditor = false
                            metaTitle = null
                            metaDesc = null
                            metaFields = emptyList()
                            resetSelectionMode()
                        }
                    },
                    onDismiss = { showMetadataEditor = false },
                )
            }

            if (showInfoDialog && selectedItem != null) {
                FileInfoDialog(
                    item = selectedItem!!,
                    path = path,
                    onDismiss = { showInfoDialog = false; resetSelectionMode() },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Search bar only in root OR when searchMode is active
                if (!isInSelectionMode && (isRoot || searchMode)) {
                    AppSearchBar(
                        onSearch = {
                            queryString = it
                            mainVM.searchFiles(it, uri)
                        },
                        query = queryString
                    )
                }
                if (loading) LoadingDialog()
                if (filesList.isEmpty() && folderMessages.isEmpty() && !loading) FilesEmptyState()

                Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // ===== Files first (top) =====
                        if (isInSelectionMode) {
                            item {
                                SelectAllCheckbox { isChecked ->
                                    if (isChecked) selectedItems.addAll(filesList)
                                    else selectedItems.clear()
                                }
                            }
                        }
                        item { Spacer(Modifier.height(10.dp)) }
                        items(filesList) { item ->
                            val isSelected = selectedItems.contains(item)
                            FileListItem(
                                item = item,
                                customTitle = titlesMap[item.uri.toString()],
                                onClick = {
                                    if (item.isFolder) onNavigate(item.uri.toString(), item.name)
                                    else context.openDocument(item.uri, item.mimeType)
                                },
                                onMoreClick = { selectedItem = item; showOptionsSheet = true },
                                isSelected = isSelected,
                                selectionMode = isInSelectionMode,
                                addToSelected = { selectedItems.add(item) },
                                removeFromSelected = { selectedItems.remove(item) },
                                onLongClick = {
                                    isInSelectionMode = true
                                    selectedItems.add(item)
                                },
                            )
                        }
                        item { Spacer(Modifier.height(10.dp)) }

                        // ===== Messages below (newest at bottom, ASC order) =====
                        if (folderMessages.isNotEmpty()) {
                            item { Spacer(Modifier.height(8.dp)) }
                            items(folderMessages, key = { it.message.id }) { msg ->
                                FolderMessageCard(
                                    item = msg,
                                    onDelete = { messageToDelete = msg },
                                    onFileClick = { file ->
                                        context.openDocument(
                                            android.net.Uri.parse(file.uri),
                                            file.mimeType,
                                        )
                                    },
                                )
                            }
                            item { Spacer(Modifier.height(8.dp)) }
                        }

                        // Bottom spacer (for composer visibility)
                        item {
                            Spacer(Modifier.height(if (isRoot) 80.dp else 100.dp))
                        }
                    }
                }
            }
        }
    }

    if (isRoot) {
        scaffoldContent()
    } else {
        TelegramBackground { scaffoldContent() }
    }
}
