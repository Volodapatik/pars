package com.example.netinspector

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class LogAdapter(
    private val onItemClick: (NetworkLogEntry) -> Unit,
    private val maxEntries: Int = 500
) : RecyclerView.Adapter<LogAdapter.LogViewHolder>() {

    // Повний список усіх перехоплених запитів (обмежений maxEntries)
    private val allItems: MutableList<NetworkLogEntry> = mutableListOf()

    // Те, що реально показується (після фільтра)
    private val visibleItems: MutableList<NetworkLogEntry> = mutableListOf()

    private var filterQuery: String = ""

    class LogViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val methodText: TextView = view.findViewById(R.id.methodText)
        val urlText: TextView = view.findViewById(R.id.urlText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_log, parent, false)
        return LogViewHolder(view)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        val entry = visibleItems[position]
        holder.methodText.text = entry.method
        holder.urlText.text = entry.url
        holder.itemView.setOnClickListener { onItemClick(entry) }
    }

    override fun getItemCount(): Int = visibleItems.size

    fun addEntry(entry: NetworkLogEntry) {
        allItems.add(entry)

        // Обрізаємо найстаріші записи, якщо перевищили ліміт —
        // щоб список не розпухав до тисяч елементів і не гальмував UI.
        if (allItems.size > maxEntries) {
            val overflow = allItems.size - maxEntries
            repeat(overflow) { allItems.removeAt(0) }
            // ліміт зачепило — простіше повністю перебудувати видиму частину
            applyFilter(filterQuery)
            return
        }

        if (matchesFilter(entry, filterQuery)) {
            visibleItems.add(entry)
            notifyItemInserted(visibleItems.size - 1)
        }
    }

    fun clear() {
        allItems.clear()
        val size = visibleItems.size
        visibleItems.clear()
        notifyItemRangeRemoved(0, size)
    }

    /** Викликається з поля пошуку. Порожній рядок = показати все. */
    fun applyFilter(query: String) {
        filterQuery = query.trim()
        visibleItems.clear()
        visibleItems.addAll(allItems.filter { matchesFilter(it, filterQuery) })
        notifyDataSetChanged()
    }

    private fun matchesFilter(entry: NetworkLogEntry, query: String): Boolean {
        if (query.isEmpty()) return true
        return entry.url.contains(query, ignoreCase = true)
    }

    fun totalCount(): Int = allItems.size
}
