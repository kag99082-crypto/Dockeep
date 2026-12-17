package com.app.dockeep.data.repository

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.app.dockeep.data.db.AppDatabase
import com.app.dockeep.data.db.CustomFieldEntity
import com.app.dockeep.data.db.FieldType
import com.app.dockeep.data.db.FileMetadataEntity
import com.app.dockeep.data.db.FolderMessageEntity
import com.app.dockeep.data.db.FolderMessageFieldEntity
import com.app.dockeep.data.db.NoteEntity
import com.app.dockeep.data.db.NoteFieldEntity
import com.app.dockeep.data.db.PasswordEntryEntity
import com.app.dockeep.data.files.FilesRepository
import com.app.dockeep.utils.Constants.FILES_DIR
import com.app.dockeep.utils.Helper.guessMimeTypeFromName
import com.app.dockeep.utils.MasterPasswordManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    private val db: AppDatabase,
    private val filesRepo: FilesRepository,
    private val masterPasswordManager: MasterPasswordManager,
    @ApplicationContext private val context: Context,
) {

    // ============ EXPORT ============

    suspend fun exportTo(outputUri: Uri, rootUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val rootDoc = DocumentFile.fromTreeUri(context, rootUri)
                ?: return@withContext Result.failure(Exception("Root folder not found"))

            val allFiles = filesRepo.listAllFiles(rootDoc)
            val rootName = rootDoc.name ?: FILES_DIR

            // path → uri (هم فایل، هم پوشه)
            val pathToUri = allFiles.associate { (path, uri) ->
                val relPath = if (path.startsWith("$rootName/")) {
                    path.removePrefix("$rootName/")
                } else path
                relPath to uri
            }
            // uri string → relative path (reverse)
            val uriToPath = pathToUri.entries.associate { (path, uri) -> uri.toString() to path }

            val dataJson = buildDataJson(uriToPath)
            val fileCount = pathToUri.count { !it.key.endsWith("/") }

            context.contentResolver.openOutputStream(outputUri)?.use { os ->
                ZipOutputStream(BufferedOutputStream(os)).use { zos ->
                    // 1. data.json
                    zos.putNextEntry(ZipEntry("data.json"))
                    zos.write(dataJson.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    // 2. files
                    for ((relPath, uri) in pathToUri) {
                        if (relPath.endsWith("/")) continue  // skip folders
                        try {
                            zos.putNextEntry(ZipEntry("files/$relPath"))
                            context.contentResolver.openInputStream(uri)?.use { it.copyTo(zos) }
                            zos.closeEntry()
                        } catch (_: Exception) {
                            try { zos.closeEntry() } catch (_: Exception) {}
                        }
                    }
                }
            }
            Result.success(fileCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun buildDataJson(uriToPath: Map<String, String>): String {
        fun mapUri(uri: String): String = uriToPath[uri] ?: uri

        // Master password info
        val mpInfo = masterPasswordManager.exportMasterPasswordInfo()

        // Metadata
        val metadataArr = JSONArray()
        db.fileMetadataDao().getAll().forEach { m ->
            metadataArr.put(JSONObject().apply {
                put("fileUri", mapUri(m.fileUri))
                put("title", m.title)
                put("description", m.description)
                put("createdAt", m.createdAt)
                put("updatedAt", m.updatedAt)
            })
        }

        // Custom fields
        val fieldsArr = JSONArray()
        db.customFieldDao().getAll().forEach { f ->
            fieldsArr.put(JSONObject().apply {
                put("fileUri", mapUri(f.fileUri))
                put("label", f.label)
                put("value", f.value)
                put("type", f.type.name)
                put("order", f.order)
            })
        }

        // Notes
        val notesArr = JSONArray()
        db.noteDao().getAll().forEach { n ->
            notesArr.put(JSONObject().apply {
                put("id", n.id)
                put("fileUri", n.fileUri?.let { mapUri(it) })
                put("title", n.title)
                put("content", n.content)
                put("isEncrypted", n.isEncrypted)
                put("createdAt", n.createdAt)
                put("updatedAt", n.updatedAt)
            })
        }

        // Note fields
        val noteFieldsArr = JSONArray()
        db.noteFieldDao().getAll().forEach { f ->
            noteFieldsArr.put(JSONObject().apply {
                put("noteId", f.noteId)
                put("label", f.label)
                put("value", f.value)
                put("type", f.type.name)
                put("order", f.order)
            })
        }

        // Folder messages
        val msgArr = JSONArray()
        db.folderMessageDao().getAll().forEach { m ->
            msgArr.put(JSONObject().apply {
                put("id", m.id)
                put("folderUri", mapUri(m.folderUri))
                put("content", m.content)
                put("attachedFilesJson", rewriteAttachedJson(m.attachedFilesJson, uriToPath))
                put("createdAt", m.createdAt)
                put("updatedAt", m.updatedAt)
            })
        }

        // Folder message fields
        val msgFieldsArr = JSONArray()
        db.folderMessageFieldDao().getAll().forEach { f ->
            msgFieldsArr.put(JSONObject().apply {
                put("messageId", f.messageId)
                put("label", f.label)
                put("value", f.value)
                put("type", f.type.name)
                put("order", f.order)
            })
        }

        // Passwords (encrypted form as-is)
        val pwArr = JSONArray()
        db.passwordEntryDao().getAll().forEach { p ->
            pwArr.put(JSONObject().apply {
                put("id", p.id)
                put("encryptedData", p.encryptedData)
                put("createdAt", p.createdAt)
                put("updatedAt", p.updatedAt)
            })
        }

        return JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            if (mpInfo != null) {
                put("masterPassword", JSONObject().apply {
                    put("salt", mpInfo.salt)
                    put("verifier", mpInfo.verifier)
                })
            }
            put("metadata", metadataArr)
            put("customFields", fieldsArr)
            put("notes", notesArr)
            put("noteFields", noteFieldsArr)
            put("folderMessages", msgArr)
            put("folderMessageFields", msgFieldsArr)
            put("passwords", pwArr)
        }.toString(2)
    }

    private fun rewriteAttachedJson(json: String, uriToPath: Map<String, String>): String {
        return try {
            val arr = JSONArray(json)
            val newArr = JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val oldUri = o.optString("uri")
                val newUri = uriToPath[oldUri] ?: oldUri
                newArr.put(JSONObject().apply {
                    put("uri", newUri)
                    put("name", o.optString("name"))
                    put("mimeType", o.optString("mimeType"))
                    if (o.isNull("size")) put("size", JSONObject.NULL)
                    else put("size", o.optLong("size"))
                })
            }
            newArr.toString()
        } catch (_: Exception) { "[]" }
    }

    // ============ IMPORT ============

    suspend fun importFrom(inputUri: Uri, rootUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val rootDoc = DocumentFile.fromTreeUri(context, rootUri)
                ?: return@withContext Result.failure(Exception("Root folder not found"))

            var dataJson: String? = null
            var importedFiles = 0

            // 1. Unzip
            context.contentResolver.openInputStream(inputUri)?.use { input ->
                ZipInputStream(BufferedInputStream(input)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        when {
                            entry.name == "data.json" -> {
                                val bos = ByteArrayOutputStream()
                                val buf = ByteArray(8192)
                                var n: Int
                                while (zis.read(buf).also { n = it } > 0) {
                                    bos.write(buf, 0, n)
                                }
                                dataJson = bos.toString("UTF-8")
                            }
                            entry.name.startsWith("files/") -> {
                                val relPath = entry.name.removePrefix("files/")
                                val parts = relPath.split("/")
                                var currentDir = rootDoc
                                var ok = true
                                for (i in 0 until parts.size - 1) {
                                    val folderName = parts[i]
                                    val existing = currentDir.findFile(folderName)
                                    currentDir = existing?.takeIf { it.isDirectory }
                                        ?: currentDir.createDirectory(folderName)
                                        ?: run { ok = false; currentDir }
                                    if (!ok) break
                                }
                                if (ok) {
                                    val fileName = parts.last()
                                    val mime = guessMimeTypeFromName(fileName)
                                    // check if exists and delete
                                    currentDir.findFile(fileName)?.delete()
                                    val newFile = currentDir.createFile(mime, fileName)
                                    if (newFile != null) {
                                        context.contentResolver.openOutputStream(newFile.uri)?.use { os ->
                                            val buf = ByteArray(8192)
                                            var n: Int
                                            while (zis.read(buf).also { n = it } > 0) {
                                                os.write(buf, 0, n)
                                            }
                                        }
                                        importedFiles++
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            if (dataJson == null) {
                return@withContext Result.failure(Exception("Invalid backup: no data.json"))
            }

            // 2. Walk new tree
            val allFiles = filesRepo.listAllFiles(rootDoc)
            val rootName = rootDoc.name ?: FILES_DIR
            val pathToUri = allFiles.associate { (path, uri) ->
                val relPath = if (path.startsWith("$rootName/")) {
                    path.removePrefix("$rootName/")
                } else path
                relPath to uri.toString()
            }
            fun mapPath(p: String): String = pathToUri[p] ?: p
            val pathToUriNormalized = allFiles.associate { (path, uri) ->
                val relPath = if (path.startsWith("$rootName/")) {
                    path.removePrefix("$rootName/")
                } else path
                // مسیرها را با و بدون / پایانی هم ثبت می‌کنیم
                relPath to uri.toString()
            }
            fun lookup(p: String): String {
                pathToUriNormalized[p]?.let { return it }
                if (!p.endsWith("/")) {
                    pathToUriNormalized["$p/"]?.let { return it }
                } else {
                    pathToUriNormalized[p.removeSuffix("/")]?.let { return it }
                }
                return p
            }

            // 3. Parse JSON
            val json = JSONObject(dataJson!!)

            // 4. Clear DB
            db.clearAllTables()

            // 5. Restore master password info (if present)
            json.optJSONObject("masterPassword")?.let { mp ->
                val salt = mp.optString("salt")
                val verifier = mp.optString("verifier")
                if (salt.isNotBlank() && verifier.isNotBlank()) {
                    masterPasswordManager.restoreMasterPasswordInfo(
                        MasterPasswordManager.MasterPasswordInfo(salt, verifier)
                    )
                }
            }

            // 6. Insert metadata
            json.optJSONArray("metadata")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.fileMetadataDao().upsert(
                        FileMetadataEntity(
                            fileUri = lookup(o.getString("fileUri")),
                            title = o.optString("title").takeIf { it.isNotBlank() },
                            description = o.optString("description").takeIf { it.isNotBlank() },
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        )
                    )
                }
            }

            // 7. Custom fields
            json.optJSONArray("customFields")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.customFieldDao().insert(
                        CustomFieldEntity(
                            fileUri = lookup(o.getString("fileUri")),
                            label = o.optString("label"),
                            value = o.optString("value"),
                            type = try { FieldType.valueOf(o.optString("type", "TEXT")) }
                                   catch (_: Exception) { FieldType.TEXT },
                            order = o.optInt("order", 0),
                        )
                    )
                }
            }

            // 8. Notes
            json.optJSONArray("notes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.noteDao().upsert(
                        NoteEntity(
                            id = o.optLong("id", 0),
                            fileUri = if (o.isNull("fileUri")) null
                                      else lookup(o.optString("fileUri")),
                            title = o.optString("title"),
                            content = o.optString("content"),
                            isEncrypted = o.optBoolean("isEncrypted", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        )
                    )
                }
            }

            // 9. Note fields
            json.optJSONArray("noteFields")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.noteFieldDao().insert(
                        NoteFieldEntity(
                            noteId = o.optLong("noteId"),
                            label = o.optString("label"),
                            value = o.optString("value"),
                            type = try { FieldType.valueOf(o.optString("type", "TEXT")) }
                                   catch (_: Exception) { FieldType.TEXT },
                            order = o.optInt("order", 0),
                        )
                    )
                }
            }

            // 10. Folder messages
            json.optJSONArray("folderMessages")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.folderMessageDao().upsert(
                        FolderMessageEntity(
                            id = o.optLong("id", 0),
                            folderUri = lookup(o.getString("folderUri")),
                            content = o.optString("content"),
                            attachedFilesJson = rewriteAttachedJsonImport(
                                o.optString("attachedFilesJson", "[]"), ::lookup
                            ),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        )
                    )
                }
            }

            // 11. Folder message fields
            json.optJSONArray("folderMessageFields")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.folderMessageFieldDao().insert(
                        FolderMessageFieldEntity(
                            messageId = o.optLong("messageId"),
                            label = o.optString("label"),
                            value = o.optString("value"),
                            type = try { FieldType.valueOf(o.optString("type", "TEXT")) }
                                   catch (_: Exception) { FieldType.TEXT },
                            order = o.optInt("order", 0),
                        )
                    )
                }
            }

            // 12. Passwords
            json.optJSONArray("passwords")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.passwordEntryDao().upsert(
                        PasswordEntryEntity(
                            id = o.optLong("id", 0),
                            encryptedData = o.optString("encryptedData"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                        )
                    )
                }
            }

            Result.success(importedFiles)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun rewriteAttachedJsonImport(json: String, lookup: (String) -> String): String {
        return try {
            val arr = JSONArray(json)
            val newArr = JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val oldUri = o.optString("uri")
                val newUri = lookup(oldUri)
                newArr.put(JSONObject().apply {
                    put("uri", newUri)
                    put("name", o.optString("name"))
                    put("mimeType", o.optString("mimeType"))
                    if (o.isNull("size")) put("size", JSONObject.NULL)
                    else put("size", o.optLong("size"))
                })
            }
            newArr.toString()
        } catch (_: Exception) { "[]" }
    }
}
