package com.example.finalproject.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileInputStream

object MediaStoreUtils {
    /**
     * 将现有 MP4 文件复制保存到系统相册（Movies/<subDir>）。
     * 返回插入到 MediaStore 的 Uri，失败返回 null。
     */
    fun saveVideoFileToGallery(
        context: Context,
        srcFile: File,
        displayName: String = "lluvia_output.mp4",
        subDir: String = "FinalProject"
    ): Uri? {
        if (!srcFile.exists() || srcFile.length() <= 0) return null

        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_MOVIES + File.separator + subDir
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val uri = resolver.insert(collection, values) ?: return null

        try {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(srcFile).use { input ->
                    input.copyTo(out)
                }
            } ?: return null
        } catch (_: Throwable) {
            return null
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val finalize = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(uri, finalize, null, null)
        }
        return uri
    }
}



