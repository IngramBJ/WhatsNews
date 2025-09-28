package com.example.whatsnews.model

import java.util.Date

data class Favorite(
    val id: Long = 0,
    val userId: Long,
    val newsTitle: String,
    val newsLink: String,
    val newsDescription: String,
    val newsSource: String,
    val newsImageUrl: String?,
    val newsPubDate: Date?,
    val favoriteTime: Date = Date()
)