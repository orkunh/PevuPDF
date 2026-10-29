package com.pevuPDF.data

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.*
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

/** Only shared storage is indexed. Private application directories are never traversed. */
object DevicePdfLibrary {
    fun hasAccess(context: Context): Boolean = if (Build.VERSION.SDK_INT >= 30)
        Environment.isExternalStorageManager() else ContextCompat.checkSelfPermission(context,
            Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    fun roots(context: Context): List<File> = if (Build.VERSION.SDK_INT >= 30)
        context.getSystemService(StorageManager::class.java).storageVolumes.mapNotNull { it.directory }
    else listOf(Environment.getExternalStorageDirectory())

    fun allowed(relative: String): Boolean {
        val parts = relative.replace('\\', '/').split('/')
        return parts.none { it == ".." || it == "." } &&
            !(parts.size >= 2 && parts[0].equals("Android", true) &&
                (parts[1].equals("data", true) || parts[1].equals("obb", true)))
    }

    fun uri(context: Context, root: File, file: File): Uri = Uri.Builder().scheme("content")
        .authority(context.packageName + ".devicepdfs").appendPath(root.canonicalPath)
        .appendPath(file.relativeTo(root).invariantSeparatorsPath).build()

    suspend fun scan(context: Context): List<RecentFile> {
        if (!hasAccess(context)) return emptyList()
        val found = mutableListOf<RecentFile>()
        val visited = hashSetOf<String>()
        for (root in roots(context)) {
            val base = root.canonicalFile
            val queue = java.util.ArrayDeque<File>().apply { add(base) }
            while (queue.isNotEmpty()) {
                currentCoroutineContext().ensureActive()
                val dir = queue.removeFirst()
                val canonical = try { dir.canonicalFile } catch (_: Exception) { continue }
                if (!canonical.toPath().startsWith(base.toPath()) || !visited.add(canonical.path)) continue
                if (!allowed(canonical.relativeTo(base).invariantSeparatorsPath)) continue
                val children = try { canonical.listFiles() } catch (_: SecurityException) { null }
                children?.forEach { file ->
                    if (file.isDirectory) queue.add(file)
                    else if (file.extension.equals("pdf", true) && file.canRead()) {
                        val real = file.canonicalFile
                        if (real.toPath().startsWith(base.toPath()) && allowed(real.relativeTo(base).invariantSeparatorsPath))
                            found += RecentFile(uri(context, base, real).toString(), real.name, real.length(), 0, modifiedAt = real.lastModified())
                    }
                }
            }
        }
        return found.distinctBy { it.uri }.sortedByDescending { it.displayDate }
    }
}

/** Read-only, exact-URI grants. Paths are checked against mounted shared volumes on every request. */
class DevicePdfProvider : ContentProvider() {
    override fun onCreate() = true
    private fun resolve(uri: Uri): File {
        val ctx = requireNotNull(context)
        if (!DevicePdfLibrary.hasAccess(ctx)) throw SecurityException("Storage access revoked")
        val segments = uri.pathSegments
        require(segments.size == 2 && DevicePdfLibrary.allowed(segments[1]))
        val root = DevicePdfLibrary.roots(ctx).firstOrNull { it.canonicalPath == segments[0] }?.canonicalFile
            ?: throw SecurityException("Unknown volume")
        val file = File(root, segments[1]).canonicalFile
        require(file.toPath().startsWith(root.toPath()) && file.isFile && file.extension.equals("pdf", true))
        require(DevicePdfLibrary.allowed(file.relativeTo(root).invariantSeparatorsPath))
        return file
    }
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor {
        val file = resolve(uri)
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return MatrixCursor(columns).apply { addRow(columns.map { when (it) {
            OpenableColumns.DISPLAY_NAME -> file.name
            OpenableColumns.SIZE -> file.length()
            else -> null
        } }) }
    }
    override fun getType(uri: Uri) = "application/pdf"
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        require(mode == "r")
        return ParcelFileDescriptor.open(resolve(uri), ParcelFileDescriptor.MODE_READ_ONLY)
    }
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int = throw UnsupportedOperationException()
}
