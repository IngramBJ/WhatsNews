package com.example.whatsnews.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.whatsnews.MainActivity
import com.example.whatsnews.databinding.ActivityLoginBinding
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.util.SessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var dbHelper: UserDatabaseHelper
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化数据库帮助类和会话管理器
        dbHelper = UserDatabaseHelper(this)
        sessionManager = SessionManager(this)

        // 检查用户是否已登录
        if (sessionManager.isLoggedIn()) {
            // 已登录，直接进入主页面
            navigateToMainActivity()
            return
        }

        // 设置登录按钮点击事件
        binding.btnLogin.setOnClickListener {
            loginUser()
        }

        // 设置注册文本点击事件
        binding.tvRegister.setOnClickListener {
            // 跳转到注册页面
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loginUser() {
        try {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            // 验证输入
            if (username.isEmpty()) {
                binding.tilUsername.error = "请输入用户名"
                return
            } else {
                binding.tilUsername.error = null
            }

            if (password.isEmpty()) {
                binding.tilPassword.error = "请输入密码"
                return
            } else {
                binding.tilPassword.error = null
            }

            // 验证用户凭据
            val user = dbHelper.getUser(username, password)
            if (user != null) {
                try {
                    // 登录成功，更新最后登录时间
                    dbHelper.updateLastLoginTime(user.id, System.currentTimeMillis())

                    // 保存用户登录会话
                    sessionManager.createLoginSession(
                        user.id,
                        user.username ?: "用户",
                        user.email ?: "",
                        user.gender,
                        user.avatarResId,
                        user.avatarUri,
                        user.isAdmin  // 传递管理员状态
                    )

                    // 跳转到主页面
                    navigateToMainActivity()
                } catch (e: Exception) {
                    // 处理会话创建或导航过程中的异常
                    val errorMessage = e.message ?: "未知错误"
                    Toast.makeText(this, "登录过程中出错：$errorMessage", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            } else {
                // 登录失败
                Toast.makeText(this, "用户名或密码错误", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            // 捕获整个登录过程中的任何异常
            val errorMessage = e.message ?: "未知错误"
            Toast.makeText(this, "登录过程中出错：$errorMessage", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun navigateToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}