package com.dooraidee.tv.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.dooraidee.tv.R
import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.Platform
import com.dooraidee.tv.model.SortMode

class GridHeaderAdapter(
    private val onPlatformSelected: (Platform?) -> Unit,
    private val onCategorySelected: (Category?) -> Unit,
    private val onSortToggle: () -> Unit
) : RecyclerView.Adapter<GridHeaderAdapter.HeaderViewHolder>() {

    private val platformAdapter = PlatformChipAdapter(onPlatformSelected)

    private var title: String = ""
    private var showAllTab: Boolean = true
    private var selectedCategory: Category? = null
    private var sortMode: SortMode = SortMode.NEWEST

    private var boundHolder: HeaderViewHolder? = null

    fun setSelectedPlatform(platform: Platform?) {
        platformAdapter.setSelectedPlatform(platform)
    }

    fun updateState(
        title: String,
        showAllTab: Boolean,
        selectedCategory: Category?,
        selectedPlatform: Platform?,
        sortMode: SortMode
    ) {
        this.title = title
        this.showAllTab = showAllTab
        this.selectedCategory = selectedCategory
        this.sortMode = sortMode
        platformAdapter.setSelectedPlatform(selectedPlatform)
        // Update in place when already bound so D-pad focus stays locked on the clicked tab/button
        boundHolder?.bind(title, showAllTab, selectedCategory, sortMode)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HeaderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_grid_header, parent, false)
        return HeaderViewHolder(view)
    }

    override fun onBindViewHolder(holder: HeaderViewHolder, position: Int) {
        boundHolder = holder
        holder.bind(title, showAllTab, selectedCategory, sortMode)
    }

    override fun onViewRecycled(holder: HeaderViewHolder) {
        if (boundHolder === holder) {
            boundHolder = null
        }
        super.onViewRecycled(holder)
    }

    override fun getItemCount(): Int = 1

    inner class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val rvGridPlatforms: RecyclerView = itemView.findViewById(R.id.rvGridPlatforms)
        private val tvGridTitle: TextView = itemView.findViewById(R.id.tvGridTitle)
        private val tabGridAll: TextView = itemView.findViewById(R.id.tabGridAll)
        private val tabGridMovie: TextView = itemView.findViewById(R.id.tabGridMovie)
        private val tabGridSeries: TextView = itemView.findViewById(R.id.tabGridSeries)
        private val tabGridAnime: TextView = itemView.findViewById(R.id.tabGridAnime)
        private val btnSortToggle: TextView = itemView.findViewById(R.id.btnSortToggle)

        init {
            rvGridPlatforms.layoutManager = LinearLayoutManager(
                itemView.context,
                LinearLayoutManager.HORIZONTAL,
                false
            )
            rvGridPlatforms.adapter = platformAdapter

            val tabs = listOf(
                tabGridAll to null,
                tabGridMovie to Category.MOVIE,
                tabGridSeries to Category.SERIES,
                tabGridAnime to Category.ANIME
            )
            tabs.forEach { (tab, category) ->
                FocusUtils.applyTvFocusScale(tab, scale = 1.06f)
                tab.setOnClickListener { onCategorySelected(category) }
            }

            FocusUtils.applyTvFocusScale(btnSortToggle, scale = 1.06f)
            btnSortToggle.setOnClickListener { onSortToggle() }
        }

        fun bind(
            titleText: String,
            showAll: Boolean,
            activeCategory: Category?,
            activeSort: SortMode
        ) {
            tvGridTitle.text = titleText
            tabGridAll.visibility = if (showAll) View.VISIBLE else View.GONE

            tabGridAll.isSelected = activeCategory == null
            tabGridMovie.isSelected = activeCategory == Category.MOVIE
            tabGridSeries.isSelected = activeCategory == Category.SERIES
            tabGridAnime.isSelected = activeCategory == Category.ANIME

            btnSortToggle.text = itemView.context.getString(
                R.string.sort_label_format,
                activeSort.displayNameTh
            )
        }
    }
}
