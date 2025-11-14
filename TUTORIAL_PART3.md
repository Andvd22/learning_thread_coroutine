# 🎓 HƯỚNG DẪN CODE TỪ ĐẦU - PHẦN 3 (CUỐI)

**Tiếp tục từ TUTORIAL_PART2.md...**

---

## 🎯 BƯỚC 9: CODE MAINACTIVITY - PHẦN 2 (Permission Logic)

### 9.1. Thêm Permission methods vào MainActivity

**Thêm vào cuối class MainActivity (sau `setupListeners()`):**

```kotlin
    private fun checkPermissionAndProceed() {
        when {
            permissionHelper.hasStoragePermission() -> {
                showMainUI()
                scanFiles()
            }
            permissionHelper.isUserSaidLater() -> {
                showPermissionUI()
            }
            else -> {
                showPermissionUI()
            }
        }
    }
    
    private fun requestPermission() {
        when {
            permissionHelper.shouldShowRationale() -> {
                showRationaleDialog()
            }
            else -> {
                permissionHelper.requestManageStoragePermission()
            }
        }
    }
    
    private fun showRationaleDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.permission_required)
            .setMessage(R.string.permission_denied_forever)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                permissionHelper.openAppSettings()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
```

---

## 🔍 BƯỚC 10: CODE MAINACTIVITY - PHẦN 3 (Scan & Filter)

### 10.1. Thêm Scan methods

**Thêm tiếp vào MainActivity:**

```kotlin
    private fun scanFiles() {
        if (!permissionHelper.hasStoragePermission()) {
            showPermissionUI()
            Toast.makeText(this, "Cần cấp quyền để quét file", Toast.LENGTH_SHORT).show()
            return
        }
        
        scanJob?.cancel()
        showLoadingState()
        
        scanWithCoroutines()
    }
    
    private fun scanWithCoroutines() {
        Log.d(TAG, "🚀 Bắt đầu quét file với COROUTINES")
        
        scanJob = lifecycleScope.launch {
            try {
                val files = FileScanner.scanFilesWithCoroutine(
                    fileType = currentFileType,
                    onProgress = { file ->
                        // Optional: Update UI theo real-time
                    }
                )
                
                onScanComplete(files)
                
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi khi quét file: ${e.message}", e)
                showError("Lỗi: ${e.message}")
            }
        }
    }
    
    private fun onScanComplete(files: List<FileModel>) {
        allFiles = files
        fileAdapter.submitList(files)
        
        if (files.isEmpty()) {
            showEmptyState()
        } else {
            showMainUI()
            Toast.makeText(this, getString(R.string.files_found, files.size), Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun filterFiles(query: String) {
        val filtered = if (query.isEmpty()) {
            allFiles
        } else {
            allFiles.filter { file ->
                file.name.contains(query, ignoreCase = true)
            }
        }
        
        fileAdapter.submitList(filtered)
        
        if (filtered.isEmpty()) {
            showEmptyState()
        } else {
            showMainUI()
        }
    }
    
    private fun applyFilter() {
        if (!permissionHelper.hasStoragePermission()) {
            Toast.makeText(this, "Vui lòng cấp quyền trước khi lọc file!", Toast.LENGTH_SHORT).show()
            return
        }
        
        showLoadingState()
        scanFiles()
    }
```

---

## 📁 BƯỚC 11: CODE MAINACTIVITY - PHẦN 4 (File Operations)

### 11.1. Thêm File operations methods

**Thêm tiếp vào MainActivity:**

```kotlin
    private fun handleFileClick(file: FileModel) {
        if (file.isDirectory) {
            Toast.makeText(this, "Đây là folder: ${file.name}", Toast.LENGTH_SHORT).show()
        } else {
            openFile(file)
        }
    }
    
    private fun showFileOptions(file: FileModel) {
        val options = arrayOf(
            getString(R.string.open),
            getString(R.string.share),
            getString(R.string.details),
            getString(R.string.delete)
        )
        
        AlertDialog.Builder(this)
            .setTitle(file.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openFile(file)
                    1 -> shareFile(file)
                    2 -> showFileDetails(file)
                    3 -> confirmDeleteFile(file)
                }
            }
            .show()
    }
    
    private fun openFile(file: FileModel) {
        try {
            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file.file
            )
            
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(file))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            startActivity(intent)
            
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app_to_open, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun shareFile(file: FileModel) {
        try {
            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file.file
            )
            
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = getMimeType(file)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            startActivity(Intent.createChooser(intent, getString(R.string.share)))
            
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showFileDetails(file: FileModel) {
        val message = buildString {
            append("${getString(R.string.name)} ${file.name}\n\n")
            append("${getString(R.string.path)} ${file.path}\n\n")
            append("${getString(R.string.size)} ${file.getFormattedSize()}\n\n")
            append("${getString(R.string.type)} ${file.extension}\n\n")
            append("${getString(R.string.last_modified)} ${file.getFormattedDate()}")
        }
        
        AlertDialog.Builder(this)
            .setTitle(R.string.file_details)
            .setMessage(message)
            .setPositiveButton(R.string.open) { _, _ -> openFile(file) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
    
    private fun confirmDeleteFile(file: FileModel) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_file)
            .setMessage(getString(R.string.delete_file_message))
            .setPositiveButton(R.string.delete) { _, _ ->
                deleteFile(file)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
    
    private fun deleteFile(file: FileModel) {
        try {
            if (file.file.delete()) {
                allFiles = allFiles.filter { it.path != file.path }
                fileAdapter.submitList(allFiles)
                
                Snackbar.make(binding.root, R.string.file_deleted, Snackbar.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.file_delete_error, Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun getMimeType(file: FileModel): String {
        return when (file.extension) {
            "pdf" -> "application/pdf"
            "doc", "docx" -> "application/msword"
            "txt" -> "text/plain"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            else -> "*/*"
        }
    }
```

---

## 🎨 BƯỚC 12: CODE MAINACTIVITY - PHẦN 5 (UI States)

### 12.1. Thêm UI State methods

**Thêm tiếp vào MainActivity:**

```kotlin
    private fun showPermissionUI() {
        binding.permissionLayout.visibility = View.VISIBLE
        binding.recyclerView.visibility = View.GONE
        binding.emptyStateLayout.visibility = View.GONE
        binding.loadingLayout.visibility = View.GONE
        binding.fabScan.hide()
    }
    
    private fun showMainUI() {
        binding.permissionLayout.visibility = View.GONE
        binding.recyclerView.visibility = View.VISIBLE
        binding.emptyStateLayout.visibility = View.GONE
        binding.loadingLayout.visibility = View.GONE
        binding.fabScan.show()
    }
    
    private fun showEmptyState() {
        binding.permissionLayout.visibility = View.GONE
        binding.recyclerView.visibility = View.GONE
        binding.emptyStateLayout.visibility = View.VISIBLE
        binding.loadingLayout.visibility = View.GONE
        binding.fabScan.show()
    }
    
    private fun showLoadingState() {
        binding.permissionLayout.visibility = View.GONE
        binding.recyclerView.visibility = View.GONE
        binding.emptyStateLayout.visibility = View.GONE
        binding.loadingLayout.visibility = View.VISIBLE
        binding.fabScan.hide()
    }
    
    private fun showError(message: String) {
        showEmptyState()
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
```

---

## 🔄 BƯỚC 13: CODE MAINACTIVITY - PHẦN 6 (Lifecycle)

### 13.1. Thêm Lifecycle callbacks

**Thêm tiếp vào MainActivity (CUỐI CÙNG):**

```kotlin
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        val granted = permissionHelper.handlePermissionResult(requestCode, permissions, grantResults)
        
        if (granted) {
            checkPermissionAndProceed()
        } else {
            if (permissionHelper.shouldShowRationale()) {
                showPermissionUI()
            } else {
                showRationaleDialog()
            }
        }
    }
    
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        val hasPermission = permissionHelper.handleActivityResult(requestCode)
        
        if (hasPermission) {
            checkPermissionAndProceed()
        } else {
            showPermissionUI()
        }
    }
    
    override fun onResume() {
        super.onResume()
        if (permissionHelper.hasStoragePermission() && allFiles.isEmpty()) {
            checkPermissionAndProceed()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        scanJob?.cancel()
    }
}
```

### 13.2. ĐÃ XONG MAINACTIVITY!

✅ MainActivity.kt đã hoàn thiện với **586 lines code**!

**Build project** (`Ctrl + F9`) → Không có lỗi → OK!

---

## 🧪 BƯỚC 14: TEST & DEBUG

### 14.1. Test trên Emulator

**Setup Emulator:**
1. Tools → Device Manager
2. Tạo **Pixel 5** với **API 33** (Android 13)
3. Start emulator

**Run app:**
1. Click **Run** (Shift + F10)
2. Chọn emulator
3. Đợi app cài đặt

### 14.2. Test Flow - Permission

**Lần đầu chạy:**
1. ✅ App hiển thị Permission UI
2. ✅ Click "Cấp quyền"
3. ✅ Chuyển đến Settings
4. ✅ Enable "All files access"
5. ✅ Back về app
6. ✅ App tự động scan files

**Test "Để sau":**
1. Click "Để sau"
2. App đóng
3. Mở lại app
4. ✅ Hiện lại Permission UI (hỏi lại)

### 14.3. Test Flow - Scan Files

**Sau khi cấp quyền:**
1. ✅ App tự động quét file
2. ✅ Hiển thị Loading state
3. ✅ Sau vài giây → Hiển thị danh sách file
4. ✅ Check Logcat:
```
🚀 [COROUTINE] Bắt đầu quét file với Coroutine...
🚀 [COROUTINE] Hoàn thành! Tìm thấy 1234 files trong 3500ms
```

### 14.4. Test Flow - Filter

**Filter theo loại:**
1. Click chip "Hình ảnh"
2. ✅ Loading
3. ✅ Hiển thị chỉ file ảnh
4. Click chip "Video"
5. ✅ Loading
6. ✅ Hiển thị chỉ file video

**Search:**
1. Gõ "photo" vào search bar
2. ✅ Real-time filter
3. ✅ Chỉ hiển thị file có "photo" trong tên

### 14.5. Test Flow - File Operations

**Open file:**
1. Click vào file PDF
2. ✅ Mở bằng PDF reader

**More options:**
1. Click nút "..." (More) trên file
2. ✅ Hiển thị dialog với 4 options
3. Click "Chi tiết"
4. ✅ Hiển thị thông tin file

**Share file:**
1. Click "..." → "Chia sẻ"
2. ✅ Hiển thị share sheet

**Delete file:**
1. Click "..." → "Xóa"
2. ✅ Hiển thị confirm dialog
3. Click "Xóa"
4. ✅ File biến mất khỏi list
5. ✅ Snackbar "Đã xóa file"

### 14.6. Test Edge Cases

**Không có permission:**
1. Uninstall app
2. Install lại
3. Click "Để sau"
4. Click filter chip
5. ✅ Toast "Vui lòng cấp quyền trước!"
6. ✅ Permission UI vẫn hiển thị (không bị mất)

**Không có file:**
1. Filter "Audio"
2. Nếu không có file audio
3. ✅ Hiển thị Empty state

**Rotation:**
1. Quét file
2. Rotate màn hình (Ctrl + F11)
3. ✅ File list vẫn hiển thị
4. ⚠️ Nếu bị mất → cần lưu state (advanced)

### 14.7. Test Performance

**Log timing:**
```
Check Logcat:
🚀 [COROUTINE] Hoàn thành! Tìm thấy 1234 files trong 3500ms
```

**Compare với Thread:**
1. Mở `MainActivity.kt` line 206
2. Comment `scanWithCoroutines()`
3. Uncomment `scanWithThread()`
4. Run lại
5. Check Logcat:
```
🧵 [THREAD] Hoàn thành! Tìm thấy 1234 files trong 3600ms
```

**→ Coroutine thường nhanh hơn ~5-10%**

---

## 🐛 BƯỚC 15: DEBUG COMMON ISSUES

### Issue 1: "Permission denied"

**Triệu chứng:**
- App crash khi scan
- Log: `SecurityException: Permission denied`

**Fix:**
1. Kiểm tra AndroidManifest có đủ permissions
2. Vào Settings → Apps → File Manager → Permissions
3. Enable "Files and media" → "Allow all files"

---

### Issue 2: "ViewBinding not found"

**Triệu chứng:**
- Lỗi compile: `Unresolved reference: ActivityMainBinding`

**Fix:**
1. Check `build.gradle.kts` có `viewBinding = true`
2. **Rebuild Project** (Ctrl + Shift + F9)
3. Clean + Rebuild: Build → Clean Project → Rebuild Project

---

### Issue 3: "No files found"

**Triệu chứng:**
- App chạy OK nhưng không hiển thị file nào
- Log: `Tìm thấy 0 files`

**Fix:**
1. Kiểm tra emulator có file không:
   - Device Explorer → `/sdcard/Download/`
2. Thêm file test:
   - Kéo thả file vào Device Explorer
3. Thử lại

---

### Issue 4: "App crash khi rotate"

**Triệu chứng:**
- Rotate màn hình → app crash hoặc scan lại

**Giải thích:**
- `onCreate()` được gọi lại khi rotate
- `allFiles` bị reset về empty
- Scan lại từ đầu

**Fix (Advanced):**
```kotlin
// Lưu state khi rotate
override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    // Save data
}

override fun onRestoreInstanceState(savedInstanceState: Bundle) {
    super.onRestoreInstanceState(savedInstanceState)
    // Restore data
}
```

---

## 🎓 BƯỚC 16: HỌC THÊM & MỞ RỘNG

### 16.1. So sánh Thread vs Coroutines

**Chạy cả 2 cách:**

1. Mở `MainActivity.kt` line 205-210
2. Thử cả 2 cách:

```kotlin
// CÁCH 1: Coroutines
scanWithCoroutines()

// CÁCH 2: Thread
// scanWithThread()
```

**Nhận xét:**
- Coroutines: Code ngắn hơn, dễ đọc hơn
- Thread: Phải dùng `runOnUiThread`, dài dòng
- Performance: Tương đương, Coroutines hơi nhanh hơn

### 16.2. Bài tập mở rộng

**Level 1: Dễ**
1. Thêm sort by name, size, date
2. Thêm ascending/descending toggle
3. Thêm file count badge

**Level 2: Trung bình**
1. Thêm Grid layout (switch giữa List/Grid)
2. Thêm image thumbnail (dùng Glide)
3. Thêm recent files tab

**Level 3: Khó**
1. Thêm favorites với Room Database
2. Multiple selection + bulk operations
3. File preview (PDF, Image) trong app

### 16.3. Học thêm về Coroutines

**Các khái niệm nâng cao:**

1. **Flow** (thay vì callback):
```kotlin
fun scanFilesFlow(): Flow<FileModel> = flow {
    files.forEach { file ->
        emit(file)  // Emit từng file
    }
}
```

2. **ViewModel** + **LiveData**:
```kotlin
class FileViewModel : ViewModel() {
    private val _files = MutableLiveData<List<FileModel>>()
    val files: LiveData<List<FileModel>> = _files
    
    fun scanFiles() = viewModelScope.launch {
        val result = FileScanner.scanFilesWithCoroutine()
        _files.value = result
    }
}
```

