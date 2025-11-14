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

/**
 * MainActivity - File Manager App
 * 
 * Features:
 * 1. ✅ Request & Handle Storage Permissions
 * 2. ✅ Scan files using Thread (demo) và Coroutines (production)
 * 3. ✅ Display files in RecyclerView
 * 4. ✅ Search & Filter functionality
 * 5. ✅ Open, Share, Delete files (Option C)
 * 6. ✅ Handle permission states (grant, deny, later)
 * 
 * Học được:
 * - Permission handling (Runtime permissions, Settings)
 * - Thread vs Coroutines (so sánh performance)
 * - RecyclerView with Adapter
 * - ViewBinding
 * - Lifecycle-aware components (lifecycleScope)
 * - File operations (open, share, delete)
 */
class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var permissionHelper: PermissionHelper
    private lateinit var fileAdapter: FileAdapter
    
    // Danh sách file gốc (từ scan)
    private var allFiles = listOf<FileModel>()
    
    // File type filter hiện tại
    private var currentFileType = FileType.ALL
    
    // Coroutine job để có thể cancel
    private var scanJob: Job? = null
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Initialize
        permissionHelper = PermissionHelper(this)
        setupRecyclerView()
        setupListeners()

// Check permission và hiển thị UI tương ứng
        checkPermissionAndProceed()
    }


    /**
     * Setup RecyclerView với Adapter
     */
    private fun setupRecyclerView() {
        fileAdapter = FileAdapter(
            onItemClick = { file -> handleFileClick(file) },
            onMoreClick = { file -> showFileOptions(file) }
        )
        binding.recyclerView.adapter = fileAdapter
    }
    
    /**
     * Setup các listeners (buttons, search, filter)
     */
    private fun setupListeners() {
        // Grant permission button
        binding.btnGrantPermission.setOnClickListener {
            requestPermission()
        }
        
        // Later button
        binding.btnLater.setOnClickListener {
            permissionHelper.setUserSaidLater(true)
            // THÊM DÒNG NÀY: Ẩn màn hình xin quyền và chuyển sang trạng thái rỗng
            showEmptyState()

            // Thông báo cho người dùng
            Toast.makeText(this, "Không thể quét file khi chưa cấp quyền.", Toast.LENGTH_LONG).show()
            //   finish() Đóng app
        }
        
        // FAB scan button
        binding.fabScan.setOnClickListener {
            if (permissionHelper.hasStoragePermission()) {
                scanFiles()
            } else {
                checkPermissionAndProceed()
            }
        }
        
        // Search functionality
        binding.etSearch.addTextChangedListener { text ->
            filterFiles(text?.toString() ?: "")
        }
        
        // Filter chips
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
    
    /**
     * Check permission và quyết định hiển thị UI nào
     */
    private fun checkPermissionAndProceed() {
        when {
            permissionHelper.hasStoragePermission() -> {
                // Đã có permission -> scan files
                showMainUI()
                scanFiles()
            }
            permissionHelper.isUserSaidLater() -> {
                // User đã chọn "Để sau" -> hỏi lại

                showPermissionUI()
//                showRationaleDialog()
            }
            else -> {
                // Chưa có permission -> hiển thị permission UI
                showPermissionUI()
            }
        }
    }
    
    /**
     * Request storage permission
     */
    private fun requestPermission() {
        when {
            permissionHelper.shouldShowRationale() -> {
                // User đã từ chối lần trước -> giải thích và mở Settings
                showRationaleDialog()
            }
            else -> {
                // Request permission
                permissionHelper.requestManageStoragePermission()
            }
        }
    }
    
    /**
     * Hiển thị dialog giải thích tại sao cần permission
     */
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
    
    /**
     * ====================================================================
     * SCAN FILES - DEMO THREAD VS COROUTINE
     * ====================================================================
     */
    private fun scanFiles() {
        // CHECK PERMISSION TRƯỚC KHI SCAN (Safety check)
        if (!permissionHelper.hasStoragePermission()) {
            showPermissionUI()
            Toast.makeText(this, "Cần cấp quyền để quét file", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Cancel previous scan job nếu có
        scanJob?.cancel()
        
        showLoadingState()
        
        // OPTION 1: Dùng Coroutines (RECOMMENDED)
        scanWithCoroutines()
        
        // OPTION 2: Dùng Thread (CHỈ ĐỂ DEMO - KHÔNG NÊN DÙNG)
        // Uncomment dòng dưới để test Thread
        // scanWithThread()
    }
    
    /**
     * Quét file bằng Coroutines (Modern approach - NÊN DÙNG)
     */
    private fun scanWithCoroutines() {
        Log.d(TAG, "🚀 Bắt đầu quét file với COROUTINES")
        
        scanJob = lifecycleScope.launch {
            try {
                // Gọi suspend function
                // withContext(Dispatchers.IO) đã được xử lý bên trong FileScanner
                val files = FileScanner.scanFilesWithCoroutine(
                    fileType = currentFileType,
                    onProgress = { file ->
                        // Optional: Update UI theo real-time
                        // runOnUiThread { ... } - KHÔNG CẦN vì lifecycleScope tự động handle
                    }
                )
                
                // Tự động chạy trên Main thread sau khi withContext return
                onScanComplete(files)
                
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi khi quét file: ${e.message}", e)
                showError("Lỗi: ${e.message}")
            }
        }
    }
    
    /**
     * Quét file bằng Thread (Old approach - CHỈ ĐỂ DEMO)
     * 
     * So sánh:
     * - Thread: Phải tự quản lý lifecycle, dùng runOnUiThread
     * - Coroutine: Tự động handle lifecycle, code ngắn gọn hơn
     */
    @Suppress("unused")
    private fun scanWithThread() {
        Log.d(TAG, "🧵 Bắt đầu quét file với THREAD")
        
        FileScanner.scanFilesWithThread(
            fileType = currentFileType,
            onProgress = { file ->
                // Phải dùng runOnUiThread để update UI
                runOnUiThread {
                    // Update progress...
                }
            },
            onComplete = { files ->
                // Phải dùng runOnUiThread để update UI
                runOnUiThread {
                    onScanComplete(files)
                }
            },
            onError = { error ->
                runOnUiThread {
                    showError("Lỗi: ${error.message}")
                }
            }
        )
    }
    
    /**
     * Callback khi scan hoàn tất
     */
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
    
    /**
     * Filter files theo search query
     */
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
    
    /**
     * Apply file type filter
     */
    private fun applyFilter() {
        // CHECK PERMISSION TRƯỚC KHI SCAN
        if (!permissionHelper.hasStoragePermission()) {
//            showPermissionUI()
            Toast.makeText(this, "Vui lòng cấp quyền trước khi lọc file!", Toast.LENGTH_SHORT).show()
            return  // Giữ nguyên UI hiện tại (permissionLayout)
        }
        
        // Có quyền → scan với filter mới
        showLoadingState()
        scanFiles() // Re-scan với filter mới
    }
    
    /**
     * ====================================================================
     * FILE OPERATIONS (Option C - Đầy đủ tính năng)
     * ====================================================================
     */
    
    /**
     * Handle click vào file -> Mở file
     */
    private fun handleFileClick(file: FileModel) {
        if (file.isDirectory) {
            Toast.makeText(this, "Đây là folder: ${file.name}", Toast.LENGTH_SHORT).show()
        } else {
            openFile(file)
        }
    }
    
    /**
     * Hiển thị options menu cho file
     */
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
    
    /**
     * Mở file bằng app phù hợp
     */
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
            Toast.makeText(this, R.string.file_opened, Toast.LENGTH_SHORT).show()
            
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app_to_open, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Chia sẻ file
     */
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
    
    /**
     * Hiển thị chi tiết file
     */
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
    
    /**
     * Confirm trước khi xóa file
     */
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
    
    /**
     * Xóa file
     */
    private fun deleteFile(file: FileModel) {
        try {
            if (file.file.delete()) {
                // Xóa khỏi list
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
    
    /**
     * Get MIME type từ file extension
     */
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
    
    /**
     * ====================================================================
     * UI STATE MANAGEMENT
     * ====================================================================
     */
    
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
    
    /**
     * ====================================================================
     * PERMISSION CALLBACKS
     * ====================================================================
     */
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        val granted = permissionHelper.handlePermissionResult(requestCode, permissions, grantResults)
        
        if (granted) {
            // Permission granted -> scan files
            checkPermissionAndProceed()
        } else {
            // Permission denied
            if (permissionHelper.shouldShowRationale()) {
                // User chưa check "Don't ask again" -> có thể hỏi lại
                showPermissionUI()
            } else {
                // User đã check "Don't ask again" -> phải vào Settings
                showRationaleDialog()
            }
        }
    }
    
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        // Check lại permission sau khi từ Settings quay về
        val hasPermission = permissionHelper.handleActivityResult(requestCode)
        
        if (hasPermission) {
            checkPermissionAndProceed()
        } else {
            showPermissionUI()
        }
    }
    
    override fun onResume() {
        super.onResume()
        // Check lại permission khi resume (user có thể đã cấp quyền từ Settings)
        if (permissionHelper.hasStoragePermission() && allFiles.isEmpty()) {
            checkPermissionAndProceed()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Cancel coroutine job khi destroy
        scanJob?.cancel()
    }
}