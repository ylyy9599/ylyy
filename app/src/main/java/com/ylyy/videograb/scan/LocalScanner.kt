package com.ylyy.videograb.scan

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.ylyy.videograb.download.StorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class LocalVideo(
    /** Author / category name, derived from the folder the file lives in. */
    val author: String,
    val title: String,
    val uri: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val platform: String,
)

/**
 * Scans local storage for downloaded videos and groups them by author name.
 * Primary source is the app's own Download/VideoGrab/<platform>/<author>/ tree,
 * plus any extra folder the user picks through SAF.
 */
class LocalScanner(private val context: Context) {

    suspend fun scanBuiltIn(): List<LocalVideo> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) scanViaMediaStore() else scanViaFile()
        }.getOrDefault(emptyList())
    }

    suspend fun scanTree(treeUri: Uri): List<LocalVideo> = withContext(Dispatchers.IO) {
        runCatching {
            val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching emptyList()
            val out = ArrayList<LocalVideo>()
            walk(root, out, platform = "", author = "")
            out
        }.getOrDefault(emptyList())
    }

    private fun scanViaMediaStore(): List<LocalVideo> {
        val out = ArrayList<LocalVideo>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.RELATIVE_PATH,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
        )
        val selection = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("%${StorageHelper.ROOT}/%")
        val cursor = context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            "${MediaStore.Video.Media.DATE_ADDED} DESC",
        ) ?: return out
        cursor.use { c ->
            val idIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val relIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH)
            val sizeIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val durIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            while (c.moveToNext()) {
                val id = c.getLong(idIdx)
                val name = c.getString(nameIdx) ?: continue
                val rel = c.getString(relIdx).orEmpty()
                val uri = Uri.withAppendedPath(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id.toString()
                )
                val segments = rel.trim('/').split('/')
                val rootIdx = segments.indexOf(StorageHelper.ROOT)
                val platform = segments.getOrNull(rootIdx + 1).orEmpty()
                val author = segments.getOrNull(rootIdx + 2).orEmpty()
                out.add(
                    LocalVideo(
                        author = author.ifBlank { "未分类" },
                        title = name,
                        uri = uri.toString(),
                        sizeBytes = c.getLong(sizeIdx),
                        durationMs = c.getLong(durIdx),
                        platform = platform.ifBlank { "本地" },
                    )
                )
            }
        }
        return out
    }

    @Suppress("DEPRECATION")
    private fun scanViaFile(): List<LocalVideo> {
        val out = ArrayList<LocalVideo>()
        val base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val root = File(base, StorageHelper.ROOT)
        if (!root.exists()) return out
        root.listFiles()?.forEach { platformDir ->
            if (!platformDir.isDirectory) return@forEach
            platformDir.listFiles()?.forEach { authorDir ->
                if (!authorDir.isDirectory) return@forEach
                authorDir.listFiles()?.forEach { file ->
                    if (file.isFile && isVideo(file.name)) {
                        out.add(
                            LocalVideo(
                                author = authorDir.name.ifBlank { "未分类" },
                                title = file.name,
                                uri = Uri.fromFile(file).toString(),
                                sizeBytes = file.length(),
                                durationMs = 0L,
                                platform = platformDir.name.ifBlank { "本地" },
                            )
                        )
                    }
                }
            }
        }
        return out
    }

    private fun walk(node: DocumentFile, out: MutableList<LocalVideo>, platform: String, author: String) {
        for (child in node.listFiles()) {
            val name = child.name.orEmpty()
            when {
                child.isDirectory -> {
                    when {
                        platform.isEmpty() -> walk(child, out, platform = name, author = "")
                        author.isEmpty() -> walk(child, out, platform = platform, author = name)
                        else -> walk(child, out, platform = platform, author = author)
                    }
                }
                child.isFile && isVideo(name) -> out.add(
                    LocalVideo(
                        author = author.ifBlank { "未分类" },
                        title = name,
                        uri = child.uri.toString(),
                        sizeBytes = child.length(),
                        durationMs = 0L,
                        platform = platform.ifBlank { "本地" },
                    )
                )
            }
        }
    }

    private fun isVideo(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp4", "mkv", "mov", "avi", "webm", "flv", "ts", "m4v", "3gp", "wmv")
    }
}
