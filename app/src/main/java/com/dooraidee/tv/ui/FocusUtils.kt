package com.dooraidee.tv.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.View
import android.view.animation.DecelerateInterpolator

object FocusUtils {

    private const val DEFAULT_FOCUS_SCALE = 1.06f
    private const val DEFAULT_DURATION_MS = 140L
    private val interpolator = DecelerateInterpolator()

    fun applyTvFocusScale(
        view: View,
        scale: Float = DEFAULT_FOCUS_SCALE,
        durationMs: Long = DEFAULT_DURATION_MS,
        onFocusChanged: ((Boolean) -> Unit)? = null
    ) {
        view.setOnFocusChangeListener { v, hasFocus ->
            val targetScale = if (hasFocus) scale else 1.0f
            val targetZ = if (hasFocus) dpToPx(v.context, 10f) else 0f
            v.animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .translationZ(targetZ)
                .setDuration(durationMs)
                .setInterpolator(interpolator)
                .start()
            onFocusChanged?.invoke(hasFocus)
        }
    }

    fun parseColorSafe(hex: String, fallback: Int = Color.parseColor("#00E5FF")): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }

    fun dpToPx(context: Context, dp: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics
        )
    }

    fun dpToPxInt(context: Context, dp: Float): Int = dpToPx(context, dp).toInt()

    /**
     * Builds a 10-foot TV focusable button background tinted with the platform's brand color
     * and framed by a crisp Pure White + Electric Cyan focus ring when focused.
     */
    fun createPlatformButtonDrawable(context: Context, brandColorHex: String): StateListDrawable {
        val brandColor = parseColorSafe(brandColorHex)
        val radius = dpToPx(context, 10f)
        val whiteBorder = dpToPxInt(context, 2f)
        val cyanBorder = dpToPxInt(context, 4f)

        // Focused: white outer ring + cyan inner ring + solid brand color fill
        val whiteLayer = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius + dpToPx(context, 2f)
            setColor(Color.WHITE)
        }
        val cyanLayer = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor("#00E5FF"))
        }
        val fillLayer = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius - dpToPx(context, 2f)
            setColor(brandColor)
        }
        val focusedDrawable = LayerDrawable(arrayOf(whiteLayer, cyanLayer, fillLayer)).apply {
            setLayerInset(1, whiteBorder, whiteBorder, whiteBorder, whiteBorder)
            setLayerInset(2, cyanBorder, cyanBorder, cyanBorder, cyanBorder)
        }

        // Unfocused: dark translucent tinted fill + brand color border
        val darkFill = Color.argb(
            215,
            (Color.red(brandColor) * 0.45f).toInt(),
            (Color.green(brandColor) * 0.45f).toInt(),
            (Color.blue(brandColor) * 0.45f).toInt()
        )
        val normalDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(darkFill)
            setStroke(dpToPxInt(context, 1.5f), brandColor)
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), focusedDrawable)
            addState(intArrayOf(), normalDrawable)
        }
    }

    fun createPlatformTagDrawable(context: Context, brandColorHex: String): GradientDrawable {
        val brandColor = parseColorSafe(brandColorHex)
        val tintBg = Color.argb(
            48,
            Color.red(brandColor),
            Color.green(brandColor),
            Color.blue(brandColor)
        )
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(context, 6f)
            setColor(tintBg)
            setStroke(dpToPxInt(context, 1f), brandColor)
        }
    }

    /**
     * Brand-tinted dark gradient background for missing/loading/failed poster placeholders.
     */
    fun createPosterFallbackDrawable(context: Context, brandColorHex: String?): GradientDrawable {
        val brandColor = parseColorSafe(brandColorHex ?: "#00E5FF")
        val topTint = Color.argb(
            92,
            Color.red(brandColor),
            Color.green(brandColor),
            Color.blue(brandColor)
        )
        val bottomDark = Color.parseColor("#121620")
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(topTint, bottomDark)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(context, 6f)
        }
    }
}
