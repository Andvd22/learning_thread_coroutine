package com.example.learning_thread_croutine

import android.os.Environment
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Helper class để quét file trong storage
 * 
 * Demo 2 cách:
 * 1. Traditional Thread (Java style) - KHÔNG nên dùng trong project thực tế
 * 2. Kotlin Coroutines (Modern, Recommended) - NÊN dùng
 */
class FileScanner {
    
    companion object {
        private const val TAG = "FileScanner"
        
        /**
         * ====================================================================
         * CÁCH 1: SỬ DỤNG THREAD TRUYỀN THỐNG (Java style)
         * ====================================================================
         * 
         * Nhược điểm:
         * - Phải tự quản lý lifecycle của thread
         * - Phải dùng runOnUiThread để update UI
         * - Khó cancel/pause
         * - Dễ memory leak nếu không cẩn thận
         * - Code dài dòng, khó đọc
         * 
         * KHÔNG NÊN DÙNG trong production code!
         * Chỉ để học và so sánh với Coroutines
         */
        fun scanFilesWithThread(
            directory: File = Environment.getExternalStorageDirectory(),
            fileType: FileType = FileType.ALL,
            onProgress: (FileModel) -> Unit,
            onComplete: (List<FileModel>) -> Unit,
            onError: (Exception) -> Unit
        ): Thread {
            
            Log.d(TAG, "🧵 [THREAD] Bắt đầu quét file với Thread...")
            val startTime = System.currentTimeMillis()
            
            val thread = Thread {
                try {
                    val files = mutableListOf<FileModel>()
                    
                    // Quét file trong directory
                    scanDirectoryRecursive(directory, fileType, files, onProgress)
                    
                    val duration = System.currentTimeMillis() - startTime
                    Log.d(TAG, "🧵 [THREAD] Hoàn thành! Tìm thấy ${files.size} files trong ${duration}ms")
                    
                    // PHẢI dùng runOnUiThread để update UI
                    // Đây là vấn đề lớn: phải có reference đến Activity!
                    onComplete(files)
                    
                } catch (e: Exception) {
                    Log.e(TAG, "🧵 [THREAD] Lỗi: ${e.message}", e)
                    onError(e)
                }
            }
            
            thread.start()
            return thread // Return để có thể cancel nếu cần
        }
        
        /**
         * ====================================================================
         * CÁCH 2: SỬ DỤNG KOTLIN COROUTINES (Modern, Recommended)
         * ====================================================================
         * 
         * Ưu điểm:
         * ✅ Code ngắn gọn, dễ đọc (sequential code)
         * ✅ Tự động switch context (IO <-> Main)
         * ✅ Dễ dàng cancel/pause
         * ✅ An toàn với lifecycle (dùng lifecycleScope)
         * ✅ Không memory leak
         * ✅ Có thể dùng try-catch như code bình thường
         * ✅ Hỗ trợ async/await pattern
         * 
         * NÊN DÙNG trong production code!
         */
        suspend fun scanFilesWithCoroutine(
            directory: File = Environment.getExternalStorageDirectory(),
            fileType: FileType = FileType.ALL,
            onProgress: (FileModel) -> Unit = {}
        ): List<FileModel> = withContext(Dispatchers.IO) {
            // withContext(Dispatchers.IO) = chạy trên background thread pool
            // Khi return, tự động switch về Main thread
            
            Log.d(TAG, "🚀 [COROUTINE] Bắt đầu quét file với Coroutine...")
            val startTime = System.currentTimeMillis()
            
            try {
                val files = mutableListOf<FileModel>()
                
                // Quét file trong directory
                scanDirectoryRecursive(directory, fileType, files, onProgress)
                
                val duration = System.currentTimeMillis() - startTime
                Log.d(TAG, "🚀 [COROUTINE] Hoàn thành! Tìm thấy ${files.size} files trong ${duration}ms")
                
                // Tự động return về Main thread, không cần runOnUiThread!
                files
                
            } catch (e: Exception) {
                Log.e(TAG, "🚀 [COROUTINE] Lỗi: ${e.message}", e)
                throw e // Có thể throw exception như bình thường
            }
        }
        
        /**
         * ====================================================================
         * DEMO: COROUTINE VỚI ASYNC/AWAIT (Parallel Processing)
         * ====================================================================
         * 
         * Quét nhiều folder song song (parallel)
         * Ví dụ: Quét Downloads, Documents, Pictures cùng lúc
         */
        suspend fun scanMultipleFoldersParallel(
            directories: List<File>,
            fileType: FileType = FileType.ALL
        ): List<FileModel> = withContext(Dispatchers.IO) {
            
            Log.d(TAG, "⚡ [PARALLEL] Bắt đầu quét ${directories.size} folders song song...")
            val startTime = System.currentTimeMillis()
            
            // Dùng async để chạy song song nhiều coroutines
            val deferredResults = directories.map { directory ->
                async {
                    val files = mutableListOf<FileModel>()
                    scanDirectoryRecursive(directory, fileType, files) {}
                    files
                }
            }
            
            // await() để đợi tất cả kết quả
            val allFiles = deferredResults.flatMap { it.await() }
            
            val duration = System.currentTimeMillis() - startTime
            Log.d(TAG, "⚡ [PARALLEL] Hoàn thành! Tìm thấy ${allFiles.size} files trong ${duration}ms")
            
            allFiles
        }
        
        /**
         * Helper function: Quét directory đệ quy
         */
        private fun scanDirectoryRecursive(
            directory: File,
            fileType: FileType,
            resultList: MutableList<FileModel>,
            onProgress: (FileModel) -> Unit
        ) {
            if (!directory.exists() || !directory.canRead()) {
                return
            }
            
            try {
                directory.listFiles()?.forEach { file ->
                    try {
                        if (file.isDirectory) {
                            // Đệ quy quét subfolder
                            scanDirectoryRecursive(file, fileType, resultList, onProgress)
                        } else {
                            // Check file có match với filter không
                            if (matchesFileType(file, fileType)) {
                                val fileModel = FileModel(file)
                                resultList.add(fileModel)
                                onProgress(fileModel)
                            }
                        }
                    } catch (e: SecurityException) {
                        // Bỏ qua file không có quyền truy cập
                        Log.w(TAG, "Không thể đọc: ${file.path}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi khi quét directory ${directory.path}: ${e.message}")
            }
        }
        
        /**
         * Check xem file có match với FileType filter không
         */
        private fun matchesFileType(file: File, fileType: FileType): Boolean {
            if (fileType == FileType.ALL) return true
            
            val extensions = fileType.getExtensions()
            return extensions.any { ext -> 
                file.extension.equals(ext, ignoreCase = true) 
            }
        }
        
        /**
         * Lấy danh sách các folder phổ biến để quét
         */
        fun getCommonDirectories(): List<File> {
            val externalStorage = Environment.getExternalStorageDirectory()
            
            return listOfNotNull(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
                externalStorage
            ).filter { it.exists() && it.canRead() }
        }
        
        /**
         * Quick scan - chỉ quét 1 level (không đệ quy)
         * Dùng để preview nhanh
         */
        suspend fun quickScan(directory: File): List<FileModel> = withContext(Dispatchers.IO) {
            val files = mutableListOf<FileModel>()
            
            directory.listFiles()?.forEach { file ->
                try {
                    files.add(FileModel(file))
                } catch (e: Exception) {
                    // Ignore
                }
            }
            
            files.sortedByDescending { it.lastModified }
        }
    }
}

