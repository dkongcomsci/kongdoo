package com.dooraidee.tv.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dooraidee.tv.R
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform

class PlatformRowAdapter(
    private val onItemClick: (MediaItem) -> Unit,
    private val onItemFocused: ((MediaItem) -> Unit)? = null
) : RecyclerView.Adapter<PlatformRowAdapter.RowViewHolder>() {

    private val sharedPool = RecyclerView.RecycledViewPool()
    private var rows: List<Pair<Platform, List<MediaItem>>> = emptyList()
    private var showRank: Boolean = false

    fun submitRows(
        newRows: List<Pair<Platform, List<MediaItem>>>,
        showRankBadges: Boolean
    ) {
        val oldRows = this.rows
        val oldShowRank = this.showRank
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldRows.size
            override fun getNewListSize(): Int = newRows.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return oldRows[oldItemPosition].first == newRows[newItemPosition].first
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                if (oldShowRank != showRankBadges) return false
                return oldRows[oldItemPosition].second == newRows[newItemPosition].second
            }
        })
        this.rows = newRows
        this.showRank = showRankBadges
        diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_platform_row, parent, false)
        return RowViewHolder(view)
    }

    override fun onBindViewHolder(holder: RowViewHolder, position: Int) {
        val (platform, items) = rows[position]
        holder.bind(platform, items, showRank)
    }

    override fun getItemCount(): Int = rows.size

    inner class RowViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val rowBrandBar: View = itemView.findViewById(R.id.rowBrandBar)
        private val tvRowPlatformName: TextView = itemView.findViewById(R.id.tvRowPlatformName)
        private val tvRowCount: TextView = itemView.findViewById(R.id.tvRowCount)
        private val rvRowItems: RecyclerView = itemView.findViewById(R.id.rvRowItems)

        private val cardAdapter = MediaCardAdapter(
            isGrid = false,
            showRank = false,
            onItemClick = onItemClick,
            onItemFocused = onItemFocused
        )

        init {
            rvRowItems.layoutManager = LinearLayoutManager(
                itemView.context,
                LinearLayoutManager.HORIZONTAL,
                false
            )
            rvRowItems.adapter = cardAdapter
            rvRowItems.setRecycledViewPool(sharedPool)
            rvRowItems.isNestedScrollingEnabled = false
        }

        fun bind(platform: Platform, items: List<MediaItem>, showRankBadges: Boolean) {
            rowBrandBar.setBackgroundColor(FocusUtils.parseColorSafe(platform.brandColorHex))
            tvRowPlatformName.text = platform.displayName
            tvRowCount.text = "${items.size} เรื่อง"
            cardAdapter.submitList(items, showRankBadges = showRankBadges)
        }
    }
}
