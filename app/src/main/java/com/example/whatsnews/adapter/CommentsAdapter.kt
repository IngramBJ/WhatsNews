package com.example.whatsnews.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.whatsnews.R
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.Comment
import java.text.SimpleDateFormat
import java.util.Locale

class CommentsAdapter(
    private var comments: List<Comment> = emptyList()
) : RecyclerView.Adapter<CommentsAdapter.CommentViewHolder>() {

    class CommentViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val userNameTextView: TextView = view.findViewById(R.id.tv_user_name)
        val contentTextView: TextView = view.findViewById(R.id.tv_comment_content)
        val timeTextView: TextView = view.findViewById(R.id.tv_comment_time)
        val userAvatarImageView: ImageView = view.findViewById(R.id.iv_user_avatar) // 添加头像ImageView引用
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_comment, parent, false)
        return CommentViewHolder(view)
    }

    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        val comment = comments[position]
        val context = holder.itemView.context
        val dbHelper = UserDatabaseHelper(context)

        holder.userNameTextView.text = comment.userName
        holder.contentTextView.text = comment.content

        // 格式化时间
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        holder.timeTextView.text = formatter.format(comment.commentTime)

        // 加载用户头像
        try {
            // 尝试加载资源ID头像
            val avatarResId = dbHelper.getUserAvatarResId(comment.userId)
            if (avatarResId > 0) {
                holder.userAvatarImageView.setImageResource(avatarResId)
            } else {
                // 尝试加载URI头像
                val avatarUri = dbHelper.getUserAvatarUri(comment.userId)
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
    }

    override fun getItemCount() = comments.size

    fun updateData(newComments: List<Comment>) {
        val diffCallback = CommentDiffCallback(comments, newComments)
        val diffResult = DiffUtil.calculateDiff(diffCallback)

        comments = newComments
        diffResult.dispatchUpdatesTo(this)
    }

    private class CommentDiffCallback(private val oldList: List<Comment>, private val newList: List<Comment>) : DiffUtil.Callback() {
        override fun getOldListSize() = oldList.size
        override fun getNewListSize() = newList.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition].id == newList[newItemPosition].id
        }

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldList[oldItemPosition] == newList[newItemPosition]
        }
    }
}