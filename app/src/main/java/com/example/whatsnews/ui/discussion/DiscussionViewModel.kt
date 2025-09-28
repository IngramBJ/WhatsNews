package com.example.whatsnews.ui.discussion

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.Post

class DiscussionViewModel(application: Application) : AndroidViewModel(application) {

    private val dbHelper = UserDatabaseHelper(application)

    private val _posts = MutableLiveData<List<Post>>()
    val posts: LiveData<List<Post>> = _posts

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    init {
        loadPosts()
    }

    fun loadPosts() {
        _isLoading.value = true
        _error.value = null

        try {
            val allPosts = dbHelper.getAllPosts()
            _posts.value = allPosts
            _isLoading.value = false
        } catch (e: Exception) {
            _error.value = "加载帖子失败: ${e.message}"
            _isLoading.value = false
        }
    }

    fun addPost(userId: Long, userName: String, title: String, content: String): Long {
        val post = Post(
            userId = userId,
            userName = userName,
            title = title,
            content = content
        )

        val id = dbHelper.addPost(post)
        loadPosts() // 重新加载帖子列表
        return id
    }
}