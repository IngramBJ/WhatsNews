package com.example.whatsnews

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.whatsnews.model.RssItem
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.Locale

class NewsDetailActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var titleTextView: TextView
    private lateinit var sourceTextView: TextView
    private lateinit var timeTextView: TextView
    private lateinit var shareButton: FloatingActionButton

    companion object {
        private const val EXTRA_NEWS_TITLE = "extra_news_title"
        private const val EXTRA_NEWS_LINK = "extra_news_link"
        private const val EXTRA_NEWS_DESCRIPTION = "extra_news_description"
        private const val EXTRA_NEWS_SOURCE = "extra_news_source"
        private const val EXTRA_NEWS_PUB_DATE = "extra_news_pub_date"

        fun newIntent(context: Context, rssItem: RssItem): Intent {
            return Intent(context, NewsDetailActivity::class.java).apply {
                putExtra(EXTRA_NEWS_TITLE, rssItem.title)
                putExtra(EXTRA_NEWS_LINK, rssItem.link)
                putExtra(EXTRA_NEWS_DESCRIPTION, rssItem.description)
                putExtra(EXTRA_NEWS_SOURCE, rssItem.source)
                putExtra(EXTRA_NEWS_PUB_DATE, rssItem.pubDate?.time ?: 0)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_news_detail)

        // 设置工具栏
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "新闻详情"

        // 初始化视图
        titleTextView = findViewById(R.id.tv_news_title)
        sourceTextView = findViewById(R.id.tv_news_source)
        timeTextView = findViewById(R.id.tv_news_time)
        webView = findViewById(R.id.webview)
        shareButton = findViewById(R.id.fab_share)

        // 配置WebView
        setupWebView()

        // 获取传递的数据
        val title = intent.getStringExtra(EXTRA_NEWS_TITLE) ?: ""
        val link = intent.getStringExtra(EXTRA_NEWS_LINK) ?: ""
        val description = intent.getStringExtra(EXTRA_NEWS_DESCRIPTION) ?: ""
        val source = intent.getStringExtra(EXTRA_NEWS_SOURCE) ?: ""
        val pubDateMillis = intent.getLongExtra(EXTRA_NEWS_PUB_DATE, 0)

        // 设置标题和来源
        titleTextView.text = title
        sourceTextView.text = "来源：$source"

        // 格式化时间
        if (pubDateMillis > 0) {
            val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            timeTextView.text = formatter.format(pubDateMillis)
        } else {
            timeTextView.text = ""
        }

        // 加载内容
        loadContent(link, description)

        // 设置分享按钮
        shareButton.setOnClickListener {
            shareNews(title, link)
        }
    }

    private fun setupWebView() {
        // 配置WebView设置
        val webSettings = webView.settings
        webSettings.javaScriptEnabled = true
        webSettings.loadWithOverviewMode = true
        webSettings.useWideViewPort = true
        webSettings.setSupportZoom(true)
        webSettings.builtInZoomControls = true
        webSettings.displayZoomControls = false
        webSettings.cacheMode = WebSettings.LOAD_DEFAULT

        // 根据当前主题设置WebView背景
        setupWebViewTheme()

        // 设置WebViewClient
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false

                return when {
                    // 处理应用商店链接
                    url.startsWith("market://") || url.contains("play.google.com") -> {
                        openExternalLink(url)
                        true
                    }
                    // 处理自定义app scheme
                    url.matches(Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")) &&
                            !url.startsWith("http://") && !url.startsWith("https://") -> {
                        openExternalLink(url)
                        true
                    }
                    // 处理电话链接
                    url.startsWith("tel:") -> {
                        openExternalLink(url)
                        true
                    }
                    // 处理邮件链接
                    url.startsWith("mailto:") -> {
                        openExternalLink(url)
                        true
                    }
                    // 处理微信等社交应用链接
                    url.startsWith("weixin://") || url.startsWith("wechat://") -> {
                        openExternalLink(url)
                        true
                    }
                    // 对于普通的http/https链接，在WebView内打开
                    else -> {
                        false
                    }
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                applyWebViewTheme()
            }
        }
    }

    private fun openExternalLink(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            // 检查是否有应用可以处理这个Intent
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                // 如果没有应用可以处理，尝试在浏览器中打开
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                browserIntent.addCategory(Intent.CATEGORY_BROWSABLE)
                if (browserIntent.resolveActivity(packageManager) != null) {
                    startActivity(browserIntent)
                } else {
                    Toast.makeText(this, "未找到可以打开此链接的应用", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开链接: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // 添加辅助方法来判断是否为同域名
    private fun isSameDomain(url1: String, url2: String): Boolean {
        return try {
            val uri1 = Uri.parse(url1)
            val uri2 = Uri.parse(url2)
            uri1.host == uri2.host
        } catch (e: Exception) {
            false
        }
    }

    private fun setupWebViewTheme() {
        // 获取当前主题的背景色
        val typedValue = android.util.TypedValue()
        theme.resolveAttribute(R.attr.colorWebViewBackground, typedValue, true)
        val backgroundColor = typedValue.data

        // 设置WebView背景色
        webView.setBackgroundColor(backgroundColor)
    }

    private fun applyWebViewTheme() {
        // 检查当前是否为黑夜模式
        val currentNightMode = resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK
        val isDarkMode = currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES

        // 为WebView内容应用CSS样式
        val cssStyle = if (isDarkMode) {
            """
            <style>
                body { 
                    background-color: #1E1E1E !important; 
                    color: #FFFFFF !important; 
                }
                * { 
                    background-color: #1E1E1E !important; 
                    color: #FFFFFF !important; 
                }
                a { color: #BB86FC !important; }
                img { opacity: 0.8; }
            </style>
            """
        } else {
            """
            <style>
                body { 
                    background-color: #FFFFFF !important; 
                    color: #000000 !important; 
                }
            </style>
            """
        }

        // 注入CSS样式
        webView.evaluateJavascript(
            "javascript:(function() {" +
                    "var style = document.createElement('style');" +
                    "style.innerHTML = '$cssStyle';" +
                    "document.head.appendChild(style);" +
                    "})()", null
        )
    }


    private fun loadContent(link: String, description: String) {
        try {
            // 尝试直接加载链接
            webView.loadUrl(link)
        } catch (e: Exception) {
            // 如果加载链接失败，则显示描述内容
            val htmlContent = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <style>
                        body { font-family: Arial, sans-serif; line-height: 1.6; padding: 8px; }
                        img { max-width: 100%; height: auto; }
                    </style>
                </head>
                <body>
                    $description
                    <p><a href="$link">查看原文</a></p>
                </body>
                </html>
            """.trimIndent()
            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
        }
    }

    private fun shareNews(title: String, link: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n$link")
        }
        startActivity(Intent.createChooser(shareIntent, "分享新闻"))
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    // 处理返回按钮，如果WebView可以返回则返回上一页
    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}