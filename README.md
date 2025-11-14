# 📱 File Manager - Học Kotlin, Thread & Coroutines

Dự án học tập về **Kotlin**, **Thread**, **Coroutines** và **Android Permissions** thông qua một ứng dụng File Manager đầy đủ tính năng.

---

## 🎯 Mục tiêu học tập

Dự án này giúp bạn hiểu sâu về:

### 1. **Android Permissions**
- ✅ Runtime Permissions (Android 6.0+)
- ✅ Scoped Storage (Android 10+)
- ✅ MANAGE_EXTERNAL_STORAGE (Android 11+)
- ✅ Handle các trường hợp: Grant, Deny, Don't ask again
- ✅ Navigate đến Settings để user tự cấp quyền
- ✅ Lưu trạng thái permission với SharedPreferences

### 2. **Thread vs Coroutines**
- ✅ **Thread (Java style)** - Cách cũ, khó maintain
- ✅ **Kotlin Coroutines** - Cách hiện đại, recommended
- ✅ So sánh performance và code quality
- ✅ `lifecycleScope`, `withContext`, `Dispatchers.IO`
- ✅ Async/Await pattern (parallel processing)

### 3. **RecyclerView & Adapter Pattern**
- ✅ ViewHolder pattern
- ✅ DiffUtil (optimize performance)
- ✅ Click listeners
- ✅ Dynamic data update

### 4. **ViewBinding**
- ✅ Type-safe view access
- ✅ Replace findViewById
- ✅ Better performance

### 5. **File Operations**
- ✅ Scan files recursively
- ✅ Open files with Intent
- ✅ Share files (FileProvider)
- ✅ Delete files
- ✅ Show file details

### 6. **Material Design 3**
- ✅ Material Toolbar
- ✅ TextInputLayout
- ✅ Chips (Filter)
- ✅ FloatingActionButton
- ✅ CardView
- ✅ Snackbar

---

## 📂 Cấu trúc Project

```
app/src/main/java/com/example/learning_thread_croutine/
├── MainActivity.kt          # Activity chính - logic app
├── FileModel.kt            # Data class cho file
├── FileAdapter.kt          # RecyclerView Adapter
├── FileScanner.kt          # Quét file (Thread vs Coroutine)
└── PermissionHelper.kt     # Helper xử lý permissions

app/src/main/res/
├── layout/
│   ├── activity_main.xml   # Layout chính
│   └── item_file.xml       # Layout cho mỗi file item
├── values/
│   ├── strings.xml         # String resources
│   ├── colors.xml          # Color resources
│   └── themes.xml          # App themes
└── xml/
    └── file_paths.xml      # FileProvider paths
```

---

## 🚀 Chạy Project

### 1. **Clone/Open Project**
```bash
cd learning_thread_croutine
```

### 2. **Sync Gradle**
- Mở Android Studio
- Đợi Gradle sync xong

### 3. **Run trên thiết bị/emulator**
- Kết nối thiết bị Android (API 24+)
- Click Run (hoặc Shift + F10)

### 4. **Cấp quyền**
- Lần đầu mở app sẽ yêu cầu permission
- Chọn "Cấp quyền"
- Trên Android 11+: Enable "All files access"

---

## 📖 Hướng dẫn sử dụng

### **1. Scan Files**
- Click FAB (nút tròn góc dưới phải) để quét file
- App sẽ quét toàn bộ storage và hiển thị danh sách

### **2. Filter Files**
- Sử dụng chips trên toolbar để filter:
  - **Tất cả**: Hiển thị tất cả file
  - **Tài liệu**: PDF, DOC, TXT, ...
  - **Hình ảnh**: JPG, PNG, GIF, ...
  - **Video**: MP4, AVI, MKV, ...
  - **Âm thanh**: MP3, WAV, M4A, ...

### **3. Search Files**
- Gõ tên file vào search bar
- Kết quả filter real-time

### **4. File Actions**
Click vào file:
- **Tap 1 lần**: Mở file
- **Tap nút "More" (3 chấm)**: Hiển thị menu options
  - **Mở**: Mở bằng app khác
  - **Chia sẻ**: Share file
  - **Chi tiết**: Xem thông tin file
  - **Xóa**: Xóa file (có confirm)

---

## 🧵 Thread vs Coroutines - So sánh Code

### **Cách 1: Thread (Old - Không nên dùng)**

```kotlin
FileScanner.scanFilesWithThread(
    onProgress = { file ->
        runOnUiThread {
            // Update UI - PHẢI dùng runOnUiThread
        }
    },
    onComplete = { files ->
        runOnUiThread {
            // Update UI - PHẢI dùng runOnUiThread
        }
    }
)
```

**❌ Nhược điểm:**
- Phải tự quản lý thread lifecycle
- Phải dùng `runOnUiThread` cho mọi UI update
- Code dài dòng, khó đọc
- Dễ memory leak nếu không cẩn thận

### **Cách 2: Coroutines (Modern - Nên dùng)**

```kotlin
lifecycleScope.launch {
    val files = FileScanner.scanFilesWithCoroutine()
    // Update UI trực tiếp - TỰ ĐỘNG ở Main thread
    updateUI(files)
}
```

**✅ Ưu điểm:**
- Code ngắn gọn, dễ đọc (sequential)
- Tự động switch context (IO ↔ Main)
- Lifecycle-aware (tự cancel khi Activity destroy)
- Không cần `runOnUiThread`
- Hỗ trợ async/await, try-catch như code bình thường

---

## 🔍 Các khái niệm quan trọng

### **1. lifecycleScope**
```kotlin
lifecycleScope.launch {
    // Code trong này tự động cancel khi Activity destroy
    // Không bị memory leak
}
```

### **2. withContext(Dispatchers.IO)**
```kotlin
suspend fun scanFiles() = withContext(Dispatchers.IO) {
    // Code trong này chạy trên background thread
    // Khi return, tự động chuyển về Main thread
}
```

### **3. Dispatchers**
- `Dispatchers.Main` - UI thread
- `Dispatchers.IO` - Network, file I/O
- `Dispatchers.Default` - CPU-intensive work

### **4. async/await (Parallel)**
```kotlin
val job1 = async { scanFolder1() }
val job2 = async { scanFolder2() }
val result1 = job1.await()
val result2 = job2.await()
```

### **5. DiffUtil**
```kotlin
// Tự động tính toán sự khác biệt giữa 2 list
// Chỉ update những item thay đổi
// -> Performance tốt hơn notifyDataSetChanged()
DiffUtil.calculateDiff(diffCallback)
```

---

## 📝 Test Thread vs Coroutines

Trong `MainActivity.kt`, line 199-203:

```kotlin
// OPTION 1: Dùng Coroutines (RECOMMENDED)
scanWithCoroutines()

// OPTION 2: Dùng Thread (CHỈ ĐỂ DEMO)
// Uncomment dòng dưới để test Thread
// scanWithThread()
```

**Cách test:**
1. Mở `MainActivity.kt`
2. Comment line 199, uncomment line 203
3. Run app và xem log (Logcat filter: "FileScanner")
4. So sánh performance và code

---

## 📊 Permission Flow

```
App Start
    ↓
Check Permission?
    ├─ Có → Scan Files
    └─ Không → Show Permission UI
            ↓
        User chọn gì?
            ├─ "Cấp quyền" → Request Permission
            │       ↓
            │   Granted?
            │       ├─ Có → Scan Files
            │       └─ Không → Check rationale
            │               ├─ Có thể hỏi lại → Show Permission UI
            │               └─ "Don't ask again" → Open Settings
            │
            └─ "Để sau" → Save state → Close App
                    ↓
            Next time open app → Hỏi lại
```

---

## 🎓 Bài tập mở rộng

Để hiểu sâu hơn, bạn có thể thử:

1. **Thêm sort options**
   - Sort by name, size, date
   - Ascending/Descending

2. **Thêm Grid Layout**
   - Switch giữa List và Grid view
   - Sử dụng GridLayoutManager

3. **Thêm file preview**
   - Show thumbnail cho image
   - Show icon custom cho mỗi loại file

4. **Implement favorites**
   - Cho phép user đánh dấu file yêu thích
   - Lưu vào Room Database

5. **Add file progress**
   - Hiển thị real-time progress khi scan
   - Update UI theo từng file tìm được

6. **Multiple selection**
   - Chọn nhiều file cùng lúc
   - Bulk operations (delete, share nhiều file)

---

## 🐛 Troubleshooting

### **1. Không quét được file**
- Kiểm tra đã cấp quyền "All files access" chưa
- Android 11+: Vào Settings → Apps → File Manager → Permissions → Files and media → Allow all files

### **2. Không mở được file**
- Cần có app tương ứng để mở file
- Ví dụ: PDF cần PDF reader

### **3. Build error**
- Sync Gradle lại: File → Sync Project with Gradle Files
- Clean build: Build → Clean Project

---

## 📚 Tài liệu tham khảo

- [Kotlin Coroutines Guide](https://kotlinlang.org/docs/coroutines-guide.html)
- [Android Permissions](https://developer.android.com/training/permissions/requesting)
- [RecyclerView](https://developer.android.com/guide/topics/ui/layout/recyclerview)
- [ViewBinding](https://developer.android.com/topic/libraries/view-binding)

---

## 👨‍💻 Tác giả

Dự án học tập về Kotlin Thread & Coroutines

**Made with ❤️ for learning**

---

## 📄 License

Dự án này dành cho mục đích học tập. Bạn có thể tự do sử dụng và chỉnh sửa.

