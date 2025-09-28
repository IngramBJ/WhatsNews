package com.example.whatsnews

import android.content.Context
import android.os.Bundle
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
import com.example.whatsnews.adapter.CommentsAdapter
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.Comment
import com.example.whatsnews.model.Post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

class PostDetailActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: CommentsAdapter
    private lateinit var editTextComment: EditText
    private lateinit var buttonSubmit: Button
    private lateinit var dbHelper: UserDatabaseHelper
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var emptyView: View
    private lateinit var deleteButton: ImageButton

    private var currentUserId: Long = -1
    private var currentUserName: String = ""
    private var postId: Long = -1
    private var post: Post? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_post_detail)

        applyTheme()

        // 获取传递的帖子ID
        postId = intent.getLongExtra(EXTRA_POST_ID, -1)  // 使用常量而不是字符串
        if (postId == -1L) {
            Toast.makeText(this, "帖子ID错误", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // 获取当前用户信息
        val sharedPreferences = getSharedPreferences("WhatsNewsPrefs", Context.MODE_PRIVATE)
        currentUserId = sharedPreferences.getLong("userId", -1)
        currentUserName = sharedPreferences.getString("username", "") ?: ""

        dbHelper = UserDatabaseHelper(this)
        setupViews()
        setupRecyclerView()
        setupSwipeRefresh()
        loadPostDetails()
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
        // 初始化视图
        editTextComment = findViewById(R.id.et_comment_input)
        buttonSubmit = findViewById(R.id.btn_send_comment)
        emptyView = findViewById(R.id.empty_view)
        deleteButton = findViewById(R.id.btn_delete_post)

        lifecycleScope.launch(Dispatchers.IO) {
            val canDelete = dbHelper.canDeletePost(currentUserId, postId)
            withContext(Dispatchers.Main) {
                if (canDelete) {
                    deleteButton.visibility = View.VISIBLE
                    deleteButton.setOnClickListener {
                        showDeleteConfirmDialog()
                    }
                } else {
                    deleteButton.visibility = View.GONE
                }
            }
        }


        // 设置返回按钮点击事件
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        // 设置发送评论按钮点击事件
        buttonSubmit.setOnClickListener {
            submitComment()
        }

        // 如果未登录，禁用评论功能
        if (currentUserId == -1L) {
            editTextComment.isEnabled = false
            editTextComment.hint = "请先登录后再评论"
            buttonSubmit.isEnabled = false
        }
    }

    // 添加删除确认对话框方法
    private fun showDeleteConfirmDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("删除帖子")
            .setMessage("确定要删除这个帖子吗？此操作不可撤销。")
            .setPositiveButton("删除") { _, _ ->
                deletePost()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    // 添加删除帖子方法
    private fun deletePost() {
        lifecycleScope.launch(Dispatchers.IO) {
            val success = dbHelper.deletePost(postId)
            withContext(Dispatchers.Main) {
                if (success) {
                    Toast.makeText(this@PostDetailActivity, "帖子已删除", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK) // 设置结果，通知列表刷新
                    finish()
                } else {
                    Toast.makeText(this@PostDetailActivity, "删除失败，请重试", Toast.LENGTH_SHORT).show()
                }
            }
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

    private fun loadPostDetails() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val loadedPost = dbHelper.getPost(postId)
                withContext(Dispatchers.Main) {
                    if (loadedPost != null) {
                        post = loadedPost
                        displayPostDetails(loadedPost)
                    } else {
                        Toast.makeText(this@PostDetailActivity, "无法加载帖子信息", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@PostDetailActivity, "加载帖子时出错: ${e.message}", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun displayPostDetails(post: Post) {
        // 设置帖子详情
        findViewById<TextView>(R.id.tv_post_title).text = post.title
        findViewById<TextView>(R.id.tv_post_content).text = post.content
        findViewById<TextView>(R.id.tv_user_name).text = post.userName
        findViewById<TextView>(R.id.tv_comment_count).text = post.commentCount.toString()
        findViewById<TextView>(R.id.tv_view_count).text = post.viewCount.toString()

        // 格式化时间
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        findViewById<TextView>(R.id.tv_post_time).text = formatter.format(post.postTime)


        // 处理帖子图片
        val postImageView = findViewById<ImageView>(R.id.iv_post_image)
        if (!post.imageUri.isNullOrEmpty()) {
            try {
                postImageView.setImageURI(android.net.Uri.parse(post.imageUri))
                postImageView.visibility = View.VISIBLE
            } catch (e: Exception) {
                postImageView.visibility = View.GONE

            }
        } else {
            postImageView.visibility = View.GONE
        }

        // 加载用户头像
        val userAvatarImageView = findViewById<ImageView>(R.id.iv_user_avatar)
        try {
            // 尝试加载资源ID头像
            val avatarResId = dbHelper.getUserAvatarResId(post.userId)
            if (avatarResId > 0) {
                userAvatarImageView.setImageResource(avatarResId)
            } else {
                // 尝试加载URI头像
                val avatarUri = dbHelper.getUserAvatarUri(post.userId)
                if (!avatarUri.isNullOrEmpty()) {
                    userAvatarImageView.setImageURI(android.net.Uri.parse(avatarUri))
                } else {
                    // 如果没有头像，使用默认头像
                    userAvatarImageView.setImageResource(R.drawable.default_avatar)
                }
            }
        } catch (e: Exception) {
            // 出错时使用默认头像
            userAvatarImageView.setImageResource(R.drawable.default_avatar)
        }
    }

    private fun loadComments() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val comments = dbHelper.getPostComments(postId)
                withContext(Dispatchers.Main) {
                    adapter.updateData(comments)
                    swipeRefreshLayout.isRefreshing = false

                    // 显示或隐藏空状态视图
                    if (comments.isEmpty()) {
                        emptyView.visibility = View.VISIBLE
                        recyclerView.visibility = View.GONE
                    } else {
                        emptyView.visibility = View.GONE
                        recyclerView.visibility = View.VISIBLE
                        // 添加日志以确认评论数量
                        //Log.d("PostDetail", "加载了 ${comments.size} 条评论")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    swipeRefreshLayout.isRefreshing = false
                    Toast.makeText(this@PostDetailActivity, "加载评论时出错: ${e.message}", Toast.LENGTH_SHORT).show()
                    //Log.e("PostDetail", "加载评论出错", e)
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
            postId = postId,
            content = content
        )

        lifecycleScope.launch(Dispatchers.IO) {
            val id = dbHelper.addPostComment(comment)
            withContext(Dispatchers.Main) {
                if (id > 0) {
                    Toast.makeText(this@PostDetailActivity, "评论成功", Toast.LENGTH_SHORT).show()
                    editTextComment.text.clear()
                    // 确保UI更新
                    swipeRefreshLayout.isRefreshing = true
                    loadComments() // 重新加载评论列表
                } else {
                    Toast.makeText(this@PostDetailActivity, "评论失败，请重试", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    companion object {
        const val EXTRA_POST_ID = "post_id"
    }


}