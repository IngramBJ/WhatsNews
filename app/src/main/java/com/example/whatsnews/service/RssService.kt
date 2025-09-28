package com.example.whatsnews.service

import com.example.whatsnews.model.RssItem
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.io.SyndFeedInput
import com.rometools.rome.io.XmlReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import java.util.Date

class RssService {

    suspend fun fetchFeed(feedUrl: String): List<RssItem> = withContext(Dispatchers.IO) {
        try {
            val input = SyndFeedInput()
            val feed: SyndFeed = input.build(XmlReader(URL(feedUrl)))

            return@withContext feed.entries.map { entry ->
                convertToRssItem(entry, feed.title)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext emptyList()
        }
    }

    private fun convertToRssItem(entry: SyndEntry, sourceName: String): RssItem {
        // 尝试从内容中提取图片URL
        val imageUrl = extractImageFromContent(entry)

        return RssItem(
            title = entry.title ?: "",
            link = entry.link ?: "",
            description = entry.description?.value ?: "",
            pubDate = entry.publishedDate ?: Date(),
            imageUrl = imageUrl,
            source = sourceName
        )
    }

    private fun extractImageFromContent(entry: SyndEntry): String? {
        // 尝试从内容中提取第一个图片URL
        val content = entry.contents?.firstOrNull()?.value ?: entry.description?.value ?: ""
        val imgPattern = "<img[^>]+src\\s*=\\s*['\"]([^'\"]+)['\"][^>]*>".toRegex()
        val matchResult = imgPattern.find(content)
        return matchResult?.groupValues?.getOrNull(1)
    }
}