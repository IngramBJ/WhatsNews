package com.example.whatsnews.ui.technology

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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class TechnologyViewModel(application: Application) : AndroidViewModel(application) {

    private val _rssItems = MutableLiveData<List<RssItem>>()
    val rssItems: LiveData<List<RssItem>> = _rssItems

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val newsPreloader = NewsPreloader(application.applicationContext)
    private val TAG = "TechnologyViewModel"

    private var filteredSources: Set<String>? = null
    private val PREF_FILTERED_SOURCES_TECHNOLOGY = "filtered_sources_technology"

    // 获取所有可用的新闻源及其名称
    fun getAllSourcesWithNames(): List<Pair<String, String>> {
        val allSources = RssSourceManager.getAllSources("sports")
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
                remove(PREF_FILTERED_SOURCES_TECHNOLOGY)
            } else {
                putStringSet(PREF_FILTERED_SOURCES_TECHNOLOGY, sources)
            }
            apply()
        }
    }

    // 获取筛选的新闻源
    fun getFilteredSources(): Set<String>? {
        if (filteredSources == null) {
            // 从SharedPreferences加载
            val prefs = getApplication<Application>().getSharedPreferences("news_filter_prefs", Context.MODE_PRIVATE)
            filteredSources = prefs.getStringSet(PREF_FILTERED_SOURCES_TECHNOLOGY, null)
        }
        return filteredSources
    }

    // 添加分页相关变量
    private var currentPage = 0
    private var isLoadingMore = false
    private val pageSize = 10
    private var usedSources = mutableSetOf<String>()

    // 初始化方法
    init {
        // 初始化时先加载缓存数据
        loadCachedNews()
    }

    internal fun loadCachedNews() {
        val cachedNews = newsPreloader.getCachedTechnologyNews()
        if (cachedNews.isNotEmpty()) {
            _rssItems.value = cachedNews
            Log.d(TAG, "加载缓存科技前沿新闻: ${cachedNews.size} 条")
        }
    }

    fun loadRssNews() {
        _isLoading.value = true
        _error.value = null

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 先加载缓存
                val cachedNews = newsPreloader.getCachedTechnologyNews()
                if (cachedNews.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _rssItems.value = cachedNews
                    }
                }

                // 获取所有源或筛选后的源
                val filteredSourcesList = getFilteredSources()?.toList()
                val allSources = if (filteredSourcesList.isNullOrEmpty()) {
                    RssSourceManager.getAllSources("sports")
                } else {
                    filteredSourcesList
                }
                val allNews = mutableListOf<RssItem>()

                // 并发尝试前3个源或筛选后的源
                val firstBatch = if (filteredSourcesList.isNullOrEmpty()) {
                    allSources.shuffled().take(3)
                } else {
                    filteredSourcesList.take(minOf(3, filteredSourcesList.size))
                }

                val deferredResults = firstBatch.map { source ->
                    async {
                        try {
                            newsPreloader.fetchTechnologyNewsForViewModel(source, RssSourceManager.getSourceName(source))
                        } catch (e: Exception) {
                            Log.e(TAG, "源 $source 失败: ${e.message}")
                            emptyList<RssItem>()
                        }
                    }
                }

                // 等待所有并发请求完成（最多10秒）
                val results = withTimeoutOrNull(10000) {
                    deferredResults.awaitAll()
                } ?: emptyList()

                results.forEach { news ->
                    if (news.isNotEmpty()) {
                        allNews.addAll(news)
                    }
                }

                // 如果前3个源都失败，再尝试剩余源
                if (allNews.isEmpty() && !filteredSourcesList.isNullOrEmpty() && filteredSourcesList.size > 3) {
                    val remainingSources = filteredSourcesList.drop(3)
                    for (source in remainingSources) {
                        try {
                            val news = newsPreloader.fetchTechnologyNewsForViewModel(source, RssSourceManager.getSourceName(source))
                            if (news.isNotEmpty()) {
                                allNews.addAll(news)
                                break // 获取到新闻就停止
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "备用源 $source 失败: ${e.message}")
                        }
                    }
                } else if (allNews.isEmpty() && filteredSourcesList.isNullOrEmpty()) {
                    val remainingSources = allSources.drop(3)
                    for (source in remainingSources) {
                        try {
                            val news = newsPreloader.fetchTechnologyNewsForViewModel(source, RssSourceManager.getSourceName(source))
                            if (news.isNotEmpty()) {
                                allNews.addAll(news)
                                break // 获取到新闻就停止
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "备用源 $source 失败: ${e.message}")
                        }
                    }
                }

                withContext(Dispatchers.Main) {
                    if (allNews.isNotEmpty()) {
                        val uniqueNews = allNews.distinctBy { it.link }
                        val sortedNews = uniqueNews.sortedByDescending { it.pubDate }
                        _rssItems.value = sortedNews

                        // 更新缓存
                        newsPreloader.saveNewsToCache(newsPreloader.KEY_TECHNOLOGY_NEWS, sortedNews)
                        newsPreloader.updateLastUpdateTime()
                    } else if (cachedNews.isEmpty()) {
                        _error.value = "暂无可用的科技前沿新闻"
                    }
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载科技前沿新闻失败", e)
                withContext(Dispatchers.Main) {
                    val cachedNews = newsPreloader.getCachedTechnologyNews()
                    if (cachedNews.isEmpty()) {
                        _error.value = "加载失败: ${e.message}"
                    }
                    _isLoading.value = false
                }
            }
        }
    }

    fun forceRefreshNews() {
        _isLoading.value = true
        _error.value = null

        // 获取筛选后的源或所有可用的科技RSS源
        val filteredSourcesList = getFilteredSources()?.toList()
        val allSources = if (filteredSourcesList.isNullOrEmpty()) {
            RssSourceManager.getAllSources("sports")
        } else {
            filteredSourcesList
        }

        Log.d(TAG, "强制刷新科技新闻，尝试${if (filteredSourcesList.isNullOrEmpty()) "所有" else "筛选后的"}RSS源")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 尝试多个源，直到成功获取新闻
                var freshNews = emptyList<RssItem>()

                // 先尝试随机源或第一个筛选源
                val firstSource = if (filteredSourcesList.isNullOrEmpty()) {
                    RssSourceManager.getRandomSource("sports")
                } else {
                    filteredSourcesList.first()
                }

                Log.d(TAG, "首先尝试科技源: $firstSource")
                freshNews = newsPreloader.fetchTechnologyNewsForViewModel(firstSource, RssSourceManager.getSourceName(firstSource))

                // 如果第一个源失败，尝试其他源
                var attemptCount = 1
                val sourcesToTry = if (filteredSourcesList.isNullOrEmpty()) {
                    allSources.filter { it != firstSource }.shuffled()
                } else {
                    filteredSourcesList.filter { it != firstSource }
                }

                while (freshNews.isEmpty() && attemptCount <= sourcesToTry.size) {
                    val nextSource = sourcesToTry[attemptCount-1]
                    Log.d(TAG, "尝试备用科技RSS源 $attemptCount: $nextSource")
                    freshNews = newsPreloader.fetchTechnologyNewsForViewModel(nextSource, RssSourceManager.getSourceName(nextSource))
                    attemptCount++
                }

                if (freshNews.isNotEmpty()) {
                    // 更新UI
                    withContext(Dispatchers.Main) {
                        _rssItems.value = freshNews
                        _isLoading.value = false
                        Log.d(TAG, "强制刷新成功，获取到 ${freshNews.size} 条科技新闻")
                    }

                    // 更新缓存
                    newsPreloader.saveNewsToCache(newsPreloader.KEY_TECHNOLOGY_NEWS, freshNews)
                    newsPreloader.updateLastUpdateTime()

                    // 重置分页状态
                    usedSources.clear()
                    currentPage = 0
                } else {
                    // 如果所有源都获取失败，尝试使用缓存数据
                    val cachedNews = newsPreloader.getCachedTechnologyNews()
                    withContext(Dispatchers.Main) {
                        if (cachedNews.isNotEmpty()) {
                            _rssItems.value = cachedNews
                            _isLoading.value = false
                            _error.value = "获取最新科技新闻失败，显示缓存内容"
                        } else {
                            _error.value = "获取科技新闻失败，请检查网络连接"
                            _isLoading.value = false
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "强制刷新科技新闻失败", e)
                // 出现异常时尝试使用缓存数据
                val cachedNews = newsPreloader.getCachedTechnologyNews()
                withContext(Dispatchers.Main) {
                    if (cachedNews.isNotEmpty()) {
                        _rssItems.value = cachedNews
                        _isLoading.value = false
                        _error.value = "获取最新科技新闻失败: ${e.message}，显示缓存内容"
                    } else {
                        _error.value = "加载科技新闻失败: ${e.message}"
                        _isLoading.value = false
                    }
                }
            }
        }
    }

    fun loadMoreNews() {
        if (isLoadingMore || _isLoading.value == true) {
            return
        }

        isLoadingMore = true
        Log.d(TAG, "开始加载更多科技前沿新闻，当前页: $currentPage")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val allSources = RssSourceManager.getAllSources("sports")
                val availableSources = allSources.filter { !usedSources.contains(it) }

                if (availableSources.isEmpty()) {
                    usedSources.clear()
                    currentPage = 0
                }

                // 尝试更多源，而不是只选择2个
                val sourcesToTry = availableSources.shuffled().take(3)
                val moreNews = mutableListOf<RssItem>()

                for (source in sourcesToTry) {
                    try {
                        val news = newsPreloader.fetchTechnologyNewsForViewModel(source, RssSourceManager.getSourceName(source))
                        if (news.isNotEmpty()) {
                            moreNews.addAll(news.take(pageSize))
                            usedSources.add(source)
                            Log.d(TAG, "从科技前沿源 $source 获取到 ${news.size} 条新闻")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "从科技前沿源 $source 获取新闻失败", e)
                    }
                }

                withContext(Dispatchers.Main) {
                    if (moreNews.isNotEmpty()) {
                        val currentItems = _rssItems.value ?: emptyList()
                        val existingLinks = currentItems.map { it.link }.toSet()
                        val newItems = moreNews.filter { !existingLinks.contains(it.link) }

                        if (newItems.isNotEmpty()) {
                            val updatedList = currentItems + newItems
                            _rssItems.value = updatedList
                            currentPage++
                            Log.d(TAG, "成功加载 ${newItems.size} 条新科技前沿新闻，总数: ${updatedList.size}")
                        }
                    }
                    isLoadingMore = false
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载更多科技前沿新闻失败", e)
                withContext(Dispatchers.Main) {
                    isLoadingMore = false
                    _error.value = "加载更多失败: ${e.message}"
                }
            }
        }
    }
}