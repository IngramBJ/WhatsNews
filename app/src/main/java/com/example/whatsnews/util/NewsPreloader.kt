package com.example.whatsnews.util

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.whatsnews.model.RssItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jdom2.input.SAXBuilder
import java.io.StringReader
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import com.example.whatsnews.util.RssSourceManager
import kotlinx.coroutines.withContext

class NewsPreloader(private val context: Context) {

    private val TAG = "NewsPreloader"
    private val PREFS_NAME = "news_cache"
    val KEY_DOMESTIC_NEWS = "domestic_news"
    val KEY_ENTERTAINMENT_NEWS = "entertainment_news"
    val KEY_TECHNOLOGY_NEWS = "technology_news"
    val KEY_ENGLISH_NEWS = "english_news"
    private val KEY_LAST_UPDATE = "last_update_time"

    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()



    // 使用RssSourceManager获取RSS源URL
    private fun getDomesticRssUrl() = RssSourceManager.getRandomSource("domestic")
    private fun getInternationalRssUrl() = RssSourceManager.getRandomSource("international")
    private fun getSportsRssUrl() = RssSourceManager.getRandomSource("sports")
    // 添加英文RSS源获取方法
    private fun getEnglishRssUrl() = RssSourceManager.getRandomSource("english")

    // 添加体育潮流RSS源获取方法
    private fun getEntertainmentRssUrl() = RssSourceManager.getRandomSource("international")

    // 添加科技前沿RSS源获取方法
    private fun getTechnologyRssUrl() = RssSourceManager.getRandomSource("sports")

    fun getCachedEnglishNews(): List<RssItem> {
        return getNewsFromCache(KEY_ENGLISH_NEWS)
    }

    // 获取缓存的体育潮流新闻
    fun getCachedEntertainmentNews(): List<RssItem> {
        return getNewsFromCache(KEY_ENTERTAINMENT_NEWS)
    }

    // 获取缓存的科技前沿新闻
    fun getCachedTechnologyNews(): List<RssItem> {
        return getNewsFromCache(KEY_TECHNOLOGY_NEWS)
    }

    // 缓存有效期（30min）
    private val CACHE_VALIDITY_PERIOD = TimeUnit.MINUTES.toMillis(30)

    /**
     * 预加载所有新闻
     */
    fun preloadNews() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 检查缓存是否过期
                if (isCacheExpired()) {
                    Log.d(TAG, "缓存已过期，重新加载新闻")
                    // 加载国内新闻
                    val domesticNews = fetchRssNews(getDomesticRssUrl(), "国内新闻")
                    // 加载国际新闻
                    val internationalNews = fetchRssNews(getInternationalRssUrl(), "国际新闻")
                    // 加载体育新闻
                    val sportsNews = fetchRssNews(getSportsRssUrl(), "体育新闻")
                    // 加载体育潮流新闻
                    val entertainmentNews = fetchRssNews(getEntertainmentRssUrl(), "体育潮流")
                    // 加载科技前沿新闻
                    val technologyNews = fetchRssNews(getTechnologyRssUrl(), "科技前沿")

                    // 保存到缓存
                    saveNewsToCache(KEY_DOMESTIC_NEWS, domesticNews)
                    saveNewsToCache(KEY_ENTERTAINMENT_NEWS, entertainmentNews)
                    saveNewsToCache(KEY_TECHNOLOGY_NEWS, technologyNews)

                    // 更新最后更新时间
                    updateLastUpdateTime()

                    Log.d(TAG, "新闻预加载完成")
                } else {
                    Log.d(TAG, "使用缓存的新闻数据")
                }
            } catch (e: Exception) {
                Log.e(TAG, "预加载新闻失败", e)
            }
        }
    }

    // 在NewsPreloader中添加多源聚合方法
    fun fetchMultiSourceNews(category: String, maxSourcesCount: Int = 3): List<RssItem> {
        val allSources = when(category) {
            "domestic" -> RssSourceManager.domesticNewsSources
            "international" -> RssSourceManager.internationalNewsSources
            "sports" -> RssSourceManager.sportsNewsSources
            else -> RssSourceManager.domesticNewsSources
        }

        val aggregatedNews = mutableListOf<RssItem>()
        val sourcesToTry = allSources.shuffled().take(maxSourcesCount)

        for (rssUrl in sourcesToTry) {
            try {
                Log.d(TAG, "正在获取新闻源: $rssUrl")
                val news = fetchRssNews(rssUrl, getSourceName(rssUrl))
                if (news.isNotEmpty()) {
                    aggregatedNews.addAll(news.take(10)) // 每个源最多取10条
                    Log.d(TAG, "成功获取 ${news.size} 条新闻")
                }
            } catch (e: Exception) {
                Log.e(TAG, "获取新闻源失败: $rssUrl", e)
                // 继续尝试下一个源
            }
        }

        // 按发布时间排序，最新的在前
        return aggregatedNews.sortedByDescending { it.pubDate }
    }


    fun getSourceName(rssUrl: String): String {
        return when {
            rssUrl.contains("chinanews.com.cn") -> when {
                rssUrl.contains("scroll-news") -> "中国新闻网"
                rssUrl.contains("world") -> "中国新闻网国际"
                rssUrl.contains("sports") -> "中国新闻网体育"
                else -> "中国新闻网"
            }
            rssUrl.contains("huxiu.com") -> "虎嗅网"
            rssUrl.contains("163.com") -> when {
                rssUrl.contains("sports") -> "网易体育"
                else -> "网易新闻"
            }
            rssUrl.contains("people.com.cn") -> when {
                rssUrl.contains("politics") -> "人民网政治"
                rssUrl.contains("world") -> "人民网国际"
                rssUrl.contains("sports") -> "人民网体育"
                else -> "人民网"
            }
            rssUrl.contains("zhihu/daily") -> "知乎日报"
            rssUrl.contains("news.baidu.com") -> "百度新闻"
            rssUrl.contains("zaobao.com") -> "联合早报"
            rssUrl.contains("voachinese.com") -> "美国之音"
            rssUrl.contains("reuters.com") -> "路透社"
            rssUrl.contains("dw.com") -> "德国之声"
            rssUrl.contains("rfi.fr") -> "法广"
            rssUrl.contains("dongqiudi.com") -> "懂球帝"
            rssUrl.contains("zhibo8.cc") -> "直播吧"
            rssUrl.contains("sina.com.cn") -> "新浪体育"
            rssUrl.contains("qq.com") -> "腾讯体育"
            else -> "未知来源"
        }
    }

    /**
     * 获取缓存的国内新闻
     */
    fun getCachedDomesticNews(): List<RssItem> {
        return getNewsFromCache(KEY_DOMESTIC_NEWS)
    }

    /**
     * 获取缓存的国际新闻
     */


    /**
     * 检查缓存是否过期
     */
    private fun isCacheExpired(): Boolean {
        val lastUpdateTime = sharedPreferences.getLong(KEY_LAST_UPDATE, 0)
        val currentTime = System.currentTimeMillis()
        return currentTime - lastUpdateTime > CACHE_VALIDITY_PERIOD
    }

    /**
     * 更新最后更新时间
     */
    fun updateLastUpdateTime() {
        sharedPreferences.edit().putLong(KEY_LAST_UPDATE, System.currentTimeMillis()).apply()
    }

    /**
     * 从缓存中获取新闻
     */
    internal fun getNewsFromCache(key: String): List<RssItem> {
        val json = sharedPreferences.getString(key, null) ?: return emptyList()
        val type = object : TypeToken<List<RssItem>>() {}.type
        return gson.fromJson(json, type)
    }

    /**
     * 保存新闻到缓存
     */
    fun saveNewsToCache(key: String, news: List<RssItem>) {
        val newsJson = gson.toJson(news)
        sharedPreferences.edit().putString(key, newsJson).apply()
    }

    /**
     * 从RSS URL获取新闻
     */
    private fun fetchRssNews(rssUrl: String, source: String): List<RssItem> {

            val url = URL(rssUrl)
            val connection = url.openConnection()
            connection.connectTimeout = 10000 // 减少到10秒
            connection.readTimeout = 10000 // 减少到10秒

            val inputStream = connection.getInputStream()

            // 读取XML内容
            val xmlContent = inputStream.bufferedReader().use { it.readText() }

            // 清理XML内容，修复常见的格式问题
            val cleanedXml = cleanXmlContent(xmlContent)

            // 使用Rome库解析清理后的XML
            val input = com.rometools.rome.io.SyndFeedInput()
            input.setXmlHealerOn(true) // 启用XML修复功能
            val feed = input.build(com.rometools.rome.io.XmlReader(cleanedXml.byteInputStream()))

            val rssItems = mutableListOf<RssItem>()

            for (entry in feed.entries) {
                val title = entry.title ?: continue
                val link = entry.link ?: continue
                val description = entry.description?.value ?: ""
                val pubDate = entry.publishedDate ?: Date()

                // 提取图片URL
                val imageUrl = extractImageUrl(description)

                val rssItem = RssItem(
                    title = title,
                    link = link,
                    description = description,
                    pubDate = pubDate,
                    source = source,
                    imageUrl = imageUrl
                )

                rssItems.add(rssItem)
            }

            return rssItems

    }

    /**
     * 清理XML内容，修复常见的格式问题
     */
    private fun cleanXmlContent(xml: String): String {
        var result = xml

        // 修复常见的XML格式问题
        // 1. 处理未闭合的标签
        val tagPattern = "<([a-zA-Z0-9]+)[^>]*>([^<]*)</\\s*(?!\\1)[^>]+>".toRegex()
        result = result.replace(tagPattern) { matchResult ->
            val tagName = matchResult.groupValues[1]
            val content = matchResult.groupValues[2]
            "<$tagName>$content</$tagName>"
        }

        // 2. 处理特殊字符
        result = result.replace("&(?!(amp;|lt;|gt;|apos;|quot;))", "&amp;")

        // 3. 移除非法XML字符
        val illegalXmlChars = "[\u0000-\u0008\u000B\u000C\u000E-\u001F]".toRegex()
        result = result.replace(illegalXmlChars, "")

        return result
    }


    /**
     * 从HTML描述中提取图片URL
     */
    private fun extractImageUrl(description: String): String? {
        // 尝试多种图片提取模式

        // 1. 标准img标签模式
        val imgPattern = "<img[^>]+src\\s*=\\s*['\"]([^'\"]+)['\"][^>]*>".toRegex()
        val matchResult = imgPattern.find(description)
        if (matchResult != null) {
            return matchResult.groupValues[1]
        }

        // 2. 尝试查找URL格式的图片链接
        val urlPattern = "https?://[^\\s]+\\.(jpg|jpeg|png|gif|webp)[^\\s]*".toRegex(RegexOption.IGNORE_CASE)
        val urlMatch = urlPattern.find(description)
        if (urlMatch != null) {
            return urlMatch.value
        }

        // 3. 查找可能的图片链接属性
        val mediaPattern = "media:content[^>]+url\\s*=\\s*['\"]([^'\"]+)['\"][^>]*".toRegex()
        val mediaMatch = mediaPattern.find(description)
        if (mediaMatch != null) {
            return mediaMatch.groupValues[1]
        }

        return null
    }

    fun fetchRssNewsForViewModel(rssUrl: String, source: String): List<RssItem> {
        // 尝试使用提供的URL
        val news = fetchRssNews(rssUrl, source)
        if (news.isNotEmpty()) {
            return news
        }

        // 如果失败，尝试该分类的其他RSS源
        Log.d(TAG, "首选RSS源 $rssUrl 失败，尝试备用源")
        val category = when(source) {
            "国内新闻" -> "domestic"
            "国际新闻" -> "international"
            "体育新闻" -> "sports"
            else -> "domestic"
        }

        // 获取该分类的所有源（排除已尝试的）
        val allSources = when(category) {
            "domestic" -> RssSourceManager.domesticNewsSources
            "international" -> RssSourceManager.internationalNewsSources
            "sports" -> RssSourceManager.sportsNewsSources
            else -> RssSourceManager.domesticNewsSources
        }.filter { it != rssUrl }

        // 依次尝试其他源
        for (backupUrl in allSources) {
            try {
                Log.d(TAG, "尝试备用RSS源: $backupUrl")
                val backupNews = fetchRssNews(backupUrl, source)
                if (backupNews.isNotEmpty()) {
                    return backupNews
                }
            } catch (e: Exception) {
                Log.e(TAG, "备用RSS源 $backupUrl 也失败", e)
                // 继续尝试下一个
            }
        }

        // 所有源都失败，返回空列表
        return emptyList()
    }

    fun forceRefreshNews(callback: (Boolean) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "强制刷新新闻数据")
                // 加载国内新闻
                val domesticNews = fetchRssNews(getDomesticRssUrl(), "国内新闻")
                // 加载国际新闻
                val internationalNews = fetchRssNews(getInternationalRssUrl(), "国际新闻")
                // 加载体育新闻
                val sportsNews = fetchRssNews(getSportsRssUrl(), "体育新闻")

                // 保存到缓存
                saveNewsToCache(KEY_DOMESTIC_NEWS, domesticNews)

                // 更新最后更新时间
                updateLastUpdateTime()

                Log.d(TAG, "新闻强制刷新完成")

                // 回调通知刷新成功
                withContext(Dispatchers.Main) {
                    callback(true)
                }
            } catch (e: Exception) {
                Log.e(TAG, "强制刷新新闻失败", e)
                // 回调通知刷新失败
                withContext(Dispatchers.Main) {
                    callback(false)
                }
            }
        }
    }

    fun fetchEnglishNewsForViewModel(rssUrl: String, source: String): List<RssItem> {
        try {
            Log.d(TAG, "开始获取英文新闻: $rssUrl")
            val news = fetchEnglishRssNews(rssUrl, source)
            if (news.isNotEmpty()) {
                Log.d(TAG, "成功获取 ${news.size} 条英文新闻")
                return news
            }

            // 如果失败，尝试其他英文RSS源（不降级到中文源）
            Log.d(TAG, "首选英文RSS源失败，尝试其他英文源")
            val allEnglishSources = RssSourceManager.englishNewsSources.filter { it != rssUrl }

            for (backupUrl in allEnglishSources) {
                try {
                    Log.d(TAG, "尝试备用英文RSS源: $backupUrl")
                    val backupNews = fetchEnglishRssNews(backupUrl, RssSourceManager.getSourceName(backupUrl))
                    if (backupNews.isNotEmpty()) {
                        Log.d(TAG, "备用英文源成功获取 ${backupNews.size} 条新闻")
                        return backupNews
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "备用英文RSS源 $backupUrl 失败", e)
                }
            }

            // 所有英文源都失败，返回空列表（不返回中文缓存）
            Log.w(TAG, "所有英文RSS源都失败")
            return emptyList()

        } catch (e: Exception) {
            Log.e(TAG, "获取英文新闻异常", e)
            return emptyList()
        }
    }

    private fun fetchEnglishRssNews(rssUrl: String, source: String): List<RssItem> {
        try {
            val url = URL(rssUrl)
            val connection = url.openConnection()
            connection.connectTimeout = 15000 // 英文源可能需要更长时间
            connection.readTimeout = 15000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")

            val inputStream = connection.getInputStream()
            val xmlContent = inputStream.bufferedReader().use { it.readText() }
            val cleanedXml = cleanXmlContent(xmlContent)

            val input = com.rometools.rome.io.SyndFeedInput()
            input.setXmlHealerOn(true)
            val feed = input.build(com.rometools.rome.io.XmlReader(cleanedXml.byteInputStream()))

            val rssItems = mutableListOf<RssItem>()

            for (entry in feed.entries) {
                val title = entry.title ?: continue
                val link = entry.link ?: continue
                val description = entry.description?.value ?: ""
                val pubDate = entry.publishedDate ?: Date()
                val imageUrl = extractImageUrl(description)

                val rssItem = RssItem(
                    title = title,
                    link = link,
                    description = description,
                    pubDate = pubDate,
                    source = source,
                    imageUrl = imageUrl
                )

                rssItems.add(rssItem)
            }

            Log.d(TAG, "英文RSS解析完成，获取 ${rssItems.size} 条新闻")
            return rssItems

        } catch (e: Exception) {
            Log.e(TAG, "获取英文RSS新闻失败: $rssUrl", e)
            // 英文新闻失败时不返回中文缓存，直接返回空列表
            return emptyList()
        }
    }





    // 添加体育潮流新闻获取方法
    fun fetchEntertainmentNewsForViewModel(rssUrl: String, source: String): List<RssItem> {
        try {
            Log.d(TAG, "开始获取体育潮流新闻: $rssUrl")
            val url = URL(rssUrl)
            val connection = url.openConnection()
            connection.connectTimeout = 15000 // 增加超时时间到15秒
            connection.readTimeout = 15000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")

            val inputStream = connection.getInputStream()
            val xmlContent = inputStream.bufferedReader().use { it.readText() }
            val cleanedXml = cleanXmlContent(xmlContent)

            val input = com.rometools.rome.io.SyndFeedInput()
            input.setXmlHealerOn(true)
            val feed = input.build(com.rometools.rome.io.XmlReader(cleanedXml.byteInputStream()))

            val rssItems = mutableListOf<RssItem>()

            for (entry in feed.entries) {
                val title = entry.title ?: continue
                val link = entry.link ?: continue
                val description = entry.description?.value ?: ""
                val pubDate = entry.publishedDate ?: Date()
                val imageUrl = extractImageUrl(description)

                val rssItem = RssItem(
                    title = title,
                    link = link,
                    description = description,
                    pubDate = pubDate,
                    source = source,
                    imageUrl = imageUrl
                )

                rssItems.add(rssItem)
            }

            Log.d(TAG, "体育潮流RSS解析完成，获取 ${rssItems.size} 条新闻")
            return rssItems

        } catch (e: Exception) {
            Log.e(TAG, "获取体育潮流RSS新闻失败: $rssUrl", e)
            // 失败时返回空列表
            return emptyList()
        }
    }

    // 添加科技前沿新闻获取方法
    fun fetchTechnologyNewsForViewModel(rssUrl: String, source: String): List<RssItem> {
        try {
            Log.d(TAG, "开始获取科技前沿新闻: $rssUrl")
            val url = URL(rssUrl)
            val connection = url.openConnection()
            connection.connectTimeout = 15000 // 增加超时时间到15秒
            connection.readTimeout = 15000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")

            val inputStream = connection.getInputStream()
            val xmlContent = inputStream.bufferedReader().use { it.readText() }
            val cleanedXml = cleanXmlContent(xmlContent)

            val input = com.rometools.rome.io.SyndFeedInput()
            input.setXmlHealerOn(true)
            val feed = input.build(com.rometools.rome.io.XmlReader(cleanedXml.byteInputStream()))

            val rssItems = mutableListOf<RssItem>()

            for (entry in feed.entries) {
                val title = entry.title ?: continue
                val link = entry.link ?: continue
                val description = entry.description?.value ?: ""
                val pubDate = entry.publishedDate ?: Date()
                val imageUrl = extractImageUrl(description)

                val rssItem = RssItem(
                    title = title,
                    link = link,
                    description = description,
                    pubDate = pubDate,
                    source = source,
                    imageUrl = imageUrl
                )

                rssItems.add(rssItem)
            }

            Log.d(TAG, "科技前沿RSS解析完成，获取 ${rssItems.size} 条新闻")
            return rssItems

        } catch (e: Exception) {
            Log.e(TAG, "获取科技前沿RSS新闻失败: $rssUrl", e)
            // 失败时返回空列表
            return emptyList()
        }
    }

    fun fetchDomesticNewsForViewModel(rssUrl: String, source: String): List<RssItem> {
        try {
            Log.d(TAG, "开始获取国内新闻: $rssUrl")
            val url = URL(rssUrl)
            val connection = url.openConnection()
            connection.connectTimeout = 15000 // 增加超时时间到15秒
            connection.readTimeout = 15000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")

            val inputStream = connection.getInputStream()
            val xmlContent = inputStream.bufferedReader().use { it.readText() }
            val cleanedXml = cleanXmlContent(xmlContent)

            val input = com.rometools.rome.io.SyndFeedInput()
            input.setXmlHealerOn(true)
            val feed = input.build(com.rometools.rome.io.XmlReader(cleanedXml.byteInputStream()))

            val rssItems = mutableListOf<RssItem>()

            for (entry in feed.entries) {
                val title = entry.title ?: continue
                val link = entry.link ?: continue
                val description = entry.description?.value ?: ""
                val pubDate = entry.publishedDate ?: Date()
                val imageUrl = extractImageUrl(description)

                val rssItem = RssItem(
                    title = title,
                    link = link,
                    description = description,
                    pubDate = pubDate,
                    source = source,
                    imageUrl = imageUrl
                )

                rssItems.add(rssItem)
            }

            Log.d(TAG, "国内新闻RSS解析完成，获取 ${rssItems.size} 条新闻")
            return rssItems

        } catch (e: Exception) {
            Log.e(TAG, "获取国内新闻RSS失败: $rssUrl", e)
            // 失败时返回空列表
            return emptyList()
        }
    }


}