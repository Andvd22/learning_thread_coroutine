# 🎓 HƯỚNG DẪN CODE TỪ ĐẦU - PHẦN 2

**Tiếp tục từ TUTORIAL.md...**

---

## 🔐 BƯỚC 6: SETUP PERMISSIONS

### Tại sao làm bây giờ?

- Android yêu cầu khai báo permissions trong Manifest
- Cần FileProvider để share files
- Làm trước để tránh crash khi test

### 6.1. Cập nhật `AndroidManifest.xml`

**Vị trí:** `app/src/main/AndroidManifest.xml`

**Thêm permissions VÀO TRƯỚC thẻ `<application>`:**

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- THÊM MỚI: Permissions cho việc đọc file -->
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
        android:maxSdkVersion="32" />
    <uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
    <uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
    <uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
    <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE"
        tools:ignore="ScopedStorage" />

    <application
        android:allowBackup="true"
        ...>
        
        <!-- MainActivity (giữ nguyên) -->
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        
        <!-- THÊM MỚI: FileProvider -->
        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data
                android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/file_paths" />
        </provider>
        
    </application>

</manifest>
```

### 6.2. Tạo `res/xml/file_paths.xml`

**Cách tạo:**
1. Right-click `app/src/main/res/`
2. **New** → **Android Resource Directory**
3. Directory name: `xml`
4. Resource type: `xml`
5. Click **OK**

6. Right-click `res/xml/`
7. **New** → **XML Resource File**
8. File name: `file_paths`
9. Click **OK**

**Code `file_paths.xml`:**

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths xmlns:android="http://schemas.android.com/apk/res/android">
    <external-path
        name="external_files"
        path="." />
    
    <files-path
        name="app_files"
        path="." />
    
    <cache-path
        name="cache"
        path="." />
</paths>
```

### 6.3. Giải thích Permissions

#### **Android 13+ (API 33+)**
```xml
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
```
- Granular permissions (chia nhỏ theo loại media)

#### **Android 10-12 (API 29-32)**
```xml
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
```
- `maxSdkVersion="32"` = chỉ dùng cho API ≤ 32

#### **Android 11+ (Full access)**
```xml
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />
```
- Truy cập toàn bộ storage (file manager apps)

#### **FileProvider**
```xml
<provider android:name="androidx.core.content.FileProvider" ...>
```
- Cho phép share files an toàn với apps khác
- Dùng `content://` URI thay vì `file://`

✅ **Test:** Build project → Không có lỗi → OK!

---

## 🛡️ BƯỚC 7: TẠO PERMISSION HELPER

### Tại sao cần PermissionHelper?

- **Centralize permission logic** - tập trung tất cả code về quyền vào 1 class
- MainActivity gọn gàng hơn
- Dễ test và maintain

### 7.1. Tạo `PermissionHelper.kt`

Right-click package → **New** → **Kotlin Class/File** → Tên: `PermissionHelper`

### 7.2. Code PermissionHelper.kt

