package com.example.execute.ui.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/**
 * Download destination that works from Android 8 (API 26) through current Android.
 * Android 10+ uses the public Downloads MediaStore collection. Android 8/9 use an
 * app-specific Downloads folder exposed through the existing FileProvider, avoiding
 * legacy broad-storage permissions and scoped-storage restrictions.
 */
object DownloadStorage {

    fun createPending(context: Context, fileName: String, mimeType: String): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Api29.createPending(context, fileName, mimeType)
        } else {
            createLegacyProviderUri(context, fileName)
        }
    }

    fun openOutputStream(context: Context, uri: Uri) =
        context.contentResolver.openOutputStream(uri, "w")

    fun publish(context: Context, uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uri.authority == "media") {
            Api29.publish(context, uri)
        }
    }

    fun delete(context: Context, uri: Uri) {
        context.contentResolver.delete(uri, null, null)
    }

    private fun createLegacyProviderUri(context: Context, requestedName: String): Uri {
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, Environment.DIRECTORY_DOWNLOADS)
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Unable to create app Downloads directory")
        }

        val name = File(requestedName).name
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "download.bin" }
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val extension = if (dot > 0) name.substring(dot) else ""
        var candidate = File(directory, name)
        var suffix = 1
        while (candidate.exists()) {
            candidate = File(directory, "$base ($suffix)$extension")
            suffix++
        }
        if (!candidate.createNewFile()) {
            throw IOException("Unable to create download file")
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            candidate,
        )
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private object Api29 {
        fun createPending(context: Context, fileName: String, mimeType: String): Uri {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            return context.contentResolver.insert(
                MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values,
            ) ?: throw IOException("Failed to create download")
        }

        fun publish(context: Context, uri: Uri) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            if (context.contentResolver.update(uri, values, null, null) != 1) {
                throw IOException("Failed to publish download")
            }
        }
    }
}
