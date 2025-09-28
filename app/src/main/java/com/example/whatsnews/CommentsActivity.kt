package com.example.whatsnews

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.bumptech.glide.Glide
import com.example.whatsnews.adapter.CommentsAdapter
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.Comment
import com.example.whatsnews.model.RssItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CommentsActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: CommentsAdapter
    private lateinit var editTextComment: EditText
    private lateinit var buttonSubmit: Button
    private lateinit var dbHelper: UserDatabaseHelper
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout

    private var currentUserId: Long = -1
    private var currentUserName: String = ""
    private lateinit var newsLink: String
    private lateinit var newsTitle: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comments)

        applyTheme()


        // 获取传递的新闻信息
        newsLink = intent.getStringExtra(EXTRA_NEWS_LINK) ?: ""
        newsTitle = intent.getStringExtra(EXTRA_NEWS_TITLE) ?: ""
        val newsSource = intent.getStringExtra("news_source") ?: ""
        val newsImageUrl = intent.getStringExtra("news_image_url")

        findViewById<TextView>(R.id.tv_news_title).text = newsTitle
        findViewById<TextView>(R.id.tv_news_source).text = newsSource

        // 加载新闻图片
        val thumbnailImageView = findViewById<ImageView>(R.id.iv_news_thumbnail)
        if (!newsImageUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(newsImageUrl)
                .placeholder(R.drawable.news_placeholder)
                .error(R.drawable.news_placeholder)
                .into(thumbnailImageView)
        } else {
            thumbnailImageView.setImageResource(R.drawable.news_placeholder)
        }

        if (newsLink.isEmpty()) {
            Toast.makeText(this, "新闻链接错误", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // 设置ActionBar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        //supportActionBar?.title = "评论区"

        // 获取当前用户信息
        val sharedPreferences = getSharedPreferences("WhatsNewsPrefs", Context.MODE_PRIVATE)
        currentUserId = sharedPreferences.getLong("userId", -1)
        currentUserName = sharedPreferences.getString("username", "") ?: ""

        dbHelper = UserDatabaseHelper(this)
        setupViews()
        setupRecyclerView()
        setupSwipeRefresh()
        loadComments()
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
        editTextComment = findViewById(R.id.et_comment_input)
        buttonSubmit = findViewById(R.id.btn_send_comment)

        buttonSubmit.setOnClickListener {
            submitComment()
        }

        // 设置返回按钮点击事件
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        val newsCard = findViewById<androidx.cardview.widget.CardView>(R.id.news_card)
        newsCard.setOnClickListener {
            // 创建RssItem对象，包含必要的新闻信息
            val newsImageUrl = intent.getStringExtra("news_image_url")
            val newsSource = intent.getStringExtra("news_source") ?: ""
            val newsPubDate = intent.getLongExtra("news_pub_date", 0L)

            val rssItem = RssItem(
                title = newsTitle,
                link = newsLink,
                description = intent.getStringExtra("news_description") ?: "",
                source = newsSource,
                imageUrl = newsImageUrl,
                pubDate = if (newsPubDate > 0) java.util.Date(newsPubDate) else null
            )

            // 打开新闻详情页面
            val intent = NewsDetailActivity.newIntent(this, rssItem)
            startActivity(intent)
        }

        // 如果未登录，禁用评论功能
        if (currentUserId == -1L) {
            editTextComment.isEnabled = false
            editTextComment.hint = "请先登录后再评论"
            buttonSubmit.isEnabled = false
        }
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.rv_comments)
        adapter = CommentsAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        swipeRefreshLayout = findViewById(R.id.swipe_refresh_layout)
        swipeRefreshLayout.setOnRefreshListener {
            loadComments()
        }
        swipeRefreshLayout.setColorSchemeResources(
            R.color.primary_color,
            R.color.accent_color
        )
    }

    private fun loadComments() {
        // 使用协程在后台加载评论
        lifecycleScope.launch(Dispatchers.IO) {
            val comments = dbHelper.getNewsComments(newsLink)
            withContext(Dispatchers.Main) {
                adapter.updateData(comments)
                swipeRefreshLayout.isRefreshing = false

                // 显示或隐藏空状态视图
                val emptyView = findViewById<View>(R.id.empty_view)
                if (comments.isEmpty()) {
                    emptyView.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                } else {
                    emptyView.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                }
            }
        }
    }
    private fun submitComment() {
        val content = editTextComment.text.toString().trim()

        if (content.isEmpty()) {
            Toast.makeText(this, "请输入评论内容", Toast.LENGTH_SHORT).show()
            return
        }

        if (currentUserId == -1L) {
            Toast.makeText(this, "请先登录", Toast.LENGTH_SHORT).show()
            return
        }

        val comment = Comment(
            userId = currentUserId,
            userName = currentUserName,
            newsLink = newsLink,
            content = content
        )

        val result = dbHelper.addComment(comment)
        if (result > 0) {
            editTextComment.setText("")
            // 显示加载动画
            swipeRefreshLayout.isRefreshing = true
            loadComments() // 刷新评论列表
            Toast.makeText(this, "评论发表成功", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "评论发表失败", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        internal const val EXTRA_NEWS_LINK = "extra_news_link"
        internal const val EXTRA_NEWS_TITLE = "extra_news_title"

        fun newIntent(context: Context, rssItem: RssItem): Intent {
            return Intent(context, CommentsActivity::class.java).apply {
                putExtra(EXTRA_NEWS_LINK, rssItem.link)
                putExtra(EXTRA_NEWS_TITLE, rssItem.title)
            }
        }
    }
}