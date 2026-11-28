package com.datarecovery.pro

import android.content.Context
import android.os.Environment
import java.io.File

enum class MediaCategory(val label: String) {
    PHOTO("Photos"),
    VIDEO("Videos"),
    DOCUMENT("Documents"),
    AUDIO("Audio")
}

data class RecoverableMediaItem(
    val file: File,
    val category: MediaCategory,
    val sourceBucket: String,
    val sizeBytes: Long,
    val lastModified: Long
)

/**
 * Non-Root Android Internal Media, Cache, Trash & Documents Scanner.
 * Scans accessible hidden thumbnail caches, recently deleted (.trashed),
 * WhatsApp/Telegram media & docs, and common user folders for Photos, Videos,
 * Documents (PDF/Office/ZIP), and Audio files.
 */
class InternalMediaScanner(private val context: Context) {

    private val photoExts = setOf("jpg", "jpeg", "png", "webp", "heic", "bmp", "gif")
    private val videoExts = setOf("mp4", "mkv", "mov", "3gp", "avi", "webm")
    private val docExts = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "zip", "rar", "apk")
    private val audioExts = setOf("mp3", "m4a", "wav", "ogg", "aac", "opus")

    fun scanAllRecoverableFiles(maxFiles: Int = 5000): List<RecoverableMediaItem> {
        val root = Environment.getExternalStorageDirectory() ?: return emptyList()
        val targetDirs = listOf(
            File(root, "DCIM/.thumbnails") to "Gallery Thumbnails",
            File(root, "Pictures/.thumbnails") to "Pictures Thumbnails",
            File(root, "DCIM/.trashed") to "Recently Deleted",
            File(root, "Pictures/.trashed") to "Pictures Trash",
            File(root, "Movies/.thumbnails") to "Video Thumbnails",
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses") to "WhatsApp Cache",
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/Sent") to "WhatsApp Sent Photos",
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent") to "WhatsApp Sent Videos",
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents") to "WhatsApp Documents",
            File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio") to "WhatsApp Audio",
            File(root, "WhatsApp/Media") to "Legacy WhatsApp Media",
            File(root, "Download") to "Downloads",
            File(root, "Documents") to "Documents",
            File(root, "Movies") to "Videos",
            File(root, "Music") to "Audio",
            File(root, "Recordings") to "Recordings"
        )

        val seenPaths = HashSet<String>()
        val results = mutableListOf<RecoverableMediaItem>()

        for ((dir, bucket) in targetDirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            dir.walkTopDown().maxDepth(4).forEach { file ->
                if (results.size >= maxFiles) return@forEach
                if (!file.isFile || file.length() < 1024) return@forEach
                if (!seenPaths.add(file.absolutePath)) return@forEach

                val category = detectCategory(file) ?: return@forEach
                results.add(
                    RecoverableMediaItem(
                        file = file,
                        category = category,
                        sourceBucket = bucket,
                        sizeBytes = file.length(),
                        lastModified = file.lastModified()
                    )
                )
            }
        }
        return results.sortedByDescending { it.lastModified }
    }

    private fun detectCategory(file: File): MediaCategory? {
        val nameLower = file.name.lowercase()
        val ext = file.extension.lowercase()
        return when {
            ext in photoExts -> MediaCategory.PHOTO
            ext in videoExts -> MediaCategory.VIDEO
            ext in docExts -> MediaCategory.DOCUMENT
            ext in audioExts -> MediaCategory.AUDIO
            nameLower.startsWith(".trashed-") && (nameLower.contains(".jpg") || nameLower.contains(".png")) -> MediaCategory.PHOTO
            nameLower.startsWith(".trashed-") && nameLower.contains(".mp4") -> MediaCategory.VIDEO
            else -> null
        }
    }

    /**
     * Copies a recoverable item safely into Downloads/DataRecoveryPro_Recovered/<Category>/
     */
    fun recoverItemToDownloads(item: RecoverableMediaItem): File? {
        return try {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val outDir = File(downloads, "DataRecoveryPro_Recovered/${item.category.label}")
            if (!outDir.exists()) outDir.mkdirs()

            val cleanName = item.file.name.removePrefix(".trashed-").replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(outDir, cleanName)
            item.file.copyTo(destFile, overwrite = true)
            destFile
        } catch (_: Exception) {
            null
        }
    }
}