package com.datarecovery.pro

import android.content.Context
import android.os.Environment
import java.io.File

data class RecoverableMediaItem(
    val file: File,
    val sourceBucket: String,
    val sizeBytes: Long,
    val lastModified: Long
)

/**
 * Non-Root Android Internal Media, Trash & Cache Scanner.
 * Scans accessible hidden thumbnail caches, app media caches, and trash folders
 * within Android Scoped Storage / MANAGE_EXTERNAL_STORAGE boundaries.
 */
class InternalMediaScanner(private val context: Context) {

    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "heic")
    private val videoExtensions = setOf("mp4", "mkv", "mov", "3gp")

    fun scanHiddenCachesAndTrash(): List<RecoverableMediaItem> {
        val root = Environment.getExternalStorageDirectory() ?: return emptyList()
        val targetDirs = listOf(
            File(root, "DCIM/.thumbnails") to "Gallery Thumbnails",
            File(root, "Pictures/.thumbnails") to "Pictures Thumbnails",
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses") to "WhatsApp Cache",
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent") to "WhatsApp Sent",
            File(root, "DCIM/.trashed") to "Recently Deleted"
        )

        val results = mutableListOf<RecoverableMediaItem>()
        for ((dir, bucket) in targetDirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            dir.walkTopDown().maxDepth(4).forEach { file ->
                if (file.isFile && file.length() > 1024) {
                    val ext = file.extension.lowercase()
                    if (ext in imageExtensions || ext in videoExtensions || file.name.startsWith(".trashed-")) {
                        results.add(
                            RecoverableMediaItem(
                                file = file,
                                sourceBucket = bucket,
                                sizeBytes = file.length(),
                                lastModified = file.lastModified()
                            )
                        )
                    }
                }
            }
        }
        return results.sortedByDescending { it.lastModified }
    }
}
