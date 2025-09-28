package com.example.whatsnews.auth

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.whatsnews.databinding.ActivityRegisterBinding
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.User

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var dbHelper: UserDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化数据库帮助类
        dbHelper = UserDatabaseHelper(this)

        // 设置返回按钮点击事件
        binding.ivBack.setOnClickListener {
            finish()
        }

        // 设置注册按钮点击事件
        binding.btnRegister.setOnClickListener {
            registerUser()
        }

        // 设置登录文本点击事件
        binding.tvLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerUser() {
        val username = binding.etUsername.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        // 验证输入
        if (!validateInput(username, email, password, confirmPassword)) {
            return
        }

        // 检查用户名是否已存在
        if (dbHelper.isUsernameExists(username)) {
            binding.tilUsername.error = "用户名已存在"
            return
        }

        // 检查邮箱是否已存在
        if (dbHelper.isEmailExists(email)) {
            binding.tilEmail.error = "邮箱已被注册"
            return
        }

        // 创建用户对象
        val user = User(
            username = username,
            email = email,
            password = password
        )

        // 添加用户到数据库
        val userId = dbHelper.addUser(user)
        if (userId > 0) {
            // 注册成功
            Toast.makeText(this, "注册成功，请登录", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            // 注册失败
            Toast.makeText(this, "注册失败，请重试", Toast.LENGTH_SHORT).show()
        }
    }

    private fun validateInput(
        username: String,
        email: String,
        password: String,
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

        // 验证密码
        if (password.isEmpty()) {
            binding.tilPassword.error = "请输入密码"
            isValid = false
        } else if (password.length < 6) {
            binding.tilPassword.error = "密码长度不能少于6个字符"
            isValid = false
        } else {
            binding.tilPassword.error = null
        }

        // 验证确认密码
        if (confirmPassword.isEmpty()) {
            binding.tilConfirmPassword.error = "请确认密码"
            isValid = false
        } else if (confirmPassword != password) {
            binding.tilConfirmPassword.error = "两次输入的密码不一致"
            isValid = false
        } else {
            binding.tilConfirmPassword.error = null
        }

        return isValid
    }
}