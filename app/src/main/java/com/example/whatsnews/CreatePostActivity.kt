package com.example.whatsnews

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.Post

class CreatePostActivity : AppCompatActivity() {

    private lateinit var etPostTitle: EditText
    private lateinit var etPostContent: EditText
    private lateinit var btnPublish: Button
    private lateinit var btnSelectImage: Button
    private lateinit var btnRemoveImage: Button
    private lateinit var ivPostImage: ImageView
    private lateinit var dbHelper: UserDatabaseHelper

    private var currentUserId: Long = -1
    private var currentUserName: String = ""
    private var selectedImageUri: Uri? = null

    // 图片选择结果处理
    private val pickImage = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                selectedImageUri = uri
                ivPostImage.setImageURI(uri)
                ivPostImage.visibility = View.VISIBLE
                btnRemoveImage.visibility = View.VISIBLE
            }
        }
    }

    // 权限请求结果处理
    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            openGallery()
        } else {
            Toast.makeText(this, "需要存储权限才能选择图片", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_post)

        // 获取当前用户信息
        val sharedPreferences = getSharedPreferences("WhatsNewsPrefs", Context.MODE_PRIVATE)
        currentUserId = sharedPreferences.getLong("userId", -1)
        currentUserName = sharedPreferences.getString("username", "") ?: ""

        if (currentUserId == -1L) {
            Toast.makeText(this, "请先登录后再发帖", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        dbHelper = UserDatabaseHelper(this)
        setupViews()
    }

    private fun setupViews() {
        etPostTitle = findViewById(R.id.et_post_title)
        etPostContent = findViewById(R.id.et_post_content)
        btnPublish = findViewById(R.id.btn_publish)
        btnSelectImage = findViewById(R.id.btn_select_image)
        btnRemoveImage = findViewById(R.id.btn_remove_image)
        ivPostImage = findViewById(R.id.iv_post_image)

        // 设置返回按钮
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        // 设置选择图片按钮
        btnSelectImage.setOnClickListener {
            checkPermissionAndOpenGallery()
        }

        // 设置移除图片按钮
        btnRemoveImage.setOnClickListener {
            selectedImageUri = null
            ivPostImage.setImageURI(null)
            ivPostImage.visibility = View.GONE
            btnRemoveImage.visibility = View.GONE
        }

        // 设置发布按钮
        btnPublish.setOnClickListener {
            publishPost()
        }
    }

    private fun checkPermissionAndOpenGallery() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED) {
            // 请求权限
            requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else {
            // 已有权限，打开相册
            openGallery()
        }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        pickImage.launch(intent)
    }

    private fun publishPost() {
        val title = etPostTitle.text.toString().trim()
        val content = etPostContent.text.toString().trim()

        if (title.isEmpty()) {
            Toast.makeText(this, "请输入帖子标题", Toast.LENGTH_SHORT).show()
            return
        }

        if (content.isEmpty()) {
            Toast.makeText(this, "请输入帖子内容", Toast.LENGTH_SHORT).show()
            return
        }

        val post = Post(
            userId = currentUserId,
            userName = currentUserName,
            title = title,
            content = content,
            imageUri = selectedImageUri?.toString()
        )

        val id = dbHelper.addPost(post)
        if (id > 0) {
            Toast.makeText(this, "发布成功", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, "发布失败，请重试", Toast.LENGTH_SHORT).show()
        }
    }
}