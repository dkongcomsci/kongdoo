package com.dooraidee.tv.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.dooraidee.tv.R
import com.dooraidee.tv.model.Platform

class PlatformChipAdapter(
    private val onPlatformSelected: (Platform?) -> Unit
) : RecyclerView.Adapter<PlatformChipAdapter.ChipViewHolder>() {

    // null represents "ทั้งหมด" (All browse platforms — excludes YouTube)
    private val items: List<Platform?> = listOf(null) + Platform.browsePlatforms
    private var selectedPlatform: Platform? = null

    fun setSelectedPlatform(platform: Platform?) {
        val oldIndex = items.indexOf(selectedPlatform)
        val newIndex = items.indexOf(platform)
        selectedPlatform = platform
        if (oldIndex >= 0) notifyItemChanged(oldIndex)
        if (newIndex >= 0) notifyItemChanged(newIndex)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChipViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_platform_chip, parent, false)
        return ChipViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChipViewHolder, position: Int) {
        val platform = items[position]
        holder.bind(platform, platform == selectedPlatform)
    }

    override fun getItemCount(): Int = items.size

    inner class ChipViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dot: View = itemView.findViewById(R.id.chipDot)
        private val label: TextView = itemView.findViewById(R.id.chipLabel)

        init {
            FocusUtils.applyTvFocusScale(itemView, scale = 1.06f)
        }

        fun bind(platform: Platform?, isSelected: Boolean) {
            val ctx = itemView.context
            if (platform == null) {
                label.text = ctx.getString(R.string.platform_all)
                dot.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.cyan_accent)
                )
            } else {
                label.text = platform.displayName
                dot.backgroundTintList = ColorStateList.valueOf(
                    FocusUtils.parseColorSafe(platform.brandColorHex, Color.WHITE)
                )
            }

            itemView.isSelected = isSelected
            label.setTextColor(
                ContextCompat.getColor(
                    ctx,
                    if (isSelected) R.color.white_focus else R.color.text_primary
                )
            )

            itemView.setOnClickListener {
                setSelectedPlatform(platform)
                onPlatformSelected(platform)
            }
        }
    }
}
