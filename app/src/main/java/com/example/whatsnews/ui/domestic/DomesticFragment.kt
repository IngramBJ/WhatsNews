package com.example.whatsnews.ui.domestic

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.recyclerview.widget.RecyclerView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.whatsnews.CommentsActivity
import com.example.whatsnews.NewsDetailActivity
import com.example.whatsnews.R
import com.example.whatsnews.adapter.RssAdapter
import com.example.whatsnews.adapter.SourceFilterAdapter
import com.example.whatsnews.databinding.FragmentDomesticBinding
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.Favorite
import com.example.whatsnews.model.RssItem
import com.example.whatsnews.util.ThemeAwareFragment

class DomesticFragment : Fragment() , ThemeAwareFragment{

    private var _binding: FragmentDomesticBinding? = null
    private val binding get() = _binding!!
    internal lateinit var viewModel: DomesticViewModel
    private lateinit var rssAdapter: RssAdapter
    private val refreshTimeoutHandler = Handler(Looper.getMainLooper())
    private val REFRESH_TIMEOUT = 15000L // 15秒超时

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true) // 启用选项菜单
    }

    // 添加选项菜单创建和处理方法
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_entertainment, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_filter -> {
                showSourceFilterDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showSourceFilterDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_source_filter, null)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.recyclerViewSources)
        val titleTextView = dialogView.findViewById<TextView>(R.id.textViewTitle)
        val buttonSelectAll = dialogView.findViewById<Button>(R.id.buttonSelectAll)
        val buttonClearAll = dialogView.findViewById<Button>(R.id.buttonClearAll)
        val buttonCancel = dialogView.findViewById<Button>(R.id.buttonCancel)
        val buttonApply = dialogView.findViewById<Button>(R.id.buttonApply)

        titleTextView.text = "选择时事新闻源"

        // 设置RecyclerView
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))

        // 获取所有新闻源和当前筛选的新闻源
        val allSources = viewModel.getAllSourcesWithNames()
        val currentFilteredSources = viewModel.getFilteredSources() ?: emptySet()

        // 创建适配器数据
        val sourceItems = allSources.map { (url, name) ->
            SourceFilterAdapter.SourceItem(
                name = name,
                url = url,
                isSelected = currentFilteredSources.isEmpty() || currentFilteredSources.contains(url)
            )
        }

        // 创建适配器
        val adapter = SourceFilterAdapter(sourceItems) { _, _ -> }
        recyclerView.adapter = adapter

        // 创建对话框
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        // 设置按钮点击事件
        buttonSelectAll.setOnClickListener {
            adapter.selectAll()
        }

        buttonClearAll.setOnClickListener {
            adapter.clearAll()
        }

        buttonCancel.setOnClickListener {
            dialog.dismiss()
        }

        buttonApply.setOnClickListener {
            val selectedSources = adapter.getSelectedSources()
            if (selectedSources.isEmpty() || selectedSources.size == allSources.size) {
                // 如果没有选择任何源或选择了所有源，则清除筛选
                viewModel.setFilteredSources(null)
            } else {
                // 设置筛选的新闻源
                viewModel.setFilteredSources(selectedSources.toSet())
            }

            // 刷新新闻
            binding.swipeRefreshLayout.isRefreshing = true
            forceRefreshNewsWithTimeout()

            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onThemeChanged() {
        // 只更新UI元素，不重新加载数据
        val isDarkMode = resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES

        // 更新RecyclerView背景
        binding.recyclerViewNews.setBackgroundColor(
            resources.getColor(
                if (isDarkMode) R.color.background_color_dark else R.color.background_color,
                requireContext().theme
            )
        )

        // 更新SwipeRefreshLayout颜色
        binding.swipeRefreshLayout.setColorSchemeResources(
            R.color.primary_color
        )

        // 通知适配器刷新视图（不重新加载数据）
        rssAdapter.notifyDataSetChanged()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        viewModel = ViewModelProvider(this).get(DomesticViewModel::class.java)

        _binding = FragmentDomesticBinding.inflate(inflater, container, false)
        val root: View = binding.root

        // 初始化RecyclerView
        setupRecyclerView()

        // 设置观察者
        setupObservers()

        // 加载RSS新闻
        loadNewsWithTimeout()

        // 设置下拉刷新
        binding.swipeRefreshLayout.setOnRefreshListener {
            // 使用强制刷新而不是普通加载
            forceRefreshNewsWithTimeout()
        }

        return root
    }

    private fun forceRefreshNewsWithTimeout() {
        // 开始强制刷新
        viewModel.forceRefreshNews()

        // 设置超时处理
        refreshTimeoutHandler.removeCallbacksAndMessages(null)
        refreshTimeoutHandler.postDelayed({
            if (binding.swipeRefreshLayout.isRefreshing) {
                binding.swipeRefreshLayout.isRefreshing = false
                binding.progressBar.visibility = View.GONE
                Toast.makeText(context, "刷新超时，请检查网络连接后重试", Toast.LENGTH_SHORT).show()
            }
        }, REFRESH_TIMEOUT)
    }


    private fun loadNewsWithTimeout() {
        // 开始加载
        viewModel.loadRssNews()

        // 设置超时处理
        refreshTimeoutHandler.removeCallbacksAndMessages(null)
        refreshTimeoutHandler.postDelayed({
            if (binding.progressBar.visibility == View.VISIBLE) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(context, "加载超时，请检查网络连接后重试", Toast.LENGTH_SHORT).show()
            }
        }, REFRESH_TIMEOUT)
    }

    private fun setupRecyclerView() {
        rssAdapter = RssAdapter(
            onItemClick = { rssItem ->
                openNewsDetail(rssItem)
            },
            onFavoriteClick = { rssItem, isFavorite ->
                handleFavoriteClick(rssItem, isFavorite)
            },
            onCommentClick = { rssItem ->
                openComments(rssItem)
            }
        )

        binding.recyclerViewNews.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = rssAdapter

            // 添加滚动监听器以实现加载更多
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)
                    val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                    val visibleItemCount = layoutManager.childCount
                    val totalItemCount = layoutManager.itemCount
                    val firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition()

                    if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount
                        && firstVisibleItemPosition >= 0
                        && totalItemCount >= 20
                    ) {
                        viewModel.loadMoreNews()
                    }
                }
            })
        }
    }

    // 添加处理收藏点击的方法
    private fun handleFavoriteClick(rssItem: RssItem, isFavorite: Boolean) {
        val sharedPreferences = requireContext().getSharedPreferences("WhatsNewsPrefs", Context.MODE_PRIVATE)
        val userId = sharedPreferences.getLong("userId", -1)

        if (userId == -1L) {
            Toast.makeText(context, "请先登录", Toast.LENGTH_SHORT).show()
            return
        }

        val dbHelper = UserDatabaseHelper(requireContext())

        if (isFavorite) {
            // 添加收藏
            val favorite = Favorite(
                userId = userId,
                newsTitle = rssItem.title,
                newsLink = rssItem.link,
                newsDescription = rssItem.description,
                newsSource = rssItem.source,
                newsImageUrl = rssItem.imageUrl,
                newsPubDate = rssItem.pubDate
            )
            dbHelper.addFavorite(favorite)
            Toast.makeText(context, "已添加到收藏", Toast.LENGTH_SHORT).show()
        } else {
            // 取消收藏
            dbHelper.removeFavorite(userId, rssItem.link)
            Toast.makeText(context, "已取消收藏", Toast.LENGTH_SHORT).show()
        }
        rssAdapter.notifyDataSetChanged()
    }

    // 添加打开评论的方法
    private fun openComments(rssItem: RssItem) {
        val intent = Intent(context, CommentsActivity::class.java).apply {
            putExtra(CommentsActivity.EXTRA_NEWS_TITLE, rssItem.title)
            putExtra(CommentsActivity.EXTRA_NEWS_LINK, rssItem.link)
            // 其他参数保持不变
            putExtra("news_description", rssItem.description)
            putExtra("news_source", rssItem.source)
            putExtra("news_image_url", rssItem.imageUrl)
            putExtra("news_pub_date", rssItem.pubDate?.time ?: 0L)
        }
        startActivity(intent)
    }

    private fun setupObservers() {
        viewModel.rssItems.observe(viewLifecycleOwner) { items ->
            rssAdapter.updateItems(items)
            binding.textViewEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading && (rssAdapter.itemCount == 0)) View.VISIBLE else View.GONE
            if (!isLoading) {
                binding.swipeRefreshLayout.isRefreshing = false
                refreshTimeoutHandler.removeCallbacksAndMessages(null)
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            if (!error.isNullOrEmpty() && rssAdapter.itemCount == 0) {
                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                binding.textViewEmpty.visibility = View.VISIBLE
                binding.textViewEmpty.text = "无法加载新闻，请检查网络连接"
            }
        }
    }



    internal fun openNewsDetail(rssItem: RssItem) {
        try {
            // 使用内部详情页面代替浏览器
            val intent = NewsDetailActivity.newIntent(requireContext(), rssItem)
            startActivity(intent)
        } catch (e: Exception) {
            showError("无法打开新闻详情: ${e.message}")
        }
    }

    private fun showError(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        binding.textViewEmpty.text = message
        binding.textViewEmpty.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        refreshTimeoutHandler.removeCallbacksAndMessages(null)
        _binding = null
    }
}