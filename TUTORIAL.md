# 🎓 HƯỚNG DẪN CODE TỪ ĐẦU - FILE MANAGER APP

**Mục tiêu:** Xây dựng app File Manager hoàn chỉnh với Thread & Coroutines

**Thời gian:** 2-3 giờ

**Yêu cầu:** Biết Kotlin cơ bản

---

## 📋 MỤC LỤC

1. [Setup Project](#bước-0-setup-project)
2. [Tạo Data Model](#bước-1-tạo-data-model---filemodelkt)
3. [Thêm Resources](#bước-2-thêm-resources)
4. [Tạo Layouts](#bước-3-tạo-layouts)
5. [Tạo RecyclerView Adapter](#bước-4-tạo-recyclerview-adapter)
6. [Setup Permissions](#bước-5-setup-permissions)
7. [Tạo Permission Helper](#bước-6-tạo-permission-helper)
8. [Tạo File Scanner](#bước-7-tạo-file-scanner)
9. [Code MainActivity](#bước-8-code-mainactivity)
10. [Test & Debug](#bước-9-test--debug)

---

## 🎯 BƯỚC 0: SETUP PROJECT

### 0.1. Tạo New Project

1. Open Android Studio
2. **New Project** → **Empty Views Activity**
3. Điền thông tin:
   - Name: `learning_thread_croutine`
   - Package: `com.example.learning_thread_croutine`
   - Language: **Kotlin**
   - Minimum SDK: **API 24** (Android 7.0)
4. Click **Finish**

### 0.2. Đợi Gradle sync xong

Chờ Android Studio tải dependencies (~2-3 phút)

---

## 🔧 BƯỚC 1: CẬP NHẬT DEPENDENCIES

### 1.1. Mở `gradle/libs.versions.toml`

**Vị trí:** `gradle/libs.versions.toml`

**Thêm vào phần `[versions]`:**

```toml
[versions]
agp = "8.13.0"
kotlin = "2.0.21"
coreKtx = "1.17.0"
# ... (giữ nguyên các dòng cũ)

# THÊM MỚI 3 DÒNG NÀY:
lifecycleKtx = "2.8.7"
coroutines = "1.9.0"
recyclerview = "1.3.2"
```

**Thêm vào phần `[libraries]`:**

```toml
[libraries]
# ... (giữ nguyên các dòng cũ)

# THÊM MỚI 5 DÒNG NÀY:
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleKtx" }
androidx-lifecycle-viewmodel-ktx = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-ktx", version.ref = "lifecycleKtx" }
kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-coroutines-core = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-core", version.ref = "coroutines" }
androidx-recyclerview = { group = "androidx.recyclerview", name = "recyclerview", version.ref = "recyclerview" }
```

### 1.2. Mở `app/build.gradle.kts`

**Vị trí:** `app/build.gradle.kts`

**Thêm ViewBinding trong `android {}` block:**

```kotlin
android {
    namespace = "com.example.learning_thread_croutine"
    compileSdk = 36
    
    // ... (giữ nguyên các dòng cũ)
    
    // THÊM MỚI BLOCK NÀY:
    buildFeatures {
        viewBinding = true
    }
}
```

**Thêm dependencies vào `dependencies {}` block:**

```kotlin
dependencies {
    // ... (giữ nguyên các dòng cũ)
    
    // THÊM MỚI 5 DÒNG NÀY:
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.recyclerview)
}
```

### 1.3. Sync Gradle

Click **Sync Now** ở góc trên phải

Đợi sync xong (~1-2 phút)

✅ **Test:** Nếu sync thành công → OK, tiếp tục!

---

## 📦 BƯỚC 2: TẠO DATA MODEL - FileModel.kt

### Tại sao làm bước này đầu tiên?

- Model không phụ thuộc vào bất kỳ file nào
- Các file khác sẽ dùng `FileModel`

### 2.1. Tạo file mới

**Cách 1: Thủ công**
1. Right-click `app/src/main/java/com/example/learning_thread_croutine`
2. **New** → **Kotlin Class/File**
3. Tên: `FileModel`
4. Chọn **File**

**Cách 2: Quick**
- `Ctrl + N` (hoặc `Cmd + N` trên Mac)
- Gõ "FileModel" → Enter

### 2.2. Code FileModel.kt

```kotlin
package com.example.learning_thread_croutine

import java.io.File

/**
 * Data class đại diện cho một file trong storage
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
            isDirectory -> android.R.drawable.ic_menu_view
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
     * Format kích thước file thành string dễ đọc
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
    ALL,
    DOCUMENT,
    IMAGE,
    VIDEO,
    AUDIO,
    ARCHIVE;
    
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
```

### 2.3. Giải thích Code

#### **Data Class**
```kotlin
data class FileModel(val file: File, ...)
```
- Kotlin tự động tạo: `equals()`, `hashCode()`, `toString()`, `copy()`
- Dùng để lưu trữ data

#### **Default Parameters**
```kotlin
val name: String = file.name
```
- Nếu không truyền `name` → tự động lấy từ `file.name`
- Tạo object ngắn gọn: `FileModel(file)` thay vì `FileModel(file, file.name, ...)`

#### **Extension Functions**
```kotlin
fun getIconResource(): Int
```
- Thêm methods vào data class
- Logic tách biệt với data

#### **When Expression**
```kotlin
return when {
    isDirectory -> icon1
    extension == "pdf" -> icon2
    else -> icon3
}
```
- Giống `if-else` nhưng clean hơn
- Có thể return value

#### **Enum Class**
```kotlin
enum class FileType { ALL, DOCUMENT, ... }
```
- Tập hợp các constant cố định
- Dùng để filter file

### 2.4. Test FileModel

Thêm code test tạm trong `MainActivity.kt`:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // TEST FileModel
    val testFile = File("/sdcard/test.pdf")
    val model = FileModel(testFile)
    Log.d("TEST", "Name: ${model.name}")
    Log.d("TEST", "Size: ${model.getFormattedSize()}")
    Log.d("TEST", "Date: ${model.getFormattedDate()}")
}
```

**Run app** → Check Logcat → Xem log:
```
Name: test.pdf
Size: 0 B
Date: 10/11/2024 14:30
```

✅ **Nếu thấy log → OK!** Xóa code test, tiếp tục bước sau.

---

## 🎨 BƯỚC 3: THÊM RESOURCES

### Tại sao làm bây giờ?

- Layout và code sẽ dùng strings, colors
- Làm trước để tránh lỗi "unresolved reference"

### 3.1. Cập nhật `res/values/strings.xml`

**Vị trí:** `app/src/main/res/values/strings.xml`

**Thay toàn bộ nội dung bằng:**

```xml
<resources>
    <string name="app_name">File Manager</string>
    
    <!-- Search -->
    <string name="search_files">Tìm kiếm file…</string>
    
    <!-- Filters -->
    <string name="filter_all">Tất cả</string>
    <string name="filter_document">Tài liệu</string>
    <string name="filter_image">Hình ảnh</string>
    <string name="filter_video">Video</string>
    <string name="filter_audio">Âm thanh</string>
    
    <!-- Empty state -->
    <string name="no_files">Không có file</string>
    <string name="no_files_found">Không tìm thấy file nào</string>
    <string name="no_files_description">Thử thay đổi bộ lọc hoặc quét lại để tìm file</string>
    
    <!-- Loading -->
    <string name="scanning_files">Đang quét file…</string>
    
    <!-- Permissions -->
    <string name="permission_required">Cần cấp quyền</string>
    <string name="permission_description">Ứng dụng cần quyền truy cập để hiển thị các file trong thiết bị của bạn.</string>
    <string name="grant_permission">Cấp quyền</string>
    <string name="later">Để sau</string>
    <string name="permission_denied_forever">Bạn đã từ chối quyền vĩnh viễn. Vui lòng mở Settings để cấp quyền.</string>
    <string name="open_settings">Mở Settings</string>
    
    <!-- Actions -->
    <string name="scan_files">Quét file</string>
    <string name="more_options">Tùy chọn khác</string>
    <string name="file_icon">Icon file</string>
    <string name="open">Mở</string>
    <string name="share">Chia sẻ</string>
    <string name="delete">Xóa</string>
    <string name="details">Chi tiết</string>
    <string name="cancel">Hủy</string>
    
    <!-- Dialogs -->
    <string name="delete_file">Xóa file?</string>
    <string name="delete_file_message">Bạn có chắc muốn xóa file này không? Hành động này không thể hoàn tác.</string>
    <string name="file_deleted">Đã xóa file</string>
    <string name="file_delete_error">Không thể xóa file</string>
    
    <!-- File details -->
    <string name="file_details">Chi tiết file</string>
    <string name="name">Tên:</string>
    <string name="path">Đường dẫn:</string>
    <string name="size">Kích thước:</string>
    <string name="type">Loại:</string>
    <string name="last_modified">Sửa đổi lần cuối:</string>
    
    <!-- Toast messages -->
    <string name="no_app_to_open">Không có ứng dụng nào để mở file này</string>
    <string name="files_found">Tìm thấy %d file</string>
</resources>
```

### 3.2. Cập nhật `res/values/colors.xml`

**Vị trí:** `app/src/main/res/values/colors.xml`

**Thay toàn bộ nội dung bằng:**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="black">#FF000000</color>
    <color name="white">#FFFFFFFF</color>
    
    <!-- Custom colors -->
    <color name="background">#F5F5F5</color>
    <color name="card_stroke">#E0E0E0</color>
    <color name="text_primary">#212121</color>
    <color name="text_secondary">#757575</color>
</resources>
```

✅ **Test:** Build project (`Ctrl + F9`) → Không có lỗi → OK!

---

## 📐 BƯỚC 4: TẠO LAYOUTS

### Tại sao layout trước adapter?

- Adapter cần `ViewBinding` (được generate từ layout)
- Preview layout trong Design tab

### 4.1. Tạo `res/layout/item_file.xml`

**Cách tạo:**
1. Right-click `app/src/main/res/layout/`
2. **New** → **Layout Resource File**
3. Tên: `item_file`
4. Root element: `MaterialCardView` (hoặc để mặc định, sửa sau)
5. Click **OK**

**Thay toàn bộ nội dung bằng:**

```xml
<?xml version="1.0" encoding="utf-8"?>
<com.google.android.material.card.MaterialCardView 
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    xmlns:tools="http://schemas.android.com/tools"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="8dp"
    app:cardCornerRadius="12dp"
    app:cardElevation="2dp"
    app:strokeWidth="1dp"
    app:strokeColor="@color/card_stroke">

    <androidx.constraintlayout.widget.ConstraintLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:padding="12dp">

        <!-- Icon file -->
        <ImageView
            android:id="@+id/ivFileIcon"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:contentDescription="@string/file_icon"
            app:layout_constraintStart_toStartOf="parent"
            app:layout_constraintTop_toTopOf="parent"
            app:layout_constraintBottom_toBottomOf="parent"
            tools:src="@android:drawable/ic_menu_report_image" />

        <!-- File name -->
        <TextView
            android:id="@+id/tvFileName"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginStart="12dp"
            android:layout_marginEnd="8dp"
            android:ellipsize="end"
            android:maxLines="2"
            android:textColor="@color/text_primary"
            android:textSize="16sp"
            android:textStyle="bold"
            app:layout_constraintEnd_toStartOf="@id/btnMore"
            app:layout_constraintStart_toEndOf="@id/ivFileIcon"
            app:layout_constraintTop_toTopOf="@id/ivFileIcon"
            tools:text="Document_Sample_File.pdf" />

        <!-- File info -->
        <TextView
            android:id="@+id/tvFileInfo"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginStart="12dp"
            android:layout_marginTop="4dp"
            android:layout_marginEnd="8dp"
            android:ellipsize="end"
            android:maxLines="1"
            android:textColor="@color/text_secondary"
            android:textSize="13sp"
            app:layout_constraintEnd_toStartOf="@id/btnMore"
            app:layout_constraintStart_toEndOf="@id/ivFileIcon"
            app:layout_constraintTop_toBottomOf="@id/tvFileName"
            tools:text="2.5 MB • 25/11/2024 14:30" />

        <!-- More button -->
        <ImageButton
            android:id="@+id/btnMore"
            android:layout_width="40dp"
            android:layout_height="40dp"
            android:background="?attr/selectableItemBackgroundBorderless"
            android:contentDescription="@string/more_options"
            android:src="@android:drawable/ic_menu_more"
            app:layout_constraintBottom_toBottomOf="parent"
            app:layout_constraintEnd_toEndOf="parent"
            app:layout_constraintTop_toTopOf="parent" />

    </androidx.constraintlayout.widget.ConstraintLayout>

</com.google.android.material.card.MaterialCardView>
```

✅ **Test:** Mở **Design tab** → Xem preview → Có hiển thị card đẹp → OK!

### 4.2. Cập nhật `res/layout/activity_main.xml`

**Vị trí:** `app/src/main/res/layout/activity_main.xml`

**Thay toàn bộ nội dung bằng:**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout 
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    xmlns:tools="http://schemas.android.com/tools"
    android:id="@+id/main"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/background"
    tools:context=".MainActivity">

    <!-- Toolbar -->
    <com.google.android.material.appbar.MaterialToolbar
        android:id="@+id/toolbar"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:background="?attr/colorPrimary"
        android:elevation="4dp"
        app:layout_constraintTop_toTopOf="parent"
        app:title="@string/app_name"
        app:titleTextColor="@android:color/white" />

    <!-- Search bar -->
    <com.google.android.material.textfield.TextInputLayout
        android:id="@+id/searchLayout"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_margin="16dp"
        app:boxBackgroundMode="outline"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/toolbar"
        app:startIconDrawable="@android:drawable/ic_menu_search">

        <com.google.android.material.textfield.TextInputEditText
            android:id="@+id/etSearch"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:hint="@string/search_files"
            android:inputType="text"
            android:maxLines="1" />

    </com.google.android.material.textfield.TextInputLayout>

    <!-- Filter chips -->
    <HorizontalScrollView
        android:id="@+id/filterScrollView"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_marginStart="16dp"
        android:layout_marginEnd="16dp"
        android:scrollbars="none"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/searchLayout">

        <com.google.android.material.chip.ChipGroup
            android:id="@+id/chipGroupFilter"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            app:singleSelection="true">

            <com.google.android.material.chip.Chip
                android:id="@+id/chipAll"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:checked="true"
                android:text="@string/filter_all" />

            <com.google.android.material.chip.Chip
                android:id="@+id/chipDocument"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="@string/filter_document" />

            <com.google.android.material.chip.Chip
                android:id="@+id/chipImage"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="@string/filter_image" />

            <com.google.android.material.chip.Chip
                android:id="@+id/chipVideo"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="@string/filter_video" />

            <com.google.android.material.chip.Chip
                android:id="@+id/chipAudio"
                style="@style/Widget.Material3.Chip.Filter"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="@string/filter_audio" />

        </com.google.android.material.chip.ChipGroup>
    </HorizontalScrollView>

    <!-- RecyclerView -->
    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/recyclerView"
        android:layout_width="0dp"
        android:layout_height="0dp"
        android:layout_marginTop="8dp"
        android:clipToPadding="false"
        android:paddingBottom="16dp"
        app:layoutManager="androidx.recyclerview.widget.LinearLayoutManager"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/filterScrollView"
        tools:listitem="@layout/item_file" />

    <!-- Empty state -->
    <LinearLayout
        android:id="@+id/emptyStateLayout"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:gravity="center"
        android:orientation="vertical"
        android:visibility="gone"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/filterScrollView">

        <ImageView
            android:layout_width="120dp"
            android:layout_height="120dp"
            android:alpha="0.5"
            android:contentDescription="@string/no_files"
            android:src="@android:drawable/ic_menu_report_image" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="16dp"
            android:text="@string/no_files_found"
            android:textColor="@color/text_secondary"
            android:textSize="16sp" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:gravity="center"
            android:paddingStart="32dp"
            android:paddingEnd="32dp"
            android:text="@string/no_files_description"
            android:textColor="@color/text_secondary"
            android:textSize="14sp" />

    </LinearLayout>

    <!-- Loading state -->
    <LinearLayout
        android:id="@+id/loadingLayout"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:gravity="center"
        android:orientation="vertical"
        android:visibility="gone"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/filterScrollView">

        <ProgressBar
            android:layout_width="wrap_content"
            android:layout_height="wrap_content" />

        <TextView
            android:id="@+id/tvLoadingStatus"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="16dp"
            android:text="@string/scanning_files"
            android:textColor="@color/text_secondary"
            android:textSize="14sp" />

    </LinearLayout>

    <!-- Permission UI -->
    <LinearLayout
        android:id="@+id/permissionLayout"
        android:layout_width="0dp"
        android:layout_height="0dp"
        android:gravity="center"
        android:orientation="vertical"
        android:padding="32dp"
        android:visibility="gone"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toBottomOf="@id/filterScrollView">

        <ImageView
            android:layout_width="120dp"
            android:layout_height="120dp"
            android:alpha="0.5"
            android:contentDescription="@string/permission_required"
            android:src="@android:drawable/ic_menu_save" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="16dp"
            android:text="@string/permission_required"
            android:textColor="@color/text_primary"
            android:textSize="18sp"
            android:textStyle="bold" />

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:gravity="center"
            android:text="@string/permission_description"
            android:textColor="@color/text_secondary"
            android:textSize="14sp" />

        <com.google.android.material.button.MaterialButton
            android:id="@+id/btnGrantPermission"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="24dp"
            android:text="@string/grant_permission" />

        <com.google.android.material.button.MaterialButton
            android:id="@+id/btnLater"
            style="@style/Widget.Material3.Button.TextButton"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:text="@string/later" />

    </LinearLayout>

    <!-- FAB -->
    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fabScan"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_margin="16dp"
        android:contentDescription="@string/scan_files"
        android:src="@android:drawable/ic_menu_search"
        app:layout_constraintBottom_toBottomOf="parent"
        app:layout_constraintEnd_toEndOf="parent" />

</androidx.constraintlayout.widget.ConstraintLayout>
```

✅ **Test:** Mở **Design tab** → Xem preview đầy đủ UI → OK!

---

## 🔄 BƯỚC 5: TẠO RECYCLERVIEW ADAPTER

### Tại sao code adapter bây giờ?

- Đã có layout (`item_file.xml`) → có `ViewBinding`
- Đã có model (`FileModel`)
- MainActivity sẽ dùng adapter này

### 5.1. Tạo `FileAdapter.kt`

Right-click package → **New** → **Kotlin Class/File** → Tên: `FileAdapter`

### 5.2. Code FileAdapter.kt

```kotlin
package com.example.learning_thread_croutine

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.learning_thread_croutine.databinding.ItemFileBinding

class FileAdapter(
    private val onItemClick: (FileModel) -> Unit,
    private val onMoreClick: (FileModel) -> Unit
) : RecyclerView.Adapter<FileAdapter.FileViewHolder>() {
    
    private var files = listOf<FileModel>()
    
    fun submitList(newFiles: List<FileModel>) {
        val diffCallback = FileDiffCallback(files, newFiles)
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        
        files = newFiles
        diffResult.dispatchUpdatesTo(this)
    }
    
    fun getCurrentList(): List<FileModel> = files
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val binding = ItemFileBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FileViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        holder.bind(files[position])
    }
    
    override fun getItemCount(): Int = files.size
    
    inner class FileViewHolder(
        private val binding: ItemFileBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(fileModel: FileModel) {
            binding.apply {
                ivFileIcon.setImageResource(fileModel.getIconResource())
                tvFileName.text = fileModel.name
                tvFileInfo.text = buildString {
                    append(fileModel.getFormattedSize())
                    append(" • ")
                    append(fileModel.getFormattedDate())
                }
                
                root.setOnClickListener {
                    onItemClick(fileModel)
                }
                
                btnMore.setOnClickListener {
                    onMoreClick(fileModel)
                }
            }
        }
    }
    
    private class FileDiffCallback(
        private val oldList: List<FileModel>,
        private val newList: List<FileModel>
    ) : DiffUtil.Callback() {
        
        override fun getOldListSize(): Int = oldList.size
        
        override fun getNewListSize(): Int = newList.size
        
        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition].path == newList[newItemPosition].path
        }
        
        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = oldList[oldItemPosition]
            val newItem = newList[newItemPosition]
            
            return oldItem.name == newItem.name &&
                    oldItem.size == newItem.size &&
                    oldItem.lastModified == newItem.lastModified
        }
    }
}
```

### 5.3. Giải thích Code

#### **Constructor với Lambda**
```kotlin
class FileAdapter(
    private val onItemClick: (FileModel) -> Unit,
    private val onMoreClick: (FileModel) -> Unit
)
```
- Nhận 2 callbacks từ MainActivity
- `(FileModel) -> Unit` = function nhận FileModel, không return

#### **submitList với DiffUtil**
```kotlin
fun submitList(newFiles: List<FileModel>) {
    val diffCallback = FileDiffCallback(files, newFiles)
    val diffResult = DiffUtil.calculateDiff(diffCallback)
    files = newFiles
    diffResult.dispatchUpdatesTo(this)
}
```
- Tính toán sự khác biệt giữa list cũ và mới
- Chỉ update những item thay đổi
- Performance tốt + có animations

#### **ViewHolder Pattern**
```kotlin
inner class FileViewHolder(private val binding: ItemFileBinding)
```
- Giữ reference đến views
- Tái sử dụng khi scroll
- Performance tốt

#### **ViewBinding**
```kotlin
binding.tvFileName.text = fileModel.name
```
- Type-safe, không cần `findViewById`
- Auto-generated từ layout

### 5.4. Test Adapter

**Thêm code test tạm trong `MainActivity.kt`:**

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val binding = ActivityMainBinding.inflate(layoutInflater)
    setContentView(binding.root)
    
    // TEST Adapter
    val adapter = FileAdapter(
        onItemClick = { file -> Log.d("TEST", "Clicked: ${file.name}") },
        onMoreClick = { file -> Log.d("TEST", "More: ${file.name}") }
    )
    binding.recyclerView.adapter = adapter
    
    // Test data
    val testFiles = listOf(
        FileModel(File("/test1.pdf")),
        FileModel(File("/test2.jpg"))
    )
    adapter.submitList(testFiles)
}
```

**Run app** → Xem UI → Có 2 items hiển thị → Click vào → Check log

✅ **OK? Xóa code test, tiếp tục!**

---

**(Tiếp tục ở phần tiếp theo...)**

---

## 🎯 TÓM TẮT ĐÃ LÀM

✅ Setup dependencies (Coroutines, RecyclerView, ViewBinding)
✅ Tạo FileModel.kt (Data class + Enum)
✅ Thêm strings.xml, colors.xml
✅ Tạo item_file.xml
✅ Tạo activity_main.xml
✅ Tạo FileAdapter.kt (RecyclerView)

---

**🎓 NEXT: Tiếp tục với Permissions, PermissionHelper, FileScanner, và MainActivity!**

Bạn muốn tiếp tục không? 😊

