package com.example.whatsnews

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.whatsnews.databinding.ActivityProfileBinding
import com.example.whatsnews.util.SessionManager

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var sessionManager: SessionManager
    private val EDIT_PROFILE_REQUEST = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化会话管理器
        sessionManager = SessionManager(this)

        // 设置工具栏
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        // 加载用户信息
        loadUserInfo()

        // 设置头像点击事件（放大查看）
        binding.ivAvatar.setOnClickListener {
            // 这里可以添加查看大图的逻辑
        }

        // 设置修改个人信息按钮点击事件
        binding.btnEditProfile.setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            startActivityForResult(intent, EDIT_PROFILE_REQUEST)
        }

        // 设置工具栏返回按钮点击事件
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun loadUserInfo() {
        // 从SessionManager获取用户信息并显示
        binding.tvUsername.text = sessionManager.getUsername() ?: "用户"
        binding.tvEmail.text = sessionManager.getEmail() ?: ""

        // 加载用户头像
        val avatarResId = sessionManager.getAvatarResId()
        if (avatarResId != 0) {
            // 如果有保存的资源ID，使用资源ID设置头像
            binding.ivAvatar.setImageResource(avatarResId)
        } else {
            // 尝试从URI加载头像
            val avatarUri = sessionManager.getAvatarUri()
            if (!avatarUri.isNullOrEmpty()) {
                try {
                    val uri = Uri.parse(avatarUri)
                    // 清除当前图像并重新设置，确保刷新
                    binding.ivAvatar.setImageURI(null)
                    binding.ivAvatar.setImageURI(uri)
                } catch (e: Exception) {
                    // 如果URI无效，使用默认头像
                    binding.ivAvatar.setImageResource(R.drawable.default_avatar)
                }
            } else {
                // 如果没有设置头像，使用默认头像
                binding.ivAvatar.setImageResource(R.drawable.default_avatar)
            }
        }
    }

    // 处理从编辑页面返回的结果
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == EDIT_PROFILE_REQUEST && resultCode == Activity.RESULT_OK) {
            // 编辑成功，刷新用户信息
            loadUserInfo()
        }
    }

    // 当从编辑页面返回时刷新数据
    override fun onResume() {
        super.onResume()
        loadUserInfo()
    }
}