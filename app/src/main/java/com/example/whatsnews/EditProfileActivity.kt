package com.example.whatsnews

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Patterns
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.whatsnews.databinding.ActivityEditProfileBinding
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.util.ImageUtils
import com.example.whatsnews.util.SessionManager

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private lateinit var dbHelper: UserDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private var selectedImageUri: Uri? = null
    private var selectedAvatarResId: Int = 0

    // 图片选择结果处理
    private val pickImage = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data: Intent? = result.data
            if (data != null) {
                val originalUri = data.data
                if (originalUri != null) {
                    // 显示加载提示
                    Toast.makeText(this, "正在处理图片...", Toast.LENGTH_SHORT).show()

                    // 在后台线程处理图片
                    Thread {
                        // 处理图片并获取处理后的URI
                        val processedUri = ImageUtils.processAvatarImage(this, originalUri, sessionManager.getUserId())

                        // 在UI线程更新界面
                        runOnUiThread {
                            if (processedUri != null) {
                                // 清除ImageView当前的图像
                                binding.ivAvatar.setImageDrawable(null)

                                // 设置处理后的图片并强制刷新
                                binding.ivAvatar.setImageURI(null)
                                binding.ivAvatar.setImageURI(processedUri)
                                selectedImageUri = processedUri
                                selectedAvatarResId = 0 // 清除默认头像选择

                                // 添加处理完成的提示
                                Toast.makeText(this, "处理完成", Toast.LENGTH_SHORT).show()
                            } else {
                                // 处理失败，显示错误信息
                                Toast.makeText(this, "图片处理失败，请选择其他图片", Toast.LENGTH_SHORT).show()
                                binding.ivAvatar.setImageResource(R.drawable.default_avatar)
                                selectedAvatarResId = R.drawable.default_avatar
                                selectedImageUri = null
                            }
                        }
                    }.start()
                }
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化工具栏
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        // 初始化数据库帮助类和会话管理器
        dbHelper = UserDatabaseHelper(this)
        sessionManager = SessionManager(this)

        // 加载用户信息
        loadUserProfile()

        // 设置头像编辑按钮点击事件
        binding.ivEditAvatar.setOnClickListener {
            showAvatarSelectionDialog()
        }

        // 设置保存按钮点击事件
        binding.btnSaveChanges.setOnClickListener {
            saveUserProfile()
        }

        // 设置工具栏返回按钮点击事件
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun loadUserProfile() {
        // 从SessionManager获取用户信息
        binding.etUsername.setText(sessionManager.getUsername())
        binding.etEmail.setText(sessionManager.getEmail())

        val gender = sessionManager.getGender()
        when (gender) {
            "男" -> binding.rbMale.isChecked = true
            "女" -> binding.rbFemale.isChecked = true
            "其他" -> binding.rbOther.isChecked = true
        }

        // 加载用户当前头像
        val avatarResId = sessionManager.getAvatarResId()
        if (avatarResId != 0) {
            // 如果有保存的资源ID，使用资源ID设置头像
            binding.ivAvatar.setImageResource(avatarResId)
            selectedAvatarResId = avatarResId
        } else {
            // 尝试从URI加载头像
            val avatarUri = sessionManager.getAvatarUri()
            if (!avatarUri.isNullOrEmpty()) {
                try {
                    val uri = Uri.parse(avatarUri)
                    binding.ivAvatar.setImageURI(uri)
                    selectedImageUri = uri
                } catch (e: Exception) {
                    // 如果URI无效，使用默认头像
                    binding.ivAvatar.setImageResource(R.drawable.default_avatar)
                    selectedAvatarResId = R.drawable.default_avatar
                }
            } else {
                // 如果没有设置头像，使用默认头像
                binding.ivAvatar.setImageResource(R.drawable.default_avatar)
                selectedAvatarResId = R.drawable.default_avatar
            }
        }
    }

    private fun showAvatarSelectionDialog() {
        val options = arrayOf("选择默认头像", "从相册选择")
        AlertDialog.Builder(this)
            .setTitle("选择头像")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showDefaultAvatarDialog()
                    1 -> openGallery()
                }
            }
            .show()
    }

    private fun showDefaultAvatarDialog() {
        val defaultAvatars = arrayOf(
            R.drawable.avatar001,
            R.drawable.avatar002,
            R.drawable.avatar003,
            R.drawable.avatar004
        )

        // 创建自定义对话框布局
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_avatar_selection, null)
        val avatarViews = arrayOf(
            dialogView.findViewById<ImageView>(R.id.iv_avatar1),
            dialogView.findViewById<ImageView>(R.id.iv_avatar2),
            dialogView.findViewById<ImageView>(R.id.iv_avatar3),
            dialogView.findViewById<ImageView>(R.id.iv_avatar4)
        )

        // 先创建对话框
        val dialog = AlertDialog.Builder(this)
            .setTitle("选择默认头像")
            .setView(dialogView)
            .create()

        // 设置默认头像
        for (i in defaultAvatars.indices) {
            avatarViews[i].setImageResource(defaultAvatars[i])
            avatarViews[i].setOnClickListener {
                selectedAvatarResId = defaultAvatars[i]
                binding.ivAvatar.setImageResource(selectedAvatarResId)
                selectedImageUri = null // 清除自定义头像选择
                dialog.dismiss()
            }
        }

        // 显示对话框
        dialog.show()
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        pickImage.launch(intent)
    }

    private fun saveUserProfile() {
        try {
            val userId = sessionManager.getUserId()
            val username = binding.etUsername.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val currentPassword = binding.etCurrentPassword.text.toString().trim()
            val newPassword = binding.etNewPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmNewPassword.text.toString().trim()

            // 获取性别
            val gender = when {
                binding.rbMale.isChecked -> "男"
                binding.rbFemale.isChecked -> "女"
                binding.rbOther.isChecked -> "其他"
                else -> ""
            }

            // 验证输入
            if (!validateInput(username, email, currentPassword, newPassword, confirmPassword)) {
                return
            }

            // 验证当前密码（如果需要更改密码）
            if (currentPassword.isNotEmpty() && newPassword.isNotEmpty()) {
                if (!dbHelper.verifyUserPassword(userId, currentPassword)) {
                    binding.tilCurrentPassword.error = "当前密码不正确"
                    return
                }
            }

            if (username != sessionManager.getUsername() && dbHelper.isUsernameExists(username)) {
                binding.tilUsername.error = "该用户名已被注册"
                return
            }

            // 使用事务来确保所有操作要么全部成功，要么全部失败
            val db = dbHelper.writableDatabase
            db.beginTransaction()

            try {
                // 1. 更新用户基本信息
                val updateProfileResult = dbHelper.updateUserProfileWithoutClosing(db, userId, username, email, gender)

                // 2. 如果需要，更新密码
                var passwordUpdated = false
                if (currentPassword.isNotEmpty() && newPassword.isNotEmpty()) {
                    // 更新密码
                    val updatePasswordResult = dbHelper.updateUserPasswordWithoutClosing(db, userId, newPassword)
                    passwordUpdated = updatePasswordResult > 0
                }

                // 3. 更新头像
                var avatarUpdated = false
                if (selectedAvatarResId != 0) {
                    // 直接在数据库中更新头像资源ID
                    val updateAvatarResult = dbHelper.updateUserAvatarResIdWithoutClosing(db, userId, selectedAvatarResId)
                    avatarUpdated = updateAvatarResult > 0
                } else if (selectedImageUri != null) {
                    // 直接在数据库中更新头像URI
                    val updateUriResult = dbHelper.updateUserAvatarUriWithoutClosing(db, userId, selectedImageUri.toString())
                    avatarUpdated = updateUriResult > 0
                }

                // 如果所有操作都成功，提交事务
                if (updateProfileResult > 0) {
                    db.setTransactionSuccessful()

                    // 4. 更新会话中的用户信息（在事务成功后）
                    sessionManager.updateUserInfo(username, email, gender)

                    // 如果头像已更新，也更新会话中的头像信息
                    if (selectedAvatarResId != 0) {
                        sessionManager.saveAvatarResId(selectedAvatarResId)
                    } else if (selectedImageUri != null) {
                        sessionManager.saveAvatarUri(selectedImageUri.toString())
                    }

                    // 显示成功消息
                    val message = when {
                        passwordUpdated && avatarUpdated -> "个人信息、密码和头像已更新"
                        passwordUpdated -> "个人信息和密码已更新"
                        avatarUpdated -> "个人信息和头像已更新"
                        else -> "个人信息已更新"
                    }

                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

                    // 设置结果并关闭
                    setResult(Activity.RESULT_OK)
                    finish()
                } else {
                    Toast.makeText(this, "更新失败，请重试", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                // 记录异常
                e.printStackTrace()
                Toast.makeText(this, "保存失败: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                // 无论成功还是失败，都结束事务
                db.endTransaction()
            }
        } catch (e: Exception) {
            // 捕获任何可能的异常
            e.printStackTrace()
            Toast.makeText(this, "发生错误: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun validateInput(
        username: String,
        email: String,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Boolean {
        var isValid = true

        // 验证用户名
        if (username.isEmpty()) {
            binding.tilUsername.error = "请输入用户名"
            isValid = false
        } else if (username.length < 3) {
            binding.tilUsername.error = "用户名长度不能少于3个字符"
            isValid = false
        } else {
            binding.tilUsername.error = null
        }

        // 验证邮箱
        if (email.isEmpty()) {
            binding.tilEmail.error = "请输入邮箱"
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "请输入有效的邮箱地址"
            isValid = false
        } else {
            binding.tilEmail.error = null
        }

        // 如果用户想要更改密码，验证密码
        if (currentPassword.isNotEmpty() || newPassword.isNotEmpty() || confirmPassword.isNotEmpty()) {
            // 验证当前密码
            if (currentPassword.isEmpty()) {
                binding.tilCurrentPassword.error = "请输入当前密码"
                isValid = false
            } else {
                binding.tilCurrentPassword.error = null
            }

            // 验证新密码
            if (newPassword.isEmpty()) {
                binding.tilNewPassword.error = "请输入新密码"
                isValid = false
            } else if (newPassword.length < 6) {
                binding.tilNewPassword.error = "密码长度不能少于6个字符"
                isValid = false
            } else {
                binding.tilNewPassword.error = null
            }

            // 验证确认密码
            if (confirmPassword.isEmpty()) {
                binding.tilConfirmNewPassword.error = "请确认新密码"
                isValid = false
            } else if (confirmPassword != newPassword) {
                binding.tilConfirmNewPassword.error = "两次输入的密码不一致"
                isValid = false
            } else {
                binding.tilConfirmNewPassword.error = null
            }
        }

        return isValid
    }
}