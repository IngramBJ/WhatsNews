package com.example.whatsnews.model

import java.util.Date

data class RssItem(
    val title: String,
    val link: String,
    val description: String,
    val pubDate: Date?,
    val imageUrl: String? = null,
    val source: String
)