package com.dooraidee.tv.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.dooraidee.tv.BuildConfig
import com.dooraidee.tv.R
import com.dooraidee.tv.data.CatalogRepository
import com.dooraidee.tv.launcher.AppLauncher
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class DetailActivity : AppCompatActivity() {

    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var repository: CatalogRepository

    private lateinit var tvBackHint: TextView
    private lateinit var ivDetailBackdrop: ImageView
    private lateinit var ivDetailPoster: ImageView
    private lateinit var detailPosterFallbackContainer: LinearLayout
    private lateinit var tvDetailFallbackTitle: TextView
    private lateinit var tvDetailFallbackMeta: TextView
    private lateinit var tvDetailCategory: TextView
    private lateinit var tvDetailImdb: TextView
    private lateinit var tvDetailYear: TextView
    private lateinit var tvDetailEpisode: TextView
    private lateinit var tvDetailTitle: TextView
    private lateinit var tvDetailSubtitle: TextView
    private lateinit var tvDetailGenres: TextView
    private lateinit var tvDetailOverview: TextView
    private lateinit var platformButtonsContainer: LinearLayout
    private lateinit var tvSimilarHeader: TextView
    private lateinit var rvSimilar: RecyclerView

    private lateinit var mediaItem: MediaItem
    private var similarItems: List<MediaItem> = emptyList()
    private var hasYouTubeButton: Boolean = false
    private var directLinksJob: Job? = null
    private var isLaunchingPlatform: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        val item = readMediaItemExtra()
        if (item == null) {
            finish()
            return
        }
        mediaItem = item
        similarItems = readSimilarItemsExtra()

        repository = CatalogRepository(
            tmdbKey = BuildConfig.TMDB_API_KEY,
            omdbKey = BuildConfig.OMDB_API_KEY,
            youtubeKey = BuildConfig.YOUTUBE_API_KEY
        )

        bindViews()
        setupBackNavigation()
        renderItem(mediaItem)
        renderPlatformButtons(mediaItem)
        renderSimilarRow()
        enrichDetailsIfNeeded()
    }

    override fun onDestroy() {
        super.onDestroy()
        uiScope.cancel()
    }

    private fun setupBackNavigation() {
        FocusUtils.applyTvFocusScale(tvBackHint, scale = 1.06f)
        tvBackHint.setOnClickListener { finish() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isBackKey = event.keyCode == KeyEvent.KEYCODE_BACK ||
            event.keyCode == KeyEvent.KEYCODE_ESCAPE ||
            event.keyCode == KeyEvent.KEYCODE_BUTTON_B
        if (isBackKey) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                return true
            }
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                finish()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun bindViews() {
        tvBackHint = findViewById(R.id.tvBackHint)
        ivDetailBackdrop = findViewById(R.id.ivDetailBackdrop)
        ivDetailPoster = findViewById(R.id.ivDetailPoster)
        detailPosterFallbackContainer = findViewById(R.id.detailPosterFallbackContainer)
        tvDetailFallbackTitle = findViewById(R.id.tvDetailFallbackTitle)
        tvDetailFallbackMeta = findViewById(R.id.tvDetailFallbackMeta)
        tvDetailCategory = findViewById(R.id.tvDetailCategory)
        tvDetailImdb = findViewById(R.id.tvDetailImdb)
        tvDetailYear = findViewById(R.id.tvDetailYear)
        tvDetailEpisode = findViewById(R.id.tvDetailEpisode)
        tvDetailTitle = findViewById(R.id.tvDetailTitle)
        tvDetailSubtitle = findViewById(R.id.tvDetailSubtitle)
        tvDetailGenres = findViewById(R.id.tvDetailGenres)
        tvDetailOverview = findViewById(R.id.tvDetailOverview)
        platformButtonsContainer = findViewById(R.id.platformButtonsContainer)
        tvSimilarHeader = findViewById(R.id.tvSimilarHeader)
        rvSimilar = findViewById(R.id.rvSimilar)
    }

    private fun renderItem(item: MediaItem) {
        tvDetailCategory.text = item.category.displayNameTh
        tvDetailYear.text = item.year
        tvDetailTitle.text = item.title
        tvDetailOverview.text = item.overview

        if (item.subtitle.isNotBlank() && !item.subtitle.equals(item.title, ignoreCase = true)) {
            tvDetailSubtitle.visibility = View.VISIBLE
            tvDetailSubtitle.text = item.subtitle
        } else {
            tvDetailSubtitle.visibility = View.GONE
        }

        if (item.genres.isNotEmpty()) {
            tvDetailGenres.visibility = View.VISIBLE
            tvDetailGenres.text = item.genres.joinToString("  •  ")
        } else {
            tvDetailGenres.visibility = View.GONE
        }

        updateImdbBadge(item.imdbRating)
        updateEpisodeBadge(item)

        val backdropUrl = item.backdropUrl.ifBlank { item.posterUrl }
        ivDetailBackdrop.load(backdropUrl) {
            crossfade(true)
            placeholder(R.drawable.bg_poster_placeholder)
            error(R.drawable.bg_poster_placeholder)
        }

        val primaryPlatform = item.platforms.firstOrNull { it != Platform.YOUTUBE }
            ?: item.platforms.firstOrNull()
        tvDetailFallbackTitle.text = item.title
        tvDetailFallbackMeta.text = primaryPlatform?.displayName ?: item.category.displayNameTh
        detailPosterFallbackContainer.background = FocusUtils.createPosterFallbackDrawable(
            this,
            primaryPlatform?.brandColorHex
        )

        val posterUrl = item.posterUrl.ifBlank { item.backdropUrl }
        if (posterUrl.isBlank()) {
            detailPosterFallbackContainer.visibility = View.VISIBLE
            ivDetailPoster.load(null as String?)
            ivDetailPoster.setImageDrawable(null)
        } else {
            detailPosterFallbackContainer.visibility = View.VISIBLE
            ivDetailPoster.setImageDrawable(null)
            ivDetailPoster.load(posterUrl) {
                crossfade(true)
                listener(
                    onSuccess = { _, _ ->
                        detailPosterFallbackContainer.visibility = View.GONE
                    },
                    onError = { _, _ ->
                        detailPosterFallbackContainer.visibility = View.VISIBLE
                    }
                )
            }
        }
    }

    private fun updateEpisodeBadge(item: MediaItem) {
        val badge = item.episodeBadgeText()
        if (badge == null) {
            tvDetailEpisode.visibility = View.GONE
            return
        }
        val epDate = item.latestEpisodeDate?.takeIf { it.isNotBlank() }
        tvDetailEpisode.visibility = View.VISIBLE
        tvDetailEpisode.text = if (epDate != null) {
            getString(R.string.detail_episode_updated_format, badge, epDate)
        } else {
            badge
        }
        if (item.hasNewEpisode()) {
            tvDetailEpisode.setBackgroundResource(R.drawable.bg_episode_new_badge)
            tvDetailEpisode.setTextColor(ContextCompat.getColor(this, R.color.text_on_cyan))
        } else {
            tvDetailEpisode.setBackgroundResource(R.drawable.bg_episode_badge)
            tvDetailEpisode.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        }
    }

    private fun updateImdbBadge(rating: Double?) {
        tvDetailImdb.text = if (rating != null && rating > 0.0) {
            getString(R.string.detail_imdb_format, rating)
        } else {
            getString(R.string.detail_imdb_na)
        }
    }

    private fun renderPlatformButtons(item: MediaItem) {
        platformButtonsContainer.removeAllViews()
        hasYouTubeButton = false

        val basePlatforms = item.platforms.filter { it != Platform.YOUTUBE }
        val hasYouTubeLink = !item.directLinks[Platform.YOUTUBE].isNullOrBlank()
        val platforms = buildList {
            addAll(basePlatforms)
            if (hasYouTubeLink) {
                add(Platform.YOUTUBE)
                hasYouTubeButton = true
            }
        }.ifEmpty { listOf(Platform.NETFLIX) }

        var firstButton: View? = null
        platforms.forEach { platform ->
            val button = createPlatformButton(platform)
            platformButtonsContainer.addView(button)
            if (firstButton == null) firstButton = button
        }

        // Place initial TV focus on the primary launch button
        firstButton?.requestFocus()
    }

    private fun createPlatformButton(platform: Platform): TextView {
        val btnHeight = FocusUtils.dpToPxInt(this, 44f)
        val padH = FocusUtils.dpToPxInt(this, 20f)
        val marginEnd = FocusUtils.dpToPxInt(this, 12f)

        val button = TextView(this).apply {
            text = "▶ ${platform.displayName}"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@DetailActivity, R.color.white_focus))
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            background = FocusUtils.createPlatformButtonDrawable(this@DetailActivity, platform.brandColorHex)
            setPadding(padH, 0, padH, 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                btnHeight
            ).apply {
                this.marginEnd = marginEnd
            }
            setOnClickListener {
                if (isLaunchingPlatform) return@setOnClickListener
                uiScope.launch {
                    isLaunchingPlatform = true
                    try {
                        val job = directLinksJob
                        if (platform != Platform.YOUTUBE && job?.isActive == true) {
                            withTimeoutOrNull(1_500L) { job.join() }
                        }
                        val launchedDirectly = AppLauncher.openInPlatform(this@DetailActivity, mediaItem, platform)
                        val msg = if (launchedDirectly) {
                            getString(R.string.toast_opening_app, platform.displayName)
                        } else {
                            getString(R.string.toast_opening_store, platform.displayName)
                        }
                        Toast.makeText(this@DetailActivity, msg, Toast.LENGTH_SHORT).show()
                    } finally {
                        isLaunchingPlatform = false
                    }
                }
            }
        }
        FocusUtils.applyTvFocusScale(button, scale = 1.06f)
        return button
    }

    private fun renderSimilarRow() {
        if (similarItems.isEmpty()) {
            tvSimilarHeader.visibility = View.GONE
            rvSimilar.visibility = View.GONE
            return
        }

        tvSimilarHeader.visibility = View.VISIBLE
        rvSimilar.visibility = View.VISIBLE

        val adapter = MediaCardAdapter(
            isGrid = false,
            showRank = false,
            onItemClick = { clicked ->
                val nextSimilar = similarItems.filter { it.id != clicked.id } + mediaItem
                start(this, clicked, nextSimilar)
            }
        )
        rvSimilar.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvSimilar.adapter = adapter
        adapter.submitList(similarItems, showRankBadges = false)
    }

    private fun enrichDetailsIfNeeded() {
        // 1. Enrich IMDb rating if missing
        if (mediaItem.imdbRating == null || mediaItem.imdbRating!! <= 0.0) {
            uiScope.launch {
                val enriched = withContext(Dispatchers.IO) {
                    runCatching { repository.enrichImdbRating(mediaItem) }.getOrDefault(mediaItem)
                }
                if (enriched.imdbRating != mediaItem.imdbRating) {
                    mediaItem = mediaItem.copy(imdbRating = enriched.imdbRating)
                    updateImdbBadge(mediaItem.imdbRating)
                }
            }
        }

        // 2. Enrich episode info if missing
        if (mediaItem.episodeBadgeText() == null) {
            uiScope.launch {
                val enriched = withContext(Dispatchers.IO) {
                    runCatching { repository.enrichEpisodeInfo(mediaItem) }.getOrDefault(mediaItem)
                }
                if (enriched.episodeBadgeText() != mediaItem.episodeBadgeText()) {
                    mediaItem = mediaItem.copy(
                        episodeCount = enriched.episodeCount,
                        latestEpisodeNumber = enriched.latestEpisodeNumber,
                        latestEpisodeDate = enriched.latestEpisodeDate
                    )
                    updateEpisodeBadge(mediaItem)
                }
            }
        }

        // 3. Enrich YouTube link/trailer and append button ONLY if a real YouTube URL exists
        if (mediaItem.directLinks[Platform.YOUTUBE].isNullOrBlank()) {
            uiScope.launch {
                val enriched = withContext(Dispatchers.IO) {
                    runCatching { repository.enrichYouTubeLink(mediaItem) }.getOrDefault(mediaItem)
                }
                val ytUrl = enriched.directLinks[Platform.YOUTUBE]
                if (!ytUrl.isNullOrBlank() && !hasYouTubeButton) {
                    mediaItem = mediaItem.copy(
                        directLinks = mediaItem.directLinks + (Platform.YOUTUBE to ytUrl)
                    )
                    hasYouTubeButton = true
                    // Append cleanly without stealing focus from currently focused button
                    platformButtonsContainer.addView(createPlatformButton(Platform.YOUTUBE))
                }
            }
        }

        // 4. Enrich direct streaming title links (JustWatch TH) so launch buttons open exact title pages
        directLinksJob = uiScope.launch {
            val enriched = withContext(Dispatchers.IO) {
                runCatching { repository.enrichDirectLinks(mediaItem) }.getOrDefault(mediaItem)
            }
            if (enriched.directLinks.isNotEmpty()) {
                mediaItem = mediaItem.copy(
                    directLinks = mediaItem.directLinks + enriched.directLinks
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun readMediaItemExtra(): MediaItem? {
        return intent.getSerializableExtra(EXTRA_MEDIA_ITEM) as? MediaItem
    }

    @Suppress("DEPRECATION", "UNCHECKED_CAST")
    private fun readSimilarItemsExtra(): List<MediaItem> {
        val raw = intent.getSerializableExtra(EXTRA_SIMILAR_ITEMS) as? ArrayList<*> ?: return emptyList()
        return raw.filterIsInstance<MediaItem>()
    }

    companion object {
        const val EXTRA_MEDIA_ITEM = "extra_media_item"
        const val EXTRA_SIMILAR_ITEMS = "extra_similar_items"

        fun start(context: Context, item: MediaItem, similar: List<MediaItem>) {
            val intent = Intent(context, DetailActivity::class.java).apply {
                putExtra(EXTRA_MEDIA_ITEM, item)
                putExtra(EXTRA_SIMILAR_ITEMS, ArrayList(similar))
            }
            context.startActivity(intent)
        }
    }
}
