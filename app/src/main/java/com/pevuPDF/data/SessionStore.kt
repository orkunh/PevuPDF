package com.pevuPDF.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class RecoverableSession(val file: File, val name: String, val page: Int, val modified: Boolean)

/** A committed manifest always references a complete private PDF snapshot. No passwords are stored. */
class SessionStore(context: Context) {
    private val directory = File(context.filesDir, "session").apply { mkdirs() }
    private val manifest = AtomicFile(File(directory, "session.json"))
    private val lock = Any()

    private fun readJson(): JSONObject? = try { JSONObject(String(manifest.readFully(), Charsets.UTF_8)) } catch (_: Exception) { null }

    suspend fun load(): RecoverableSession? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val json = readJson() ?: return@synchronized null
            val name = json.optString("file")
            if (!Regex("[a-f0-9-]+\\.pdf").matches(name)) return@synchronized null
            val file = File(directory, name)
            if (!file.isFile || file.length() == 0L) null else RecoverableSession(file, json.getString("name"), json.optInt("page"), json.optBoolean("modified"))
        }
    }

    private fun write(json: JSONObject) {
        val stream = manifest.startWrite()
        try {
            stream.write(json.toString().toByteArray(Charsets.UTF_8))
            manifest.finishWrite(stream)
        } catch (error: Throwable) { manifest.failWrite(stream); throw error }
    }

    suspend fun save(source: File, name: String, page: Int, modified: Boolean) = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val old = readJson()
            val oldFile = old?.optString("file")?.let { File(directory, it) }
            val target = if (old?.optString("source") == source.name && oldFile?.isFile == true) oldFile
                else File(directory, "${UUID.randomUUID()}.pdf").also {
                    try { source.inputStream().use { input -> it.outputStream().use { output -> input.copyTo(output); output.fd.sync() } } }
                    catch (error: Throwable) { it.delete(); throw error }
                }
            try {
                write(JSONObject().put("file", target.name).put("source", source.name).put("name", name)
                    .put("page", page).put("modified", modified))
            } catch (error: Throwable) { if (target != oldFile) target.delete(); throw error }
            directory.listFiles()?.filter { it.extension == "pdf" && it != target }?.forEach { it.delete() }
        }
    }

    suspend fun updatePage(source: File, page: Int) = withContext(Dispatchers.IO) {
        synchronized(lock) { readJson()?.takeIf { it.optString("source") == source.name }?.let { write(it.put("page", page)) } }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        synchronized(lock) { manifest.delete(); directory.listFiles()?.filter { it.extension == "pdf" }?.forEach { it.delete() }; Unit }
    }
}
