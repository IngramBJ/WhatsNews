package com.example.whatsnews.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.whatsnews.R
import com.example.whatsnews.model.Article

class NewsAdapter(
    private var articles: List<Article>,
    private val onItemClick: (Article) -> Unit
) : RecyclerView.Adapter<NewsAdapter.NewsViewHolder>() {

    class NewsViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titleTextView: TextView = view.findViewById(R.id.tv_news_title)
        val sourceTextView: TextView = view.findViewById(R.id.tv_news_source)
        val timeTextView: TextView = view.findViewById(R.id.tv_news_time)
        val thumbnailImageView: ImageView = view.findViewById(R.id.iv_news_thumbnail)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NewsViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_news, parent, false)
        return NewsViewHolder(view)
    }

    override fun onBindViewHolder(holder: NewsViewHolder, position: Int) {
        val article = articles[position]

        holder.titleTextView.text = article.title
        holder.sourceTextView.text = article.source.name

        // 格式化时间
        val publishedAt = article.publishedAt
        holder.timeTextView.text = formatTime(publishedAt)

        // 加载图片
        Glide.with(holder.thumbnailImageView.context)
            .load(article.urlToImage)
            .placeholder(R.drawable.news_placeholder)
            .error(R.drawable.news_placeholder)
            .into(holder.thumbnailImageView)

        // 设置点击事件
        holder.itemView.setOnClickListener {
            onItemClick(article)
        }
    }

    override fun getItemCount() = articles.size

    fun updateData(newArticles: List<Article>) {
        articles = newArticles
        notifyDataSetChanged()
    }

    private fun formatTime(dateString: String): String {
        // 简单处理，实际应用中可以使用更复杂的日期格式化
        return dateString.substring(0, 10) + " " + dateString.substring(11, 16)
    }
}