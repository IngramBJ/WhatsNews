package com.example.whatsnews.model

import java.util.Date

data class Comment(
    val id: Long = 0,
    val userId: Long,
    val userName: String,
    val newsLink: String = "", // 可选，用于新闻评论
    val postId: Long = 0,      // 可选，用于帖子评论
    val content: String,
    val commentTime: Date = Date()
)