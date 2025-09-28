package com.example.whatsnews.model

data class User(
    val id: Long = 0,
    val username: String,
    val email: String,
    val password: String,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = 0,
    val gender: String = "未设置",
    val avatarResId: Int = 0,
    val avatarUri: String? = null,
    val isAdmin: Boolean = false  // 添加管理员标志
)