package com.example.whatsnews.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.whatsnews.R
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.Post
import com.example.whatsnews.util.SessionManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PostsAdapter(
    private var posts: List<Post> = emptyList(),
    private val onPostClickListener: (Post) -> Unit,
    private val onDeleteClickListener: ((Post) -> Unit)? = null
) : RecyclerView.Adapter<PostsAdapter.PostViewHolder>() {

    class PostViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titleTextView: TextView = view.findViewById(R.id.tv_post_title)
        val contentPreviewTextView: TextView = view.findViewById(R.id.tv_post_content_preview)
        val userNameTextView: TextView = view.findViewById(R.id.tv_user_name)
        val postTimeTextView: TextView = view.findViewById(R.id.tv_post_time)
        val commentCountTextView: TextView = view.findViewById(R.id.tv_comment_count)
        val viewCountTextView: TextView = view.findViewById(R.id.tv_view_count)
        val userAvatarImageView: ImageView = view.findViewById(R.id.iv_user_avatar)
        val deleteButton: ImageButton = view.findViewById(R.id.btn_delete_post)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_post, parent, false)
        return PostViewHolder(view)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = posts[position]
        val context = holder.itemView.context
        val dbHelper = UserDatabaseHelper(context)
        val sessionManager = SessionManager(context)
        val currentUserId = sessionManager.getUserId()

        holder.titleTextView.text = post.title
        holder.contentPreviewTextView.text = post.content.take(100) + if (post.content.length > 100) "..." else ""
        holder.userNameTextView.text = post.userName
        holder.commentCountTextView.text = post.commentCount.toString()
        holder.viewCountTextView.text = post.viewCount.toString()

        // 格式化时间
        holder.postTimeTextView.text = formatTimeAgo(post.postTime)

        // 加载用户头像
        try {
            // 尝试加载资源ID头像
            val avatarResId = dbHelper.getUserAvatarResId(post.userId)
            if (avatarResId > 0) {
                holder.userAvatarImageView.setImageResource(avatarResId)
            } else {
                // 尝试加载URI头像
                val avatarUri = dbHelper.getUserAvatarUri(post.userId)
                if (!avatarUri.isNullOrEmpty()) {
                    holder.userAvatarImageView.setImageURI(android.net.Uri.parse(avatarUri))
                } else {
                    // 如果没有头像，使用默认头像
                    holder.userAvatarImageView.setImageResource(R.drawable.default_avatar)
                }
            }
        } catch (e: Exception) {
            // 出错时使用默认头像
            holder.userAvatarImageView.setImageResource(R.drawable.default_avatar)
        }

        // 设置点击事件
        holder.itemView.setOnClickListener {
            onPostClickListener(post)
        }

        // 处理删除按钮的显示和点击事件
        if (onDeleteClickListener != null &&
            (sessionManager.isAdmin() || post.userId == currentUserId)) {
            holder.deleteButton.visibility = View.VISIBLE
            holder.deleteButton.setOnClickListener {
                onDeleteClickListener.invoke(post)
            }
        } else {
            holder.deleteButton.visibility = View.GONE
        }
    }

    override fun getItemCount() = posts.size

    fun updateData(newPosts: List<Post>) {
        val diffCallback = PostDiffCallback(posts, newPosts)
        val diffResult = DiffUtil.calculateDiff(diffCallback)

        posts = newPosts
        diffResult.dispatchUpdatesTo(this)
    }

    private class PostDiffCallback(private val oldList: List<Post>, private val newList: List<Post>) : DiffUtil.Callback() {
        override fun getOldListSize() = oldList.size
        override fun getNewListSize() = newList.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition].id == newList[newItemPosition].id
        }

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition] == newList[newItemPosition]
        }
    }

    private fun formatTimeAgo(date: Date): String {
        val now = Date()
        val seconds = (now.time - date.time) / 1000

        return when {
            seconds < 60 -> "刚刚"
            seconds < 3600 -> "${seconds / 60}分钟前"
            seconds < 86400 -> "${seconds / 3600}小时前"
            seconds < 604800 -> "${seconds / 86400}天前"
            else -> {
                val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                formatter.format(date)
            }
        }
    }
}