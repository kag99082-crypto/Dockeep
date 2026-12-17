package com.app.dockeep.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.application
import androidx.lifecycle.viewModelScope
import com.app.dockeep.data.db.CustomFieldEntity
import com.app.dockeep.data.db.FileMetadataEntity
import com.app.dockeep.data.files.FilesRepository
import com.app.dockeep.data.preferences.DataStoreRepository
import com.app.dockeep.data.repository.BackupRepository
import com.app.dockeep.data.repository.MetadataRepository
import com.app.dockeep.model.DocumentItem
import com.app.dockeep.utils.Constants.CONTENT_PATH_KEY
import com.app.dockeep.utils.Constants.DELETE_KEY
import com.app.dockeep.utils.Constants.FIRST_START_KEY
import com.app.dockeep.utils.Constants.SORT_TYPE_KEY
import com.app.dockeep.utils.Constants.THEME_KEY
import com.app.dockeep.utils.Helper.extractUris
import com.app.dockeep.utils.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val prefRepo: DataStoreRepository,
    private val filesRepo: FilesRepository,
    private val metadataRepo: MetadataRepository,
    private val backupRepo: BackupRepository,
    application: Application
) : AndroidViewModel(application) {

    private val files = MutableStateFlow(listOf<DocumentItem>())
    val filess = files.asStateFlow()

    private val titles = MutableStateFlow<Map<String, String>>(emptyMap())
    val titlesFlow = titles.asStateFlow()

    var folders = mutableStateOf(listOf<Pair<String, Uri>>())
    val loading = mutableStateOf(false)
    var launched = false

    private val _theme = MutableStateFlow(ThemeMode.AUTO)
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    val firstStart = mutableStateOf(true)
    val deleteOriginal = mutableStateOf(true)

    init {
        getAppTheme()
        getFirstStart()
        getDeleteOriginal()
        viewModelScope.launch(Dispatchers.IO) {
            getContentPathUri()?.let { uri -> loadFiles(uri) }
        }
    }

    suspend fun getContentPathUri(): String? = prefRepo.getString(CONTENT_PATH_KEY)

    fun getSortType(): String = runBlocking {
        prefRepo.getString(SORT_TYPE_KEY) ?: "Name A - Z"
    }

    fun setSortType(type: String) {
        viewModelScope.launch { prefRepo.putString(SORT_TYPE_KEY, type) }
    }

    fun getAppTheme() = runBlocking {
        prefRepo.getString(THEME_KEY)?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()?.let { _theme.value = it }
        }
    }

    fun setAppTheme(th: ThemeMode) {
        viewModelScope.launch {
            _theme.value = th
            prefRepo.putString(THEME_KEY, th.name)
        }
    }

    fun getFirstStart() = runBlocking {
        firstStart.value = prefRepo.getBool(FIRST_START_KEY) ?: true
    }

    fun setFirstStart(bool: Boolean) {
        viewModelScope.launch {
            prefRepo.putBool(FIRST_START_KEY, bool)
            firstStart.value = bool
        }
    }

    fun getDeleteOriginal() = runBlocking {
        deleteOriginal.value = prefRepo.getBool(DELETE_KEY) ?: false
    }

    fun setDeleteOriginal(bool: Boolean) {
        viewModelScope.launch {
            prefRepo.putBool(DELETE_KEY, bool)
            deleteOriginal.value = bool
        }
    }

    suspend fun rootExists(): Boolean =
        filesRepo.pathExists(getContentPathUri()?.toUri() ?: Uri.EMPTY)

    private suspend fun resolveFolderUri(folderUri: String): Uri {
        val uriString = folderUri.ifBlank { getContentPathUri() ?: "" }
        return uriString.toUri()
    }

    private suspend fun setLoading(boolean: Boolean) {
        withContext(Dispatchers.Main) { loading.value = boolean }
    }

    private suspend fun displayMessage(message: String) {
        withContext(Dispatchers.Main) {
            Toast.makeText(application, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun setContentPathUri(result: ActivityResult) {
        if (result.resultCode != Activity.RESULT_OK) return
        val uri = result.data?.data ?: return
        launched = true
        viewModelScope.launch {
            filesRepo.setRootLocation(uri).toString().let {
                prefRepo.putString(CONTENT_PATH_KEY, it)
                setFirstStart(false)
                loadFiles(getContentPathUri() ?: "")
            }
        }
    }

    suspend fun loadFiles(folderUri: String = "") {
        if (files.value.isEmpty()) setLoading(true)
        val folder = resolveFolderUri(folderUri)
        val fileList = withContext(Dispatchers.IO) { filesRepo.listFilesInDirectory(folder) }
        withContext(Dispatchers.Main) {
            files.value = fileList.toList()
            sortFiles(getSortType())
        }
        setLoading(false)

        val folderList = withContext(Dispatchers.IO) {
            filesRepo.listAllDirectories(getContentPathUri()?.toUri() ?: Uri.EMPTY)
        }
        withContext(Dispatchers.Main) { folders.value = folderList }

        val titlesMap = withContext(Dispatchers.IO) {
            metadataRepo.getTitlesFor(fileList.map { it.uri.toString() })
        }
        withContext(Dispatchers.Main) { titles.value = titlesMap }
    }

    fun loadAndCopyFiles(folderUri: String = "", result: ActivityResult) {
        if (result.resultCode != Activity.RESULT_OK) return
        viewModelScope.launch(Dispatchers.IO) {
            setLoading(true)
            val uris = result.data?.extractUris() ?: return@launch
            val folder = resolveFolderUri(folderUri)
            filesRepo.copyFilesToFolder(folder, uris, deleteOriginal.value)
            loadFiles(folder.toString())
        }
    }

    fun searchFiles(query: String, parent: String) {
        viewModelScope.launch {
            if (query.isNotBlank()) {
                val result = withContext(Dispatchers.IO) {
                    filesRepo.searchFiles(query, getContentPathUri()?.toUri() ?: Uri.EMPTY)
                }
                withContext(Dispatchers.Main) { files.value = result.toList() }
            } else {
                loadFiles(parent)
            }
        }
    }

    fun createFolder(parent: String = "", name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val folder = resolveFolderUri(parent)
            filesRepo.createDirectory(folder, name)
            loadFiles(folder.toString())
            displayMessage("Created successfully")
        }
    }

    fun deleteFiles(folder: String, uris: List<Uri>) {
        viewModelScope.launch(Dispatchers.IO) {
            setLoading(true)
            uris.forEach { doc -> filesRepo.deleteDocument(doc) }
            loadFiles(folder)
            displayMessage("Deleted successfully")
        }
    }

    fun zipFiles(folder: String, uris: List<Uri>, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            setLoading(true)
            val root = resolveFolderUri(folder)
            val finalName = if (name.endsWith(".zip")) name else "$name.zip"
            filesRepo.createArchive(root, finalName, uris)
            loadFiles(folder)
            displayMessage("Archived successfully")
        }
    }

    fun sortFiles(type: String) {
        setSortType(type)
        when (type) {
            "Name A - Z" -> files.value = files.value.sortedWith(
                compareByDescending<DocumentItem> { it.isFolder }.thenBy { it.name.lowercase() }
            ).toList()
            "Name Z - A" -> files.value = files.value.sortedWith(
                compareByDescending<DocumentItem> { it.isFolder }.thenByDescending { it.name.lowercase() }
            ).toList()
            "Largest first" -> files.value = files.value.sortedWith(
                compareByDescending<DocumentItem> { it.isFolder }.thenByDescending { it.size }
            ).toList()
            "Smallest first" -> files.value = files.value.sortedWith(
                compareByDescending<DocumentItem> { it.isFolder }.thenBy { it.size }
            ).toList()
            "Newest first" -> files.value = files.value.sortedWith(
                compareByDescending<DocumentItem> { it.isFolder }.thenByDescending { it.date }
            ).toList()
            "Oldest first" -> files.value = files.value.sortedWith(
                compareByDescending<DocumentItem> { it.isFolder }.thenBy { it.date }
            ).toList()
        }
    }

    fun renameFile(folder: String = "", doc: Uri, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            filesRepo.renameDocument(doc, name)
            loadFiles(folder)
            displayMessage("Renamed successfully")
        }
    }

    fun importFiles(
        uris: List<Uri>,
        folderUri: String = "",
        load: Boolean = true,
        remove: Boolean = false,
        src: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            setLoading(true)
            val folder = resolveFolderUri(folderUri)
            filesRepo.copyFilesToFolder(folder, uris)
            if (remove) uris.forEach { filesRepo.deleteDocument(it) }
            val srcUri = resolveFolderUri(src)
            setLoading(false)
            if (load) loadFiles(folderUri)
            if (remove) loadFiles(srcUri.toString())
        }
    }

    // ==== Metadata helpers ====

    suspend fun loadMetadata(uri: String): Pair<FileMetadataEntity?, List<CustomFieldEntity>> {
        return withContext(Dispatchers.IO) {
            metadataRepo.getMetadata(uri) to metadataRepo.getFields(uri)
        }
    }

    suspend fun saveMetadata(
        uri: String,
        title: String,
        description: String,
        fields: List<CustomFieldEntity>,
    ) {
        withContext(Dispatchers.IO) {
            metadataRepo.saveMetadata(uri, title, description)
            metadataRepo.deleteFieldForFile(uri)
            fields.forEachIndexed { i, f ->
                metadataRepo.addField(f.copy(fileUri = uri, order = i))
            }
        }
        val fileUris = files.value.map { it.uri.toString() }
        val updatedTitles = withContext(Dispatchers.IO) { metadataRepo.getTitlesFor(fileUris) }
        withContext(Dispatchers.Main) { titles.value = updatedTitles }
    }

    // ==== Backup / Restore ====

    fun exportBackup(outputUri: Uri, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val rootUri = getContentPathUri()?.toUri()
            if (rootUri == null) {
                onResult(false, "Save location not set")
                return@launch
            }
            setLoading(true)
            val result = backupRepo.exportTo(outputUri, rootUri)
            setLoading(false)
            result.fold(
                onSuccess = { count -> onResult(true, "Backed up $count files") },
                onFailure = { e -> onResult(false, "Backup failed: ${e.message}") }
            )
        }
    }

    fun importBackup(inputUri: Uri, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val rootUri = getContentPathUri()?.toUri()
            if (rootUri == null) {
                onResult(false, "Save location not set")
                return@launch
            }
            setLoading(true)
            val result = backupRepo.importFrom(inputUri, rootUri)
            setLoading(false)
            result.fold(
                onSuccess = { count ->
                    onResult(true, "Restored $count files. Unlock with your old password.")
                },
                onFailure = { e -> onResult(false, "Restore failed: ${e.message}") }
            )
        }
    }
}
