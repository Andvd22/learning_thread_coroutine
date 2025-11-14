package com.example.learning_thread_croutine

import java.io.File

/**
 * Data class đại diện cho một file trong storage
 * 
 * @property file File object từ Java IO
 * @property name Tên file
 * @property path Đường dẫn đầy đủ
 * @property size Kích thước file (bytes)
 * @property extension Phần mở rộng của file (pdf, doc, txt, ...)
 * @property lastModified Thời gian sửa đổi cuối cùng (timestamp)
 * @property isDirectory File này có phải là thư mục không
 */
data class FileModel(
    val file: File,
    val name: String = file.name,
    val path: String = file.absolutePath,
    val size: Long = if (file.isDirectory) 0 else file.length(),
    val extension: String = file.extension.lowercase(),
    val lastModified: Long = file.lastModified(),
    val isDirectory: Boolean = file.isDirectory
) {
    /**
     * Lấy icon resource ID dựa trên loại file
     */
    fun getIconResource(): Int {
        return when {
            isDirectory -> android.R.drawable.ic_menu_view // Folder icon
            extension == "pdf" -> android.R.drawable.ic_menu_report_image
            extension in listOf("doc", "docx", "txt") -> android.R.drawable.ic_menu_edit
            extension in listOf("jpg", "jpeg", "png", "gif", "webp") -> android.R.drawable.ic_menu_gallery
            extension in listOf("mp3", "wav", "m4a", "flac") -> android.R.drawable.ic_lock_silent_mode_off
            extension in listOf("mp4", "avi", "mkv", "mov") -> android.R.drawable.ic_menu_camera
            extension in listOf("zip", "rar", "7z") -> android.R.drawable.ic_menu_save
            else -> android.R.drawable.ic_menu_info_details
        }
    }
    
    /**
     * Format kích thước file thành string dễ đọc (KB, MB, GB)
     */
    fun getFormattedSize(): String {
        if (isDirectory) return "Folder"
        
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "${size / 1024} KB"
            size < 1024 * 1024 * 1024 -> "${size / (1024 * 1024)} MB"
            else -> "${size / (1024 * 1024 * 1024)} GB"
        }
    }
    
    /**
     * Format thời gian sửa đổi cuối cùng
     */
    fun getFormattedDate(): String {
        val formatter = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
        return formatter.format(java.util.Date(lastModified))
    }
}

/**
 * Enum class đại diện cho các loại file filter
 */
enum class FileType {
    ALL,        // Tất cả file
    DOCUMENT,   // pdf, doc, docx, txt
    IMAGE,      // jpg, png, gif, webp
    VIDEO,      // mp4, avi, mkv
    AUDIO,      // mp3, wav, m4a
    ARCHIVE;    // zip, rar, 7z
    
    fun getExtensions(): List<String> {
        return when (this) {
            ALL -> emptyList()
            DOCUMENT -> listOf("pdf", "doc", "docx", "txt", "rtf", "odt")
            IMAGE -> listOf("jpg", "jpeg", "png", "gif", "webp", "bmp")
            VIDEO -> listOf("mp4", "avi", "mkv", "mov", "wmv", "flv")
            AUDIO -> listOf("mp3", "wav", "m4a", "flac", "aac", "ogg")
            ARCHIVE -> listOf("zip", "rar", "7z", "tar", "gz")
        }
    }
}