3. **Repository Pattern**:
```
MainActivity → ViewModel → Repository → FileScanner
```

---

## 🎉 HOÀN THÀNH DỰ ÁN!

### ✅ Checklist cuối cùng:

- [x] Setup project & dependencies
- [x] Tạo FileModel.kt (Data class + Enum)
- [x] Thêm resources (strings, colors)
- [x] Tạo layouts (activity_main, item_file)
- [x] Tạo FileAdapter.kt
- [x] Setup permissions (Manifest, FileProvider)
- [x] Tạo PermissionHelper.kt
- [x] Tạo FileScanner.kt (Thread + Coroutines)
- [x] Code MainActivity.kt (586 lines)
- [x] Test đầy đủ tất cả flows

### 📊 Thống kê:

- **Total files:** 9 files (Kotlin) + 4 files (XML)
- **Total lines:** ~1500 lines code
- **Time:** 2-3 giờ
- **Features:** 15+ features

### 🎯 Kiến thức đã học:

#### **Kotlin:**
- ✅ Data class, Enum class
- ✅ Extension functions
- ✅ Lambda expressions
- ✅ Higher-order functions
- ✅ Coroutines (suspend, withContext, async/await)
- ✅ Scope functions (apply, let, with)

#### **Android:**
- ✅ ViewBinding
- ✅ RecyclerView + Adapter
- ✅ DiffUtil
- ✅ Runtime Permissions
- ✅ FileProvider
- ✅ Intent (VIEW, SEND)
- ✅ SharedPreferences
- ✅ Lifecycle callbacks

#### **Design Patterns:**
- ✅ Adapter Pattern
- ✅ ViewHolder Pattern
- ✅ Builder Pattern (AlertDialog)
- ✅ Observer Pattern (implicit với callbacks)

#### **Best Practices:**
- ✅ Separation of concerns
- ✅ Single Responsibility Principle
- ✅ Don't Repeat Yourself (DRY)
- ✅ Clean Code
- ✅ Proper error handling

---

## 📚 TÀI LIỆU THAM KHẢO

### Official Docs:
- [Kotlin Coroutines Guide](https://kotlinlang.org/docs/coroutines-guide.html)
- [Android Permissions](https://developer.android.com/training/permissions/requesting)
- [RecyclerView](https://developer.android.com/guide/topics/ui/layout/recyclerview)
- [ViewBinding](https://developer.android.com/topic/libraries/view-binding)

### Video Tutorials:
- [Kotlin Coroutines - Philipp Lackner](https://www.youtube.com/watch?v=ShNhJ3wMpvQ)
- [RecyclerView Tutorial](https://www.youtube.com/watch?v=Vyqz_-sJGFk)

### GitHub:
- [Android Samples - Coroutines](https://github.com/android/architecture-components-samples)

---

## 💪 NEXT STEPS

### Sau khi hoàn thành project này:

**1. Practice:**
- Viết lại project từ đầu (không nhìn code)
- Thêm các features mở rộng
- Optimize performance

**2. Build similar apps:**
- Music Player (với MediaStore)
- Photo Gallery
- Video Player
- Note Taking App (với Room)

**3. Learn advanced topics:**
- MVVM Architecture
- Dependency Injection (Hilt)
- Jetpack Compose
- Testing (Unit test, UI test)

---

## 🙏 LỜI KẾT

Chúc mừng bạn đã hoàn thành dự án File Manager! 🎉

Đây là một dự án thực tế, đầy đủ tính năng, và bạn đã học được rất nhiều kiến thức quan trọng về:
- Kotlin
- Android development
- Thread vs Coroutines
- Permissions
- RecyclerView
- Best practices

**Keep coding! 💻🚀**

---

**Made with ❤️ for learning**

