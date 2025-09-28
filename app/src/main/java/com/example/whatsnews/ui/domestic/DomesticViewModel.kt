package com.example.whatsnews.ui.domestic

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.whatsnews.model.RssItem
import com.example.whatsnews.util.NewsPreloader
import com.example.whatsnews.util.RssSourceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jdom2.input.SAXBuilder
import java.io.StringReader
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DomesticViewModel(application: Application) : AndroidViewModel(application) {

    private val _rssItems = MutableLiveData<List<RssItem>>()
    val rssItems: LiveData<List<RssItem>> = _rssItems

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val newsPreloader = NewsPreloader(application.applicationContext)
    private val TAG = "DomesticViewModel"

    private var filteredSources: Set<String>? = null
    private val PREF_FILTERED_SOURCES_DOMESTIC = "filtered_sources_domestic"

    // 获取所有可用的新闻源及其名称
    fun getAllSourcesWithNames(): List<Pair<String, String>> {
        val allSources = RssSourceManager.getAllSources("domestic")
        return allSources.map { url ->
            Pair(url, RssSourceManager.getSourceName(url))
        }
    }

    // 设置筛选的新闻源
    fun setFilteredSources(sources: Set<String>?) {
        filteredSources = sources
        // 保存到SharedPreferences
        val prefs = getApplication<Application>().getSharedPreferences("news_filter_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (sources == null) {
                remove(PREF_FILTERED_SOURCES_DOMESTIC)
            } else {
                putStringSet(PREF_FILTERED_SOURCES_DOMESTIC, sources)
            }
            apply()
        }
    }

    // 获取筛选的新闻源
    fun getFilteredSources(): Set<String>? {
        if (filteredSources == null) {
            // 从SharedPreferences加载
            val prefs = getApplication<Application>().getSharedPreferences("news_filter_prefs", Context.MODE_PRIVATE)
            filteredSources = prefs.getStringSet(PREF_FILTERED_SOURCES_DOMESTIC, null)
        }
        return filteredSources
    }


    // 添加分页相关变量
    private var currentPage = 0
    private var isLoadingMore = false
    private val pageSize = 10
    private var usedSources = mutableSetOf<String>()

    // 添加加载更多新闻的方法
    fun loadMoreNews() {
        if (isLoadingMore || _isLoading.value == true) {
            return // 防止重复加载
        }

        isLoadingMore = true
        Log.d(TAG, "开始加载更多国内新闻，当前页: $currentPage")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 获取下一批新闻源
                val allSources = RssSourceManager.getAllSources("domestic")
                val availableSources = allSources.filter { !usedSources.contains(it) }

                if (availableSources.isEmpty()) {
                    // 如果所有源都用过了，重置并重新开始
                    usedSources.clear()
                    currentPage = 0
                }

                // 尝试更多源，而不是只选择2个
                val sourcesToTry = availableSources.shuffled().take(3)
                val moreNews = mutableListOf<RssItem>()

                for (source in sourcesToTry) {
                    try {
                        val news = newsPreloader.fetchDomesticNewsForViewModel(source, RssSourceManager.getSourceName(source))
                        if (news.isNotEmpty()) {
                            moreNews.addAll(news.take(pageSize))
                            usedSources.add(source)
                            Log.d(TAG, "从国内源 $source 获取到 ${news.size} 条新闻")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "从国内源 $source 获取新闻失败", e)
                    }
                }

                withContext(Dispatchers.Main) {
                    if (moreNews.isNotEmpty()) {
                        // 去重并添加到现有列表
                        val currentItems = _rssItems.value ?: emptyList()
                        val existingLinks = currentItems.map { it.link }.toSet()
                        val newItems = moreNews.filter { !existingLinks.contains(it.link) }

                        if (newItems.isNotEmpty()) {
                            val updatedList = currentItems + newItems
                            _rssItems.value = updatedList
                            currentPage++
                            Log.d(TAG, "成功加载 ${newItems.size} 条新国内新闻，总数: ${updatedList.size}")
                        }
                    }
                    isLoadingMore = false
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载更多国内新闻失败", e)
                withContext(Dispatchers.Main) {
                    isLoadingMore = false
                    _error.value = "加载更多失败: ${e.message}"
                }
            }
        }
    }


    init {
        // 初始化时先加载缓存数据
        loadCachedNews()
    }

    private fun loadCachedNews() {
        val cachedNews = newsPreloader.getCachedDomesticNews()
        if (cachedNews.isNotEmpty()) {
            // 确保缓存的新闻项包含图片URL
            val newsWithImages = cachedNews.map { item ->
                if (item.imageUrl.isNullOrEmpty()) {
                    // 如果没有图片URL，尝试从描述中提取
                    val extractedImageUrl = extractImageUrl(item.description)
                    item.copy(imageUrl = extractedImageUrl)
                } else {
                    item
                }
            }
            _rssItems.value = newsWithImages
        }
    }


    fun loadRssNews() {
        _isLoading.value = true
        _error.value = null

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 先加载缓存
                val cachedNews = newsPreloader.getCachedDomesticNews()
                if (cachedNews.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _rssItems.value = cachedNews
                    }
                }

                // 获取所有源或筛选后的源
                val filteredSourcesList = getFilteredSources()?.toList()
                val allSources = if (filteredSourcesList.isNullOrEmpty()) {
                    RssSourceManager.getAllSources("domestic")
                } else {
                    filteredSourcesList
                }

                // 使用多源聚合获取新闻
                val freshNews = if (filteredSourcesList.isNullOrEmpty()) {
                    newsPreloader.fetchMultiSourceNews("domestic", 3)
                } else {
                    // 如果有筛选，则只从筛选的源获取新闻
                    val filteredNews = mutableListOf<RssItem>()
                    for (source in filteredSourcesList) {
                        try {
                            val news = newsPreloader.fetchDomesticNewsForViewModel(source, RssSourceManager.getSourceName(source))
                            if (news.isNotEmpty()) {
                                filteredNews.addAll(news)
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "从筛选源 $source 获取新闻失败", e)
                        }
                    }
                    filteredNews
                }

                if (freshNews.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _rssItems.value = freshNews
                        _isLoading.value = false
                    }
                    // 更新缓存
                    newsPreloader.saveNewsToCache(newsPreloader.KEY_DOMESTIC_NEWS, freshNews)
                    newsPreloader.updateLastUpdateTime()
                } else {
                    withContext(Dispatchers.Main) {
                        if (cachedNews.isEmpty()) {
                            _error.value = "获取新闻失败，请检查网络连接"
                        }
                        _isLoading.value = false
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载RSS新闻失败", e)
                withContext(Dispatchers.Main) {
                    _error.value = "加载新闻失败: ${e.message}"
                    _isLoading.value = false
                }
            }
        }
    }

    fun forceRefreshNews() {
        _isLoading.value = true
        _error.value = null

        // 获取筛选后的源或所有可用的国内RSS源
        val filteredSourcesList = getFilteredSources()?.toList()
        val allSources = if (filteredSourcesList.isNullOrEmpty()) {
            RssSourceManager.getAllSources("domestic")
        } else {
            filteredSourcesList
        }

        Log.d(TAG, "强制刷新国内新闻，尝试${if (filteredSourcesList.isNullOrEmpty()) "所有" else "筛选后的"}RSS源")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 尝试多个源，直到成功获取新闻
                var freshNews = emptyList<RssItem>()

                // 先尝试随机源或第一个筛选源
                val firstSource = if (filteredSourcesList.isNullOrEmpty()) {
                    RssSourceManager.getRandomSource("domestic")
                } else {
                    filteredSourcesList.first()
                }

                Log.d(TAG, "首先尝试国内源: $firstSource")
                freshNews = newsPreloader.fetchDomesticNewsForViewModel(firstSource, RssSourceManager.getSourceName(firstSource))

                // 如果第一个源失败，尝试其他源
                var attemptCount = 1
                val sourcesToTry = if (filteredSourcesList.isNullOrEmpty()) {
                    allSources.filter { it != firstSource }.shuffled()
                } else {
                    filteredSourcesList.filter { it != firstSource }
                }

                while (freshNews.isEmpty() && attemptCount <= sourcesToTry.size) {
                    val nextSource = sourcesToTry[attemptCount-1]
                    Log.d(TAG, "尝试备用国内RSS源 $attemptCount: $nextSource")
                    freshNews = newsPreloader.fetchDomesticNewsForViewModel(nextSource, RssSourceManager.getSourceName(nextSource))
                    attemptCount++
                }

                if (freshNews.isNotEmpty()) {
                    // 更新UI
                    withContext(Dispatchers.Main) {
                        _rssItems.value = freshNews
                        _isLoading.value = false
                        Log.d(TAG, "强制刷新成功，获取到 ${freshNews.size} 条国内新闻")
                    }

                    // 更新缓存
                    newsPreloader.saveNewsToCache(newsPreloader.KEY_DOMESTIC_NEWS, freshNews)
                    newsPreloader.updateLastUpdateTime()

                    // 重置分页状态
                    usedSources.clear()
                    currentPage = 0
                } else {
                    // 如果所有源都获取失败，尝试使用缓存数据
                    val cachedNews = newsPreloader.getCachedDomesticNews()
                    withContext(Dispatchers.Main) {
                        if (cachedNews.isNotEmpty()) {
                            _rssItems.value = cachedNews
                            _isLoading.value = false
                            _error.value = "获取最新国内新闻失败，显示缓存内容"
                        } else {
                            _error.value = "获取国内新闻失败，请检查网络连接"
                            _isLoading.value = false
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "强制刷新国内新闻失败", e)
                // 出现异常时尝试使用缓存数据
                val cachedNews = newsPreloader.getCachedDomesticNews()
                withContext(Dispatchers.Main) {
                    if (cachedNews.isNotEmpty()) {
                        _rssItems.value = cachedNews
                        _isLoading.value = false
                        _error.value = "获取最新国内新闻失败: ${e.message}，显示缓存内容"
                    } else {
                        _error.value = "加载国内新闻失败: ${e.message}"
                        _isLoading.value = false
                    }
                }
            }
        }
    }

    private fun extractImageUrl(description: String): String? {
        val imgPattern = "<img[^>]+src\\s*=\\s*['\"]([^'\"]+)['\"][^>]*>".toRegex()
        val matchResult = imgPattern.find(description)
        return matchResult?.groupValues?.get(1)
    }
}