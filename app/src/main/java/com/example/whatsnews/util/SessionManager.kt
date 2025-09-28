package com.example.whatsnews.util

import android.content.Context
import android.content.SharedPreferences
import com.example.whatsnews.db.UserDatabaseHelper

class SessionManager(private val context: Context) {
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("WhatsNewsPrefs", Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = sharedPreferences.edit()
    private val dbHelper: UserDatabaseHelper = UserDatabaseHelper(context)

    companion object {
        private const val KEY_IS_LOGGED_IN = "isLoggedIn"
        private const val KEY_USER_ID = "userId"
        private const val KEY_USERNAME = "username"
        private const val KEY_EMAIL = "email"
        private const val KEY_GENDER = "gender"
        private const val KEY_AVATAR_RES_ID = "avatarResId"
        private const val KEY_AVATAR_URI = "avatarUri"
        private const val KEY_IS_ADMIN = "isAdmin"
    }

    fun createLoginSession(userId: Long, username: String, email: String, gender: String? = "未设置", avatarResId: Int = 0, avatarUri: String? = null, isAdmin: Boolean = false) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putLong(KEY_USER_ID, userId)
        editor.putString(KEY_USERNAME, username)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_GENDER, gender ?: "未设置")
        editor.putBoolean(KEY_IS_ADMIN, isAdmin)  // 保存管理员状态
        editor.apply()

        // 保存头像信息到数据库
        try {
            if (avatarResId != 0) {
                saveAvatarResId(avatarResId)
            } else if (!avatarUri.isNullOrEmpty()) {
                saveAvatarUri(avatarUri)
            }
        } catch (e: Exception) {
            // 记录异常但不中断登录流程
            e.printStackTrace()
        }
    }

    fun isAdmin(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_ADMIN, false)
    }

    fun isLoggedIn(): Boolean {
        return sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun getUserId(): Long {
        return sharedPreferences.getLong(KEY_USER_ID, -1)
    }

    fun getUsername(): String? {
        return sharedPreferences.getString(KEY_USERNAME, null)
    }

    fun getEmail(): String? {
        return sharedPreferences.getString(KEY_EMAIL, null)
    }

    fun getGender(): String? {
        return sharedPreferences.getString(KEY_GENDER, "未设置")
    }

    fun updateUserInfo(username: String, email: String, gender: String? = null) {
        editor.putString(KEY_USERNAME, username)
        editor.putString(KEY_EMAIL, email)

        if (gender != null) {
            editor.putString(KEY_GENDER, gender)
        }

        editor.apply()

        val userId = getUserId()
        if (userId != -1L) {
            try {
                dbHelper.updateUserProfile(userId, username, email, gender ?: getGender() ?: "未设置")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveAvatarResId(resId: Int) {
        val userId = getUserId()
        if (userId != -1L) {
            try {
                dbHelper.updateUserAvatarResId(userId, resId)
                // 同时保存到SharedPreferences作为缓存
                editor.putInt(KEY_AVATAR_RES_ID, resId)
                editor.putString(KEY_AVATAR_URI, null) // 清除URI
                editor.apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveAvatarUri(uri: String) {
        val userId = getUserId()
        if (userId != -1L) {
            try {
                dbHelper.updateUserAvatarUri(userId, uri)
                // 同时保存到SharedPreferences作为缓存
                editor.putString(KEY_AVATAR_URI, uri)
                editor.putInt(KEY_AVATAR_RES_ID, 0) // 清除资源ID
                editor.apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getAvatarResId(): Int {
        // 首先尝试从SharedPreferences获取缓存
        val cachedResId = sharedPreferences.getInt(KEY_AVATAR_RES_ID, 0)
        if (cachedResId != 0) {
            return cachedResId
        }

        // 如果缓存中没有，则从数据库获取
        val userId = getUserId()
        return if (userId != -1L) {
            try {
                dbHelper.getUserAvatarResId(userId)
            } catch (e: Exception) {
                e.printStackTrace()
                0
            }
        } else {
            0
        }
    }

    fun getAvatarUri(): String? {
        // 首先尝试从SharedPreferences获取缓存
        val cachedUri = sharedPreferences.getString(KEY_AVATAR_URI, null)
        if (!cachedUri.isNullOrEmpty()) {
            return cachedUri
        }

        // 如果缓存中没有，则从数据库获取
        val userId = getUserId()
        return if (userId != -1L) {
            try {
                dbHelper.getUserAvatarUri(userId)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        } else {
            null
        }
    }

    fun clearSession() {
        editor.clear()
        editor.apply()
    }
}