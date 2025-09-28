package com.example.whatsnews.adapter

import android.content.Context
import android.content.SharedPreferences
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.whatsnews.R
import com.example.whatsnews.db.UserDatabaseHelper
import com.example.whatsnews.model.RssItem
import java.text.SimpleDateFormat
import java.util.Locale

class RssAdapter(
    private var rssItems: List<RssItem> = emptyList(),
    private val onItemClick: (RssItem) -> Unit,
    private val onFavoriteClick: (RssItem, Boolean) -> Unit,
    private val onCommentClick: (RssItem) -> Unit
) : RecyclerView.Adapter<RssAdapter.RssViewHolder>() {

    private lateinit var dbHelper: UserDatabaseHelper
    private lateinit var sharedPreferences: SharedPreferences
    private var currentUserId: Long = -1

    class RssViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titleTextView: TextView = view.findViewById(R.id.tv_news_title)
        val sourceTextView: TextView = view.findViewById(R.id.tv_news_source)
        val timeTextView: TextView = view.findViewById(R.id.tv_news_time)
        val thumbnailImageView: ImageView = view.findViewById(R.id.iv_news_thumbnail)
        val favoriteButton: ImageButton = view.findViewById(R.id.btn_favorite)
        val commentButton: ImageButton = view.findViewById(R.id.btn_comment)
        val commentCountTextView: TextView = view.findViewById(R.id.tv_comment_count)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RssViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_news, parent, false)

        // 初始化数据库和用户信息
        if (!::dbHelper.isInitialized) {
            dbHelper = UserDatabaseHelper(parent.context)
            sharedPreferences = parent.context.getSharedPreferences("WhatsNewsPrefs", Context.MODE_PRIVATE)
            currentUserId = sharedPreferences.getLong("userId", -1)
        }

        return RssViewHolder(view)
    }

    override fun onBindViewHolder(holder: RssViewHolder, position: Int) {
        val rssItem = rssItems[position]

        holder.titleTextView.text = rssItem.title
        holder.sourceTextView.text = rssItem.source

        // 格式化时间
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        holder.timeTextView.text = rssItem.pubDate?.let { formatter.format(it) } ?: ""

        // 加载图片
        if (!rssItem.imageUrl.isNullOrEmpty()) {
            Glide.with(holder.thumbnailImageView.context)
                .load(rssItem.imageUrl)
                .placeholder(R.drawable.news_placeholder)
                .error(R.drawable.news_placeholder)
                .into(holder.thumbnailImageView)
        } else {
            holder.thumbnailImageView.setImageResource(R.drawable.news_placeholder)
        }

        // 设置收藏按钮状态
        if (currentUserId != -1L) {
            val isFavorite = dbHelper.isFavorite(currentUserId, rssItem.link)
            holder.favoriteButton.setImageResource(
                if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
            )

            // 设置收藏按钮点击事件
            holder.favoriteButton.setOnClickListener {
                //传递相反值
                onFavoriteClick(rssItem, !isFavorite)

                // 立即更新UI状态，不等待刷新
                //val newState = !isFavorite
                //holder.favoriteButton.setImageResource(
                //    if (newState) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
                //)
            }
        } else {
            holder.favoriteButton.setImageResource(R.drawable.ic_favorite_border)
            holder.favoriteButton.setOnClickListener {
                // 未登录提示
                onFavoriteClick(rssItem, false)
            }
        }

        // 设置评论数量
        val commentCount = dbHelper.getCommentCount(rssItem.link)
        holder.commentCountTextView.text = if (commentCount > 0) commentCount.toString() else ""

        // 设置评论按钮点击事件
        holder.commentButton.setOnClickListener {
            onCommentClick(rssItem)
        }

        // 设置点击事件
        holder.itemView.setOnClickListener {
            onItemClick(rssItem)
        }
    }

    override fun getItemCount() = rssItems.size

    fun updateData(newItems: List<RssItem>) {
        rssItems = newItems
        notifyDataSetChanged()
    }

    fun refreshFavoriteStatus() {
        notifyDataSetChanged()
    }

    fun updateItems(newItems: List<RssItem>) {
        rssItems = newItems
        notifyDataSetChanged()
    }
}