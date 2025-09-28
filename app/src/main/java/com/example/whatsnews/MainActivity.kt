package com.example.whatsnews

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.navigation.NavigationView
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import androidx.drawerlayout.widget.DrawerLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import com.example.whatsnews.auth.LoginActivity
import com.example.whatsnews.databinding.ActivityMainBinding
import com.example.whatsnews.ProfileActivity
import com.example.whatsnews.ui.discussion.DiscussionActivity
import com.example.whatsnews.ui.domestic.DomesticFragment
import com.example.whatsnews.ui.english.EnglishFragment
import com.example.whatsnews.ui.entertainment.EntertainmentFragment
import com.example.whatsnews.ui.technology.TechnologyFragment
import com.example.whatsnews.util.CircleTransform
import com.example.whatsnews.util.SessionManager
import com.example.whatsnews.util.ThemeAwareFragment
import com.example.whatsnews.util.ThemeManager

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var themeManager: ThemeManager

    override fun onCreate(savedInstanceState: Bundle?) {
        // 在setContentView之前初始化主题
        themeManager = ThemeManager(this)
        themeManager.initializeTheme()

        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化会话管理器
        sessionManager = SessionManager(this)

        setSupportActionBar(binding.appBarMain.toolbar)

        binding.appBarMain.fab.setOnClickListener { view ->
            Snackbar.make(view, "Replace with your own action", Snackbar.LENGTH_LONG)
                .setAction("Action", null)
                .setAnchorView(R.id.fab).show()
        }
        val drawerLayout: DrawerLayout = binding.drawerLayout
        val navView: NavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)

        // 更新导航配置，包含新的导航项
        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.nav_domestic, R.id.nav_international, R.id.nav_sports,  R.id.nav_english
            ), drawerLayout
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)

        // 设置导航头部用户信息
        setupNavigationHeader()

        //收藏点击事件
        navView.menu.findItem(R.id.nav_favorites).setOnMenuItemClickListener {
            val intent = Intent(this, FavoritesActivity::class.java)
            startActivity(intent)
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        navView.menu.findItem(R.id.nav_discussion).setOnMenuItemClickListener {
            val intent = Intent(this, DiscussionActivity::class.java)
            startActivity(intent)
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        navView.menu.findItem(R.id.nav_developer).setOnMenuItemClickListener {
            val intent = Intent(this, DeveloperActivity::class.java)
            startActivity(intent)
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        // 设置退出登录点击事件
        navView.menu.findItem(R.id.nav_logout).setOnMenuItemClickListener {
            // 清除会话
            sessionManager.clearSession()

            // 跳转到登录页面
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            true
        }

        // 设置左上角导航按钮点击事件
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.appBarMain.toolbar.setNavigationOnClickListener {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                drawerLayout.openDrawer(GravityCompat.START)
            }
        }


        binding.appBarMain.fab.setOnClickListener { view ->
            // 获取当前显示的Fragment
            val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment_content_main)
            val currentFragment = navHostFragment?.childFragmentManager?.fragments?.get(0)

            when (currentFragment) {
                is DomesticFragment -> openRandomNews(currentFragment)
                is EnglishFragment -> openRandomNews(currentFragment)
                is EntertainmentFragment -> openRandomNews(currentFragment)
                is TechnologyFragment -> openRandomNews(currentFragment)
                else -> {
                    Snackbar.make(view, "请先进入新闻页面", Snackbar.LENGTH_LONG)
                        .setAction("Action", null)
                        .setAnchorView(R.id.fab).show()
                }
            }
        }

    }


    private fun <T> openRandomNews(fragment: T) where T : Fragment {
        try {
            when (fragment) {
                is DomesticFragment -> {
                    val items = fragment.viewModel.rssItems.value
                    if (!items.isNullOrEmpty()) {
                        val randomItem = items.random()
                        fragment.openNewsDetail(randomItem)
                    } else {
                        Toast.makeText(this, "当前没有可用的新闻", Toast.LENGTH_SHORT).show()
                    }
                }
                is EnglishFragment -> {
                    val items = fragment.viewModel.rssItems.value
                    if (!items.isNullOrEmpty()) {
                        val randomItem = items.random()
                        fragment.openNewsDetail(randomItem)
                    } else {
                        Toast.makeText(this, "当前没有可用的新闻", Toast.LENGTH_SHORT).show()
                    }
                }
                is EntertainmentFragment -> {
                    val items = fragment.viewModel.rssItems.value
                    if (!items.isNullOrEmpty()) {
                        val randomItem = items.random()
                        fragment.openNewsDetail(randomItem)
                    } else {
                        Toast.makeText(this, "当前没有可用的新闻", Toast.LENGTH_SHORT).show()
                    }
                }
                is TechnologyFragment -> {
                    val items = fragment.viewModel.rssItems.value
                    if (!items.isNullOrEmpty()) {
                        val randomItem = items.random()
                        fragment.openNewsDetail(randomItem)
                    } else {
                        Toast.makeText(this, "当前没有可用的新闻", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开随机新闻: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }




    private fun setupNavigationHeader() {
        val headerView = binding.navView.getHeaderView(0)
        val tvUsername = headerView.findViewById<TextView>(R.id.nav_header_username)
        val tvEmail = headerView.findViewById<TextView>(R.id.textView)
        tvUsername.text = sessionManager.getUsername() ?: "用户"
        tvEmail.text = sessionManager.getEmail() ?: ""

        // 设置头像
        val ivAvatar = headerView.findViewById<ImageView>(R.id.imageView)
        setupAvatar(ivAvatar)

        // 设置头像点击事件
        ivAvatar.setOnClickListener {
            try {
                val intent = Intent(this, ProfileActivity::class.java)
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "无法打开个人资料: ${e.message}", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
    }

    private fun setupAvatar(ivAvatar: ImageView) {
        // 设置头像大小
        val layoutParams = ivAvatar.layoutParams
        layoutParams.width = resources.getDimensionPixelSize(R.dimen.nav_header_avatar_size_small)
        layoutParams.height = resources.getDimensionPixelSize(R.dimen.nav_header_avatar_size_small)
        ivAvatar.layoutParams = layoutParams

        try {
            val avatarResId = sessionManager.getAvatarResId()
            if (avatarResId != 0) {
                ivAvatar.setImageResource(avatarResId)
                CircleTransform.transform(ivAvatar)
            } else {
                val avatarUri = sessionManager.getAvatarUri()
                if (!avatarUri.isNullOrEmpty()) {
                    try {
                        val uri = Uri.parse(avatarUri)
                        ivAvatar.setImageURI(uri)
                        CircleTransform.transform(ivAvatar)
                    } catch (e: Exception) {
                        ivAvatar.setImageResource(R.drawable.default_avatar)
                        CircleTransform.transform(ivAvatar)
                    }
                } else {
                    ivAvatar.setImageResource(R.drawable.default_avatar)
                    CircleTransform.transform(ivAvatar)
                }
            }
        } catch (e: Exception) {
            ivAvatar.setImageResource(R.drawable.default_avatar)
            CircleTransform.transform(ivAvatar)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_theme -> {
                showThemeDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showThemeDialog() {
        val themes = arrayOf(
            getString(R.string.theme_light),
            getString(R.string.theme_dark),
            getString(R.string.theme_system)
        )

        val currentTheme = themeManager.getCurrentTheme()

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.theme_dialog_title))
            .setSingleChoiceItems(themes, currentTheme) { dialog, which ->
                if (currentTheme != which) {
                    themeManager.setTheme(which)
                    dialog.dismiss()

                    // 更新状态栏和导航栏颜色
                    updateSystemBarsColor()

                    // 更新当前视图而不是重新创建Activity
                    updateViewsForTheme()
                } else {
                    dialog.dismiss()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    // 添加更新系统栏颜色的方法
    private fun updateSystemBarsColor() {
        val isDarkMode = themeManager.isNightMode()
        if (isDarkMode) {
            window.statusBarColor = resources.getColor(R.color.purple_700, theme)
        } else {
            window.statusBarColor = resources.getColor(R.color.purple_500, theme)
        }
    }

    // 添加更新视图的方法
    private fun updateViewsForTheme() {
        // 更新导航视图
        val navView = binding.navView
        val headerView = navView.getHeaderView(0)

        // 更新主内容区域背景色
        binding.appBarMain.contentMain.root.setBackgroundColor(
            resources.getColor(
                if (themeManager.isNightMode()) R.color.background_color_dark else R.color.background_color,
                theme
            )
        )

        // 通知所有Fragment更新UI
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment_content_main)
        navHostFragment?.childFragmentManager?.fragments?.forEach { fragment ->
            if (fragment is ThemeAwareFragment) {
                fragment.onThemeChanged()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }

    override fun onResume() {
        super.onResume()
        // 刷新导航栏中的头像
        try {
            val headerView = binding.navView.getHeaderView(0)
            val ivAvatar = headerView.findViewById<ImageView>(R.id.imageView)
            val tvUsername = headerView.findViewById<TextView>(R.id.nav_header_username)
            val tvEmail = headerView.findViewById<TextView>(R.id.textView)

            tvUsername.text = sessionManager.getUsername() ?: "用户"
            tvEmail.text = sessionManager.getEmail() ?: ""

            ivAvatar.setImageDrawable(null)
            setupAvatar(ivAvatar)
        } catch (e: Exception) {
            // 忽略异常
        }
    }
}