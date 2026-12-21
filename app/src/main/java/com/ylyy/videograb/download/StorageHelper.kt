package com.ylyy.videograb.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.ylyy.videograb.model.Platform
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

/** Handles writing downloaded videos into the public Download folder (grouped by author). */
object StorageHelper {
    const val ROOT = "VideoGrab"

    fun sanitize(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]"), "_").trim()
        return cleaned.take(60).ifBlank { "untitled" }
    }

    fun relativeDir(platform: Platform, authorName: String): String =
        "${Environment.DIRECTORY_DOWNLOADS}/$ROOT/${platform.label}/${sanitize(authorName)}"

    data class Target(val uri: Uri, val stream: OutputStream, val displayPath: String)

    fun createVideoFile(
        context: Context,
        platform: Platform,
        authorName: String,
        fileName: String,
    ): Target? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relDir = relativeDir(platform, authorName)
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "$relDir/")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return null
            val stream = resolver.openOutputStream(uri) ?: return null
            Target(uri, stream, "$relDir/$fileName")
        } else {
            @Suppress("DEPRECATION")
            val base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val dir = File(base, "$ROOT/${platform.label}/${sanitize(authorName)}")
            if (!dir.exists() && !dir.mkdirs()) return null
            val file = File(dir, fileName)
            Target(Uri.fromFile(file), FileOutputStream(file), file.absolutePath)
        }
    }

    fun finish(context: Context, uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            runCatching { context.contentResolver.update(uri, values, null, null) }
        }
    }

    /**
     * Turns a stored display path (e.g. "Download/VideoGrab/bilibili/作者/title.mp4")
     * into a URI the player can open. Returns null when the file can't be located.
     */
    fun playableUri(context: Context, displayPath: String): String? {
        if (displayPath.isBlank()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val dir = displayPath.substringBeforeLast('/', "").let { if (it.isBlank()) "" else "$it/" }
            val name = displayPath.substringAfterLast('/')
            val selection = "${MediaStore.Video.Media.RELATIVE_PATH} = ? AND ${MediaStore.Video.Media.DISPLAY_NAME} = ?"
            runCatching {
                context.contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Video.Media._ID),
                    selection,
                    arrayOf(dir, name),
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(0)
                        val uri = Uri.withAppendedPath(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id.toString()
                        )
                        return uri.toString()
                    }
                }
            }
            return null
        } else {
            val file = File(displayPath)
            if (!file.exists()) {
                val fallback = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    displayPath.substringAfter("${Environment.DIRECTORY_DOWNLOADS}/", displayPath),
                )
                return if (fallback.exists()) Uri.fromFile(fallback).toString() else null
            }
            return Uri.fromFile(file).toString()
        }
    }
}
