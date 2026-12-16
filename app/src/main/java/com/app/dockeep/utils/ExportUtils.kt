package com.app.dockeep.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.app.dockeep.data.repository.PasswordRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object ExportUtils {

    fun exportPasswordsCsv(items: List<PasswordRepository.PasswordItem>): String {
        val sb = StringBuilder()
        sb.append("siteName,username,password,url,notes\n")
        items.forEach { item ->
            val d = item.data
            sb.append(csvEscape(d.siteName)).append(',')
            sb.append(csvEscape(d.username)).append(',')
            sb.append(csvEscape(d.password)).append(',')
            sb.append(csvEscape(d.url)).append(',')
            sb.append(csvEscape(d.notes)).append('\n')
        }
        return sb.toString()
    }

    fun exportPasswordsJson(items: List<PasswordRepository.PasswordItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            val d = item.data
            array.put(JSONObject().apply {
                put("siteName", d.siteName)
                put("username", d.username)
                put("password", d.password)
                put("url", d.url)
                put("notes", d.notes)
            })
        }
        return JSONObject().put("passwords", array).toString(2)
    }

    fun exportPasswordsEncryptedJson(
        items: List<PasswordRepository.PasswordItem>,
        password: String
    ): String {
        val json = exportPasswordsJson(items)
        val salt = CryptoManager.generateSalt()
        val key = CryptoManager.deriveKey(password, salt)
        val encrypted = CryptoManager.encrypt(json, key)
        return JSONObject().apply {
            put("encrypted", true)
            put("salt", android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP))
            put("data", encrypted)
        }.toString(2)
    }

    fun shareText(context: Context, text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun csvEscape(s: String): String =
        if (s.contains(',') || s.contains('"') || s.contains('\n'))
            "\"${s.replace("\"", "\"\"")}\""
        else s
}