```kotlin
package com.example.learning_thread_croutine

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class PermissionHelper(private val activity: Activity) {
    
    private val prefs: SharedPreferences = 
        activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    companion object {
        private const val PREFS_NAME = "file_manager_prefs"
        private const val KEY_PERMISSION_ASKED = "permission_asked"
        private const val KEY_USER_SAID_LATER = "user_said_later"
        
        const val REQUEST_CODE_STORAGE = 100
        const val REQUEST_CODE_MANAGE_STORAGE = 101
        const val REQUEST_CODE_SETTINGS = 102
        
        private fun getRequiredPermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            } else {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
    }
    
    fun hasStoragePermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                return true
            }
        }
        
        val permissions = getRequiredPermissions()
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    fun shouldShowRationale(): Boolean {
        val permissions = getRequiredPermissions()
        return permissions.any { permission ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }
    
    fun isUserSaidLater(): Boolean {
        return prefs.getBoolean(KEY_USER_SAID_LATER, false)
    }
    
    fun setUserSaidLater(value: Boolean) {
        prefs.edit().putBoolean(KEY_USER_SAID_LATER, value).apply()
    }
    
    fun hasAskedPermissionBefore(): Boolean {
        return prefs.getBoolean(KEY_PERMISSION_ASKED, false)
    }
    
    fun markPermissionAsked() {
        prefs.edit().putBoolean(KEY_PERMISSION_ASKED, true).apply()
    }
    
    fun resetFlags() {
        prefs.edit().clear().apply()
    }
    
    fun requestStoragePermission() {
        val permissions = getRequiredPermissions()
        ActivityCompat.requestPermissions(activity, permissions, REQUEST_CODE_STORAGE)
        markPermissionAsked()
    }
    
    fun requestManageStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:${activity.packageName}")
                activity.startActivityForResult(intent, REQUEST_CODE_MANAGE_STORAGE)
                markPermissionAsked()
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                activity.startActivityForResult(intent, REQUEST_CODE_MANAGE_STORAGE)
            }
        } else {
            requestStoragePermission()
        }
    }
    
    fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.parse("package:${activity.packageName}")
        activity.startActivityForResult(intent, REQUEST_CODE_SETTINGS)
    }
    
    fun handlePermissionResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ): Boolean {
        if (requestCode == REQUEST_CODE_STORAGE) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                setUserSaidLater(false)
                return true
            } else {
                return false
            }
        }
        return false
    }
    
    fun handleActivityResult(requestCode: Int): Boolean {
        if (requestCode == REQUEST_CODE_SETTINGS || requestCode == REQUEST_CODE_MANAGE_STORAGE) {
            return hasStoragePermission()
        }
        return false
    }
}
```

### 7.3. Giải thích Code

#### **SharedPreferences**
```kotlin
private val prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
```
- Lưu trữ key-value pairs (persistent)
- Dùng để nhớ: user đã chọn "Để sau" chưa

#### **Permission theo Android version**
```kotlin
private fun getRequiredPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Android 13+: granular permissions
        arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ_MEDIA_AUDIO)
    } else {
        // Android < 13: READ_EXTERNAL_STORAGE
        arrayOf(READ_EXTERNAL_STORAGE)
    }
}
```

#### **Check permission**
```kotlin
fun hasStoragePermission(): Boolean {
    // Check MANAGE_EXTERNAL_STORAGE (Android 11+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        if (Environment.isExternalStorageManager()) {
            return true
        }
    }
    
    // Check runtime permissions
    val permissions = getRequiredPermissions()
    return permissions.all { it == PERMISSION_GRANTED }
}
```

#### **Request permission**
```kotlin
fun requestManageStoragePermission() {
    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
    intent.data = Uri.parse("package:${activity.packageName}")
    activity.startActivityForResult(intent, REQUEST_CODE_MANAGE_STORAGE)
}
```
- Mở Settings để user cấp quyền `MANAGE_EXTERNAL_STORAGE`

✅ **Không cần test riêng, sẽ test khi integrate với MainActivity**

---

## 🔍 BƯỚC 8: TẠO FILE SCANNER

### Tại sao code FileScanner bây giờ?

- Đã có FileModel
- FileScanner độc lập, không phụ thuộc UI
- MainActivity sẽ gọi FileScanner để quét file

### 8.1. Tạo `FileScanner.kt`

Right-click package → **New** → **Kotlin Class/File** → Tên: `FileScanner`

### 8.2. Code FileScanner.kt - PHẦN 1 (Thread)

```kotlin
package com.example.learning_thread_croutine

import android.os.Environment
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File

class FileScanner {
    
    companion object {
        private const val TAG = "FileScanner"
        
        /**
         * ====================================================================
         * CÁCH 1: SỬ DỤNG THREAD TRUYỀN THỐNG (Java style)
         * ====================================================================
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
                    scanDirectoryRecursive(directory, fileType, files, onProgress)
                    
                    val duration = System.currentTimeMillis() - startTime
                    Log.d(TAG, "🧵 [THREAD] Hoàn thành! Tìm thấy ${files.size} files trong ${duration}ms")
                    
                    onComplete(files)
                    
                } catch (e: Exception) {
                    Log.e(TAG, "🧵 [THREAD] Lỗi: ${e.message}", e)
                    onError(e)
                }
            }
            
            thread.start()
            return thread
        }
```

### 8.3. Code FileScanner.kt - PHẦN 2 (Coroutines)

**Thêm tiếp vào FileScanner.kt:**

```kotlin
        /**
         * ====================================================================
         * CÁCH 2: SỬ DỤNG KOTLIN COROUTINES (Modern, Recommended)
         * ====================================================================
         */
        suspend fun scanFilesWithCoroutine(
            directory: File = Environment.getExternalStorageDirectory(),
            fileType: FileType = FileType.ALL,
            onProgress: (FileModel) -> Unit = {}
        ): List<FileModel> = withContext(Dispatchers.IO) {
            
            Log.d(TAG, "🚀 [COROUTINE] Bắt đầu quét file với Coroutine...")
            val startTime = System.currentTimeMillis()
            
            try {
                val files = mutableListOf<FileModel>()
                scanDirectoryRecursive(directory, fileType, files, onProgress)
                
                val duration = System.currentTimeMillis() - startTime
                Log.d(TAG, "🚀 [COROUTINE] Hoàn thành! Tìm thấy ${files.size} files trong ${duration}ms")
                
                files
                
            } catch (e: Exception) {
                Log.e(TAG, "🚀 [COROUTINE] Lỗi: ${e.message}", e)
                throw e
            }
        }
        
        /**
         * DEMO: COROUTINE VỚI ASYNC/AWAIT (Parallel Processing)
         */
        suspend fun scanMultipleFoldersParallel(
            directories: List<File>,
            fileType: FileType = FileType.ALL
        ): List<FileModel> = withContext(Dispatchers.IO) {
            
            Log.d(TAG, "⚡ [PARALLEL] Bắt đầu quét ${directories.size} folders song song...")
            val startTime = System.currentTimeMillis()
            
            val deferredResults = directories.map { directory ->
                async {
                    val files = mutableListOf<FileModel>()
                    scanDirectoryRecursive(directory, fileType, files) {}
                    files
                }
            }
            
            val allFiles = deferredResults.flatMap { it.await() }
            
            val duration = System.currentTimeMillis() - startTime
            Log.d(TAG, "⚡ [PARALLEL] Hoàn thành! Tìm thấy ${allFiles.size} files trong ${duration}ms")
            
            allFiles
        }
```

### 8.4. Code FileScanner.kt - PHẦN 3 (Helper functions)

**Thêm tiếp vào FileScanner.kt:**

```kotlin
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
                            scanDirectoryRecursive(file, fileType, resultList, onProgress)
                        } else {
                            if (matchesFileType(file, fileType)) {
                                val fileModel = FileModel(file)
                                resultList.add(fileModel)
                                onProgress(fileModel)
                            }
                        }
                    } catch (e: SecurityException) {
                        Log.w(TAG, "Không thể đọc: ${file.path}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi khi quét directory ${directory.path}: ${e.message}")
            }
        }
        
        private fun matchesFileType(file: File, fileType: FileType): Boolean {
            if (fileType == FileType.ALL) return true
            
            val extensions = fileType.getExtensions()
            return extensions.any { ext -> 
                file.extension.equals(ext, ignoreCase = true) 
            }
        }
        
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
```

### 8.5. Giải thích Code

#### **suspend function**
```kotlin
suspend fun scanFilesWithCoroutine(): List<FileModel>
```
- `suspend` = function có thể "tạm dừng" và "tiếp tục"
- Chỉ gọi được từ coroutine khác hoặc suspend function khác

#### **withContext(Dispatchers.IO)**
```kotlin
withContext(Dispatchers.IO) {
    // Code trong này chạy trên background thread pool
    val files = scanFiles()
    return files  // Tự động switch về Main thread
}
```
- `Dispatchers.IO` = thread pool cho I/O operations
- Khi return → tự động về thread gọi nó (Main thread)

#### **async/await (Parallel)**
```kotlin
val deferredResults = directories.map { directory ->
    async { scanFolder(directory) }  // Chạy song song
}
val allFiles = deferredResults.flatMap { it.await() }  // Đợi tất cả
```
- `async` = start coroutine, return Deferred (có thể lấy kết quả)
- `await()` = đợi kết quả

#### **Recursive scan**
```kotlin
private fun scanDirectoryRecursive(directory: File, ...) {
    directory.listFiles()?.forEach { file ->
        if (file.isDirectory) {
            scanDirectoryRecursive(file, ...)  // Đệ quy
        } else {
            process(file)
        }
    }
}
```
- Quét đệ quy tất cả subfolder

✅ **Test sẽ làm sau khi integrate với MainActivity**

---

## 🎯 BƯỚC 9: CODE MAINACTIVITY - PHẦN 1 (Setup)

### 9.1. Xóa code cũ trong MainActivity

**Xóa toàn bộ code trong `MainActivity.kt`, chỉ giữ package và imports cơ bản:**

```kotlin
package com.example.learning_thread_croutine

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Sẽ code tiếp ở đây
    }
}
```

### 9.2. Code MainActivity - Setup cơ bản

**Thay toàn bộ MainActivity.kt bằng:**

```kotlin
package com.example.learning_thread_croutine

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import com.example.learning_thread_croutine.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var permissionHelper: PermissionHelper
    private lateinit var fileAdapter: FileAdapter
    
    private var allFiles = listOf<FileModel>()
    private var currentFileType = FileType.ALL
    private var scanJob: Job? = null
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        permissionHelper = PermissionHelper(this)
        setupRecyclerView()
        setupListeners()
        
        checkPermissionAndProceed()
    }
    
    private fun setupRecyclerView() {
        fileAdapter = FileAdapter(
            onItemClick = { file -> handleFileClick(file) },
            onMoreClick = { file -> showFileOptions(file) }
        )
        binding.recyclerView.adapter = fileAdapter
    }
    
    private fun setupListeners() {
        binding.btnGrantPermission.setOnClickListener {
            requestPermission()
        }
        
        binding.btnLater.setOnClickListener {
            permissionHelper.setUserSaidLater(true)
            finish()
        }
        
        binding.fabScan.setOnClickListener {
            if (permissionHelper.hasStoragePermission()) {
                scanFiles()
            } else {
                checkPermissionAndProceed()
            }
        }
        
        binding.etSearch.addTextChangedListener { text ->
            filterFiles(text?.toString() ?: "")
        }
        
        binding.chipAll.setOnClickListener { 
            currentFileType = FileType.ALL
            applyFilter()
        }
        binding.chipDocument.setOnClickListener { 
            currentFileType = FileType.DOCUMENT
            applyFilter()
        }
        binding.chipImage.setOnClickListener { 
            currentFileType = FileType.IMAGE
            applyFilter()
        }
        binding.chipVideo.setOnClickListener { 
            currentFileType = FileType.VIDEO
            applyFilter()
        }
        binding.chipAudio.setOnClickListener { 
            currentFileType = FileType.AUDIO
            applyFilter()
        }
    }
    
    // TO BE CONTINUED...
}
```

**Build project** → Check lỗi → Sẽ có lỗi vì chưa code đủ các methods

**→ TIẾP TỤC PHẦN 3!**

---

**🎓 ĐÃ HOÀN THÀNH:**

✅ Setup Permissions (AndroidManifest + FileProvider)
✅ Tạo PermissionHelper.kt
✅ Tạo FileScanner.kt (Thread + Coroutines)
✅ Code MainActivity - Setup cơ bản

**📋 CÒN LẠI:**

- MainActivity - Phần 2 (Permission logic)
- MainActivity - Phần 3 (Scan & File operations)
- MainActivity - Phần 4 (UI states)
- Test & Debug

**➡️ Tiếp tục PHẦN 3!**

