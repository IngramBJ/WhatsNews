package com.example.whatsnews

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AlphaAnimation
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.whatsnews.auth.LoginActivity
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.User
import com.example.whatsnews.util.NewsPreloader
import com.example.whatsnews.util.SessionManager
import kotlin.random.Random

class SplashActivity : AppCompatActivity() {

    private lateinit var splashImageView: ImageView
    private lateinit var rootView: View
    private var isNavigating = false // 添加标志防止重复导航
    private lateinit var newsPreloader: NewsPreloader

    // 启动图片资源数组
    private val splashImages = arrayOf(
        R.drawable.splash_image_1,
        R.drawable.splash_image_2,
        R.drawable.splash_image_3,
        R.drawable.splash_image_4
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        splashImageView = findViewById(R.id.iv_splash)
        rootView = findViewById(android.R.id.content)

        // 初始化新闻预加载器
        newsPreloader = NewsPreloader(applicationContext)

        // 随机选择一张启动图片
        val randomIndex = Random.nextInt(splashImages.size)
        splashImageView.setImageResource(splashImages[randomIndex])

        // 创建闪动动画效果
        val fadeIn = AlphaAnimation(0.3f, 1.0f)
        fadeIn.duration = 2000 // 2秒

        // 应用动画
        splashImageView.startAnimation(fadeIn)

        // 检查网络连接
        if (isNetworkAvailable()) {
            // 使用强制刷新而不是预加载
            newsPreloader.forceRefreshNews { success ->
                // 可以在这里处理刷新结果
            }
        }

        // 延迟2秒后直接跳转，不使用淡出动画
        Handler(Looper.getMainLooper()).postDelayed({
            // 直接检查登录状态并跳转，不使用淡出动画
            if (!isNavigating) {
                isNavigating = true
                checkLoginStatusAndNavigate()
            }
        }, 2000) // 2秒

        setupAdminUser()
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun checkLoginStatusAndNavigate() {
        val sessionManager = SessionManager(this)
        // 检查用户是否已登录
        if (sessionManager.isLoggedIn()) {
            // 已登录，直接跳转到主界面
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        } else {
            // 未登录，跳转到登录界面
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }
        // 结束当前活动
        finish()

        // 使用更平滑的过渡动画
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun setupAdminUser() {
        val dbHelper = UserDatabaseHelper(this)

        // 检查用户名为"admin"的用户是否存在
        if (dbHelper.isUsernameExists("admin")) {
            // 如果存在，将其设置为管理员
            dbHelper.setUserAsAdmin("admin")
        } else {
            // 如果不存在，创建一个管理员用户
            val adminUser = User(
                username = "admin",
                email = "342252808@qq.com",
                password = "luyibo0223",
                isAdmin = true
            )
            dbHelper.addUser(adminUser)
        }
    }
}