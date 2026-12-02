package com.dooraidee.tv.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.dooraidee.tv.R
import com.dooraidee.tv.model.MediaItem

class MediaCardAdapter(
    private val isGrid: Boolean = false,
    private var showRank: Boolean = false,
    private val onItemClick: (MediaItem) -> Unit,
    private val onItemFocused: ((MediaItem) -> Unit)? = null,
    private val onNearEnd: (() -> Unit)? = null
) : RecyclerView.Adapter<MediaCardAdapter.MediaViewHolder>() {

    private var items: List<MediaItem> = emptyList()

    fun submitList(newItems: List<MediaItem>, showRankBadges: Boolean = this.showRank) {
        val oldItems = this.items
        val oldShowRank = this.showRank
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size
            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return oldItems[oldItemPosition].id == newItems[newItemPosition].id
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                if (oldShowRank != showRankBadges) return false
                if (showRankBadges && oldItemPosition != newItemPosition) return false
                return oldItems[oldItemPosition] == newItems[newItemPosition]
            }
        })
        this.items = newItems
        this.showRank = showRankBadges
        diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MediaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_media_card, parent, false)
        if (isGrid) {
            val lp = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            val margin = FocusUtils.dpToPxInt(parent.context, 6f)
            lp.setMargins(margin, margin, margin, margin)
            view.layoutParams = lp
        }
        return MediaViewHolder(view)
    }

    override fun onBindViewHolder(holder: MediaViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    inner class MediaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivPoster: ImageView = itemView.findViewById(R.id.ivPoster)
        private val posterFallbackContainer: LinearLayout = itemView.findViewById(R.id.posterFallbackContainer)
        private val tvFallbackTitle: TextView = itemView.findViewById(R.id.tvFallbackTitle)
        private val tvFallbackMeta: TextView = itemView.findViewById(R.id.tvFallbackMeta)
        private val tvRank: TextView = itemView.findViewById(R.id.tvRank)
        private val tvImdb: TextView = itemView.findViewById(R.id.tvImdb)
        private val platformDotsContainer: LinearLayout = itemView.findViewById(R.id.platformDotsContainer)
        private val tvEpisodeBadge: TextView = itemView.findViewById(R.id.tvEpisodeBadge)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvMeta: TextView = itemView.findViewById(R.id.tvMeta)

        private var boundItem: MediaItem? = null

        init {
            FocusUtils.applyTvFocusScale(itemView, scale = 1.06f) { hasFocus ->
                if (hasFocus) {
                    boundItem?.let { onItemFocused?.invoke(it) }
                    val pos = bindingAdapterPosition
                    if (pos != RecyclerView.NO_POSITION && items.isNotEmpty() && pos >= items.size - 5) {
                        onNearEnd?.invoke()
                    }
                }
            }
            itemView.setOnClickListener {
                boundItem?.let(onItemClick)
            }
        }

        fun bind(item: MediaItem, position: Int) {
            boundItem = item
            val ctx = itemView.context

            tvTitle.text = item.title
            val yearPart = item.year.takeIf { it.isNotBlank() }
            tvMeta.text = if (yearPart != null) {
                "$yearPart • ${item.category.displayNameTh}"
            } else {
                item.category.displayNameTh
            }

            if (showRank && position < 10) {
                tvRank.visibility = View.VISIBLE
                tvRank.text = (position + 1).toString()
            } else {
                tvRank.visibility = View.GONE
            }

            val rating = item.imdbRating
            if (rating != null && rating > 0.0) {
                tvImdb.visibility = View.VISIBLE
                tvImdb.text = ctx.getString(R.string.card_imdb_format, rating)
            } else {
                tvImdb.visibility = View.GONE
            }

            val epBadge = item.episodeBadgeText()
            if (epBadge != null) {
                tvEpisodeBadge.visibility = View.VISIBLE
                tvEpisodeBadge.text = epBadge
                if (item.hasNewEpisode()) {
                    tvEpisodeBadge.setBackgroundResource(R.drawable.bg_episode_new_badge)
                    tvEpisodeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.text_on_cyan))
                } else {
                    tvEpisodeBadge.setBackgroundResource(R.drawable.bg_episode_badge)
                    tvEpisodeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                }
            } else {
                tvEpisodeBadge.visibility = View.GONE
            }

            // Platform color dots (up to 4)
            platformDotsContainer.removeAllViews()
            val dotSize = FocusUtils.dpToPxInt(ctx, 8f)
            val dotMargin = FocusUtils.dpToPxInt(ctx, 4f)
            item.platforms.take(4).forEach { platform ->
                val dot = View(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                        marginEnd = dotMargin
                    }
                    setBackgroundResource(R.drawable.bg_platform_dot)
                    backgroundTintList = ColorStateList.valueOf(
                        FocusUtils.parseColorSafe(platform.brandColorHex)
                    )
                }
                platformDotsContainer.addView(dot)
            }

            val primaryPlatform = item.platforms.firstOrNull()
            tvFallbackTitle.text = item.title
            tvFallbackMeta.text = primaryPlatform?.displayName ?: item.category.displayNameTh
            posterFallbackContainer.background = FocusUtils.createPosterFallbackDrawable(
                ctx,
                primaryPlatform?.brandColorHex
            )

            val imageUrl = item.posterUrl.ifBlank { item.backdropUrl }
            if (imageUrl.isBlank()) {
                posterFallbackContainer.visibility = View.VISIBLE
                ivPoster.load(null as String?)
                ivPoster.setImageDrawable(null)
            } else {
                posterFallbackContainer.visibility = View.VISIBLE
                ivPoster.setImageDrawable(null)
                ivPoster.load(imageUrl) {
                    crossfade(true)
                    listener(
                        onSuccess = { _, _ ->
                            posterFallbackContainer.visibility = View.GONE
                        },
                        onError = { _, _ ->
                            posterFallbackContainer.visibility = View.VISIBLE
                        }
                    )
                }
            }
        }
    }
}
