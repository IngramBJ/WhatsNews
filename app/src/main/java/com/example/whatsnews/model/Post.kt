package com.example.whatsnews.model

import java.util.Date

data class Post(
    val id: Long = 0,
    val userId: Long,
    val userName: String,
    val title: String,
    val content: String,
    val postTime: Date = Date(),
    val commentCount: Int = 0,
    val viewCount: Int = 0,
    val imageUri: String? = null
)