package com.app.dockeep.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.pm.PackageInfoCompat
import androidx.documentfile.provider.DocumentFile
import com.app.dockeep.model.AppVersion
import java.text.DecimalFormat
import java.util.concurrent.TimeUnit
import kotlin.math.log10
import kotlin.math.pow

data class PickedFile(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val size: Long?,
)

object Helper {
    fun Context.openDocument(uri: Uri, mimeType: String?) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try { startActivity(intent) } catch (_: Exception) {
            Toast.makeText(this, "Can't open document", Toast.LENGTH_SHORT).show()
        }
    }

    fun Context.shareDocument(uris: List<Uri>, mimeTypes: List<String>) {
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_STREAM, uris[0])
                type = mimeTypes[0]
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri("", uris[0])
            }
        } else {
            val array = arrayListOf<Uri>()
            array.addAll(uris)
            val clipD = ClipData("", mimeTypes.toTypedArray(), ClipData.Item(uris[0]))
            for (i in 1 until uris.size) clipD.addItem(ClipData.Item(uris[i]))
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                setType("*/*")
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, array)
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                clipData = clipD
            }
        }
        try { startActivity(Intent.createChooser(intent, null)) } catch (_: Exception) {
            Toast.makeText(this, "Can't share document", Toast.LENGTH_SHORT).show()
        }
    }

    fun Intent.extractUris(): List<Uri> {
        val uriList = mutableListOf<Uri>()
        clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { uriList.add(it) }
            }
        }
        data?.let { uriList.add(it) }
        return uriList
    }

    val openDocumentIntent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        setType("*/*")
    }

    fun Context.getAppVersion(): AppVersion? {
        return try {
            val packageManager = packageManager
            val packageName = packageName
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                packageManager.getPackageInfo(packageName, 0)
            }
            AppVersion(
                versionName = packageInfo.versionName,
                versionNumber = PackageInfoCompat.getLongVersionCode(packageInfo),
            )
        } catch (_: Exception) { null }
    }

    fun Context.getAppName(): String = applicationInfo.loadLabel(packageManager).toString()

    fun humanReadableSize(bytes: Long, decimalPlaces: Int = 1): String {
        if (bytes <= 0) return "0 Bytes"
        val units = arrayOf("Bytes", "KB", "MB", "GB", "TB", "PB", "EB")
        val magnitude = (log10(bytes.toDouble()) / log10(1000.0)).toInt()
        val unitIndex = if (magnitude >= units.size) units.size - 1 else magnitude
        val valueInUnit = bytes / 1000.0.pow(unitIndex.toDouble())
        val decimalFormat = DecimalFormat("#,##0.${"#".repeat(decimalPlaces)}")
        return "${decimalFormat.format(valueInUnit)} ${units[unitIndex]}"
    }

    fun getTimeAgo(time: Long): String {
        val timestamp = if (time < 1_000_000_000_000L) time * 1000 else time
        val now = System.currentTimeMillis()
        if (timestamp > now || timestamp <= 0) return "in the future"
        val diff = now - timestamp
        return when {
            diff < TimeUnit.MINUTES.toMillis(1) -> "Just now"
            diff < TimeUnit.HOURS.toMillis(1) -> {
                val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
                "$minutes minute${if (minutes > 1) "s" else ""} ago"
            }
            diff < TimeUnit.DAYS.toMillis(1) -> {
                val hours = TimeUnit.MILLISECONDS.toHours(diff)
                "$hours hour${if (hours > 1) "s" else ""} ago"
            }
            diff < TimeUnit.DAYS.toMillis(30) -> {
                val days = TimeUnit.MILLISECONDS.toDays(diff)
                "$days day${if (days > 1) "s" else ""} ago"
            }
            diff < TimeUnit.DAYS.toMillis(365) -> {
                val months = TimeUnit.MILLISECONDS.toDays(diff) / 30
                "$months month${if (months > 1) "s" else ""} ago"
            }
            else -> {
                val years = TimeUnit.MILLISECONDS.toDays(diff) / 365
                "$years year${if (years > 1) "s" else ""} ago"
            }
        }
    }

    fun Context.takePersistablePermission(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) { }
    }

    fun Context.resolvePickedFile(uri: Uri): PickedFile? {
        val doc = DocumentFile.fromSingleUri(this, uri) ?: return null
        return PickedFile(
            uri = uri,
            name = doc.name ?: "unknown",
            mimeType = doc.type ?: "application/octet-stream",
            size = doc.length().takeIf { it > 0 },
        )
    }

    /**
     * فرمت فایل به‌صورت خوانا برای نمایش:
     * application/pdf → PDF
     * image/jpeg → JPG
     * video/mp4 → MP4
     */
    fun formatFromMime(mimeType: String?, fileName: String): String {
        val mime = mimeType ?: ""
        return when {
            mime == "application/pdf" -> "PDF"
            mime.startsWith("image/") -> mime.substringAfter("/").uppercase().take(4)
            mime.startsWith("video/") -> mime.substringAfter("/").uppercase().take(4)
            mime.startsWith("audio/") -> mime.substringAfter("/").uppercase().take(4)
            mime.startsWith("text/") -> "TXT"
            mime == "application/zip" -> "ZIP"
            mime == "application/json" -> "JSON"
            fileName.contains('.') -> {
                val ext = fileName.substringAfterLast(".").uppercase()
                ext.take(5)
            }
            else -> "FILE"
        }
    }

    fun guessMimeTypeFromName(fileName: String): String {
        val ext = fileName.substringAfterLast(".", "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"
    }
}
