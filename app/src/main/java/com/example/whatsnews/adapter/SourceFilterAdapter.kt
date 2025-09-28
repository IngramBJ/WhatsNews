package com.example.whatsnews.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.whatsnews.R

class SourceFilterAdapter(
    private var sources: List<SourceItem>,
    private val onSourceCheckedChanged: (String, Boolean) -> Unit
) : RecyclerView.Adapter<SourceFilterAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(R.id.checkBoxSource)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_source_filter, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val sourceItem = sources[position]
        holder.checkBox.text = sourceItem.name
        holder.checkBox.isChecked = sourceItem.isSelected

        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            sourceItem.isSelected = isChecked
            onSourceCheckedChanged(sourceItem.url, isChecked)
        }
    }

    override fun getItemCount() = sources.size

    fun updateSources(newSources: List<SourceItem>) {
        sources = newSources
        notifyDataSetChanged()
    }

    fun selectAll() {
        sources.forEach { it.isSelected = true }
        notifyDataSetChanged()
    }

    fun clearAll() {
        sources.forEach { it.isSelected = false }
        notifyDataSetChanged()
    }

    fun getSelectedSources(): List<String> {
        return sources.filter { it.isSelected }.map { it.url }
    }

    data class SourceItem(val name: String, val url: String, var isSelected: Boolean)
}