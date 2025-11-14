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

/**
 * Helper class để xử lý storage permissions
 * 
 * Quản lý:
 * - Check permission status
 * - Request permissions
 * - Handle "Don't ask again" case
 * - Navigate to Settings
 * - Remember user's choice (SharedPreferences)
 */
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
        
        /**
         * Các permission cần thiết dựa trên Android version
         */
        private fun getRequiredPermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Android 13+ (API 33+)
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Android 11, 12 (API 30-32)
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            } else {
                // Android 10 và thấp hơn (API 29-)
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
    }
    
    /**
     * Check xem đã có permission chưa
     */
    fun hasStoragePermission(): Boolean {
        // Android 11+ có thể dùng MANAGE_EXTERNAL_STORAGE (full access)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) {
                return true
            }
        }
        
        // Check runtime permissions
        val permissions = getRequiredPermissions()
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Check xem có nên hiển thị rationale dialog không
     * (Khi user từ chối lần đầu, lần sau sẽ cần giải thích tại sao cần permission)
     */
    fun shouldShowRationale(): Boolean {
        val permissions = getRequiredPermissions()
        return permissions.any { permission ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }
    
    /**
     * Check xem user đã chọn "Để sau" trước đó chưa
     */
    fun isUserSaidLater(): Boolean {
        return prefs.getBoolean(KEY_USER_SAID_LATER, false)
    }
    
    /**
     * Lưu trạng thái user chọn "Để sau"
     */
    fun setUserSaidLater(value: Boolean) {
        prefs.edit().putBoolean(KEY_USER_SAID_LATER, value).apply()
    }
    
    /**
     * Check xem đã hỏi permission bao giờ chưa
     */
    fun hasAskedPermissionBefore(): Boolean {
        return prefs.getBoolean(KEY_PERMISSION_ASKED, false)
    }
    
    /**
     * Đánh dấu đã hỏi permission
     */
    fun markPermissionAsked() {
        prefs.edit().putBoolean(KEY_PERMISSION_ASKED, true).apply()
    }
    
    /**
     * Reset tất cả flags (dùng cho testing hoặc reset app)
     */
    fun resetFlags() {
        prefs.edit().clear().apply()
    }
    
    /**
     * Request storage permissions
     * Dùng cho Android < 11 hoặc khi không cần full access
     */
    fun requestStoragePermission() {
        val permissions = getRequiredPermissions()
        ActivityCompat.requestPermissions(activity, permissions, REQUEST_CODE_STORAGE)
        markPermissionAsked()
    }
    
    /**
     * Request MANAGE_EXTERNAL_STORAGE permission (Android 11+)
     * Cho phép truy cập toàn bộ storage
     */
    fun requestManageStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:${activity.packageName}")
                activity.startActivityForResult(intent, REQUEST_CODE_MANAGE_STORAGE)
                markPermissionAsked()
            } catch (e: Exception) {
                // Fallback nếu intent không work
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                activity.startActivityForResult(intent, REQUEST_CODE_MANAGE_STORAGE)
            }
        } else {
            // Android < 11: dùng permission thường
            requestStoragePermission()
        }
    }
    
    /**
     * Mở app settings để user tự cấp quyền
     * (Dùng khi user đã chọn "Don't ask again")
     */
    fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.parse("package:${activity.packageName}")
        activity.startActivityForResult(intent, REQUEST_CODE_SETTINGS)
    }
    
    /**
     * Xử lý kết quả từ permission request
     * @return true nếu được cấp quyền, false nếu bị từ chối
     */
    fun handlePermissionResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ): Boolean {
        if (requestCode == REQUEST_CODE_STORAGE) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                // Tất cả permissions đều được granted
                setUserSaidLater(false)
                return true
            } else {
                // Có ít nhất 1 permission bị denied
                return false
            }
        }
        return false
    }
    
    /**
     * Xử lý kết quả từ Settings
     * (Gọi trong onActivityResult)
     */
    fun handleActivityResult(requestCode: Int): Boolean {
        if (requestCode == REQUEST_CODE_SETTINGS || requestCode == REQUEST_CODE_MANAGE_STORAGE) {
            return hasStoragePermission()
        }
        return false
    }
}

