package com.example.whatsnews.ui.discussion

import com.example.whatsnews.R
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.whatsnews.CreatePostActivity
import com.example.whatsnews.PostDetailActivity
import com.example.whatsnews.adapter.PostsAdapter
import com.example.whatsnews.databinding.ActivityDiscussionBinding
import com.example.whatsnews.model.Post
import com.example.whatsnews.util.ThemeManager

class DiscussionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDiscussionBinding
    private lateinit var viewModel: DiscussionViewModel
    private lateinit var postsAdapter: PostsAdapter
    private lateinit var themeManager: ThemeManager

    companion object {
        private const val REQUEST_VIEW_POST = 1001
    }


    private var currentUserId: Long = -1
    private var currentUserName: String = ""


    override fun onCreate(savedInstanceState: Bundle?) {
        // 初始化主题
        themeManager = ThemeManager(this)
        themeManager.initializeTheme()

        super.onCreate(savedInstanceState)

        binding = ActivityDiscussionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 设置ActionBar
        setSupportActionBar(binding.toolbarDiscussion)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "灌水讨论"

        viewModel = ViewModelProvider(this).get(DiscussionViewModel::class.java)

        // 获取当前用户信息
        val sharedPreferences = getSharedPreferences("WhatsNewsPrefs", MODE_PRIVATE)
        currentUserId = sharedPreferences.getLong("userId", -1)
        currentUserName = sharedPreferences.getString("username", "") ?: ""

        setupRecyclerView()
        setupSwipeRefresh()
        setupFab()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        postsAdapter = PostsAdapter(
            emptyList(),
            { post -> openPostDetail(post) },
            null  // 添加 onDeleteClickListener 参数，设为 null 表示不在列表中显示删除按钮
        )
        binding.recyclerViewPosts.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = postsAdapter
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            viewModel.loadPosts()
        }
        binding.swipeRefreshLayout.setColorSchemeResources(
            R.color.primary_color,
            R.color.accent_color,
            R.color.purple_500,
            R.color.teal_200
        )
    }

    private fun setupFab() {
        binding.fabAddPost.setOnClickListener {
            if (currentUserId != -1L) {
                val intent = Intent(this, CreatePostActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(this, "请先登录后再发帖", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun observeViewModel() {
        viewModel.posts.observe(this) { posts ->
            postsAdapter.updateData(posts)
            binding.swipeRefreshLayout.isRefreshing = false

            // 显示或隐藏空状态视图
            if (posts.isEmpty()) {
                binding.emptyView.visibility = View.VISIBLE
                binding.recyclerViewPosts.visibility = View.GONE
            } else {
                binding.emptyView.visibility = View.GONE
                binding.recyclerViewPosts.visibility = View.VISIBLE
            }
        }

        viewModel.isLoading.observe(this) { isLoading ->
            binding.swipeRefreshLayout.isRefreshing = isLoading
        }

        viewModel.error.observe(this) { error ->
            error?.let {
                Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 修改openPostDetail方法
    private fun openPostDetail(post: Post) {
        val intent = Intent(this, PostDetailActivity::class.java).apply {
            putExtra(PostDetailActivity.EXTRA_POST_ID, post.id)
        }
        startActivityForResult(intent, REQUEST_VIEW_POST)
    }

    // 添加onActivityResult方法
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VIEW_POST && resultCode == RESULT_OK) {
            // 帖子被删除，刷新列表
            viewModel.loadPosts()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadPosts() // 每次恢复时刷新帖子列表
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) { // 修正为android.R.id.home
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }


}