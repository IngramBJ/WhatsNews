package com.example.whatsnews.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.whatsnews.R
import com.example.whatsnews.model.Favorite
import java.text.SimpleDateFormat
import java.util.Locale

class FavoritesAdapter(
    private var favorites: List<Favorite> = emptyList(),
    private val onItemClick: (Favorite) -> Unit,
    private val onRemoveClick: (Favorite) -> Unit
) : RecyclerView.Adapter<FavoritesAdapter.FavoriteViewHolder>() {

    class FavoriteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titleTextView: TextView = view.findViewById(R.id.tv_news_title)
        val sourceTextView: TextView = view.findViewById(R.id.tv_news_source)
        val timeTextView: TextView = view.findViewById(R.id.tv_favorite_time)
        val thumbnailImageView: ImageView = view.findViewById(R.id.iv_news_thumbnail)
        val removeButton: ImageButton = view.findViewById(R.id.btn_remove_favorite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FavoriteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_favorite, parent, false)
        return FavoriteViewHolder(view)
    }

    override fun onBindViewHolder(holder: FavoriteViewHolder, position: Int) {
        val favorite = favorites[position]

        holder.titleTextView.text = favorite.newsTitle
        holder.sourceTextView.text = favorite.newsSource

        // 格式化收藏时间
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        holder.timeTextView.text = "收藏于 ${formatter.format(favorite.favoriteTime)}"

        // 加载图片
        if (!favorite.newsImageUrl.isNullOrEmpty()) {
            Glide.with(holder.thumbnailImageView.context)
                .load(favorite.newsImageUrl)
                .placeholder(R.drawable.news_placeholder)
                .error(R.drawable.news_placeholder)
                .into(holder.thumbnailImageView)
        } else {
            holder.thumbnailImageView.setImageResource(R.drawable.news_placeholder)
        }

        // 设置点击事件
        holder.itemView.setOnClickListener {
            onItemClick(favorite)
        }

        // 设置移除按钮点击事件
        holder.removeButton.setOnClickListener {
            onRemoveClick(favorite)
        }
    }

    override fun getItemCount() = favorites.size

    fun updateData(newFavorites: List<Favorite>) {
        favorites = newFavorites
        notifyDataSetChanged()
    }
}