package com.example.whatsnews

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.whatsnews.adapter.FavoritesAdapter
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.RssItem


class FavoritesActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: FavoritesAdapter
    private lateinit var dbHelper: UserDatabaseHelper
    private var currentUserId: Long = -1
    private lateinit var swipeRefreshLayout: androidx.swiperefreshlayout.widget.SwipeRefreshLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorites)

        applyTheme()

        // 设置ActionBar
        //supportActionBar?.setDisplayHomeAsUpEnabled(true)
        //supportActionBar?.title = "我的收藏"

        // 获取当前用户ID
        val sharedPreferences = getSharedPreferences("WhatsNewsPrefs", Context.MODE_PRIVATE)
        currentUserId = sharedPreferences.getLong("userId", -1)

        if (currentUserId == -1L) {
            Toast.makeText(this, "请先登录", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        dbHelper = UserDatabaseHelper(this)
        setupViews()
        setupRecyclerView()
        setupSwipeRefresh()
        loadFavorites()
    }

    private fun applyTheme() {
        // 检查当前是否为黑夜模式
        val currentNightMode = resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK
        val isDarkMode = currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES

        // 根据主题模式调整UI元素
        if (isDarkMode) {
            window.statusBarColor = resources.getColor(R.color.purple_700, theme)
        } else {
            window.statusBarColor = resources.getColor(R.color.purple_500, theme)
        }
    }

    private fun setupViews() {
        // 设置返回按钮点击事件
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.rv_favorites)  // 修正ID
        adapter = FavoritesAdapter(
            onItemClick = { favorite ->
                // 点击收藏项，打开新闻详情
                val rssItem = RssItem(
                    title = favorite.newsTitle,
                    link = favorite.newsLink,
                    description = favorite.newsDescription,
                    pubDate = favorite.newsPubDate,
                    imageUrl = favorite.newsImageUrl,
                    source = favorite.newsSource
                )
                val intent = NewsDetailActivity.newIntent(this, rssItem)
                startActivity(intent)
            },
            onRemoveClick = { favorite ->
                // 移除收藏
                dbHelper.removeFavorite(currentUserId, favorite.newsLink)
                loadFavorites() // 刷新列表
                Toast.makeText(this, "已取消收藏", Toast.LENGTH_SHORT).show()
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout)
        swipeRefreshLayout.setOnRefreshListener {
            loadFavorites()
        }
        swipeRefreshLayout.setColorSchemeResources(R.color.accent_color)
    }

    private fun loadFavorites() {
        val favorites = dbHelper.getUserFavorites(currentUserId)
        adapter.updateData(favorites)

        // 更新空视图状态
        val emptyView = findViewById<View>(R.id.empty_view)
        if (favorites.isEmpty()) {
            emptyView.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyView.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }

        // 停止刷新动画
        swipeRefreshLayout.isRefreshing = false
    }

    companion object {
        fun newIntent(context: Context): Intent {
            return Intent(context, FavoritesActivity::class.java)
        }
    }
}