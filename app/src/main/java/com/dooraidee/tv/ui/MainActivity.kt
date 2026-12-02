package com.dooraidee.tv.ui

import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.dooraidee.tv.BuildConfig
import com.dooraidee.tv.R
import com.dooraidee.tv.data.CatalogRepository
import com.dooraidee.tv.launcher.AppLauncher
import com.dooraidee.tv.model.Category
import com.dooraidee.tv.model.MediaItem
import com.dooraidee.tv.model.Platform
import com.dooraidee.tv.model.SortMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : AppCompatActivity() {

    private enum class NavSection {
        HOME, TOP10, TRENDING, NEWEST, PLATFORMS
    }

    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var repository: CatalogRepository

    private var allItems: List<MediaItem> = emptyList()
    private var currentSection: NavSection = NavSection.HOME
    private var selectedPlatform: Platform? = null
    private var homeTop10Category: Category = Category.MOVIE
    private var gridCategory: Category? = null
    private var gridSortMode: SortMode = SortMode.NEWEST
    private var currentHeroItem: MediaItem? = null

    private var currentGridPage: Int = 1
    private var isLoadingMore: Boolean = false
    private val maxGridPages: Int = 6
    private var platformFetchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var allPlatformsLoaded: Boolean = false
    private var allPlatformsJob: Job? = null
    private var isShowingPlatformRows: Boolean? = null
    private var isLaunchingHero: Boolean = false

    // Left Navigation Rail
    private lateinit var navRail: LinearLayout
    private lateinit var navHome: TextView
    private lateinit var navTop10: TextView
    private lateinit var navTrending: TextView
    private lateinit var navNewest: TextView
    private lateinit var navPlatforms: TextView

    // Loading & Home Platform Strip
    private lateinit var loadingContainer: View
    private lateinit var rvHomePlatforms: RecyclerView
    private lateinit var homePlatformAdapter: PlatformChipAdapter

    // Home Views
    private lateinit var homeScrollView: ScrollView
    private lateinit var ivHeroBackdrop: ImageView
    private lateinit var tvHeroCategory: TextView
    private lateinit var tvHeroImdb: TextView
    private lateinit var tvHeroYear: TextView
    private lateinit var tvHeroEpisode: TextView
    private lateinit var tvHeroTitle: TextView
    private lateinit var tvHeroOverview: TextView
    private lateinit var heroPlatformTags: LinearLayout
    private lateinit var btnHeroWatch: TextView
    private lateinit var btnHeroDetails: TextView
    private lateinit var rvTrending: RecyclerView
    private lateinit var rvHomeTop10: RecyclerView
    private lateinit var rvNewest: RecyclerView
    private lateinit var tabHomeTopMovie: TextView
    private lateinit var tabHomeTopSeries: TextView
    private lateinit var tabHomeTopAnime: TextView

    // Grid Views
    private lateinit var gridContainer: View
    private lateinit var tvEmptyGrid: TextView
    private lateinit var rvGrid: RecyclerView

    // Adapters & LayoutManagers
    private lateinit var trendingAdapter: MediaCardAdapter
    private lateinit var homeTop10Adapter: MediaCardAdapter
    private lateinit var newestAdapter: MediaCardAdapter
    private lateinit var gridHeaderAdapter: GridHeaderAdapter
    private lateinit var gridAdapter: MediaCardAdapter
    private lateinit var platformRowAdapter: PlatformRowAdapter
    private lateinit var gridLayoutManager: GridLayoutManager
    private lateinit var rowsLayoutManager: LinearLayoutManager
    private lateinit var mainGridConcatAdapter: ConcatAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = CatalogRepository(
            tmdbKey = BuildConfig.TMDB_API_KEY,
            omdbKey = BuildConfig.OMDB_API_KEY,
            youtubeKey = BuildConfig.YOUTUBE_API_KEY
        )

        bindViews()
        setupNavRail()
        setupPlatformStrip()
        setupHomeViews()
        setupGridViews()
        setupBackNavigation()

        updateNavSelection()
        updateHomeTop10TabSelection()
        syncGridHeaderState()

        loadCatalog()
    }

    override fun onDestroy() {
        super.onDestroy()
        uiScope.cancel()
    }

    private fun bindViews() {
        navRail = findViewById(R.id.navRail)
        navHome = findViewById(R.id.navHome)
        navTop10 = findViewById(R.id.navTop10)
        navTrending = findViewById(R.id.navTrending)
        navNewest = findViewById(R.id.navNewest)
        navPlatforms = findViewById(R.id.navPlatforms)

        loadingContainer = findViewById(R.id.loadingContainer)
        rvHomePlatforms = findViewById(R.id.rvHomePlatforms)

        homeScrollView = findViewById(R.id.homeScrollView)
        ivHeroBackdrop = findViewById(R.id.ivHeroBackdrop)
        tvHeroCategory = findViewById(R.id.tvHeroCategory)
        tvHeroImdb = findViewById(R.id.tvHeroImdb)
        tvHeroYear = findViewById(R.id.tvHeroYear)
        tvHeroEpisode = findViewById(R.id.tvHeroEpisode)
        tvHeroTitle = findViewById(R.id.tvHeroTitle)
        tvHeroOverview = findViewById(R.id.tvHeroOverview)
        heroPlatformTags = findViewById(R.id.heroPlatformTags)
        btnHeroWatch = findViewById(R.id.btnHeroWatch)
        btnHeroDetails = findViewById(R.id.btnHeroDetails)
        rvTrending = findViewById(R.id.rvTrending)
        rvHomeTop10 = findViewById(R.id.rvHomeTop10)
        rvNewest = findViewById(R.id.rvNewest)
        tabHomeTopMovie = findViewById(R.id.tabHomeTopMovie)
        tabHomeTopSeries = findViewById(R.id.tabHomeTopSeries)
        tabHomeTopAnime = findViewById(R.id.tabHomeTopAnime)

        gridContainer = findViewById(R.id.gridContainer)
        tvEmptyGrid = findViewById(R.id.tvEmptyGrid)
        rvGrid = findViewById(R.id.rvGrid)
    }

    private fun setupNavRail() {
        val navItems = listOf(
            navHome to NavSection.HOME,
            navTop10 to NavSection.TOP10,
            navTrending to NavSection.TRENDING,
            navNewest to NavSection.NEWEST,
            navPlatforms to NavSection.PLATFORMS
        )

        navItems.forEach { (view, section) ->
            FocusUtils.applyTvFocusScale(view, scale = 1.04f)
            view.setOnClickListener {
                switchSection(section)
            }
        }
        navHome.requestFocus()
    }

    private fun setupPlatformStrip() {
        homePlatformAdapter = PlatformChipAdapter(::onPlatformChipSelected)
        rvHomePlatforms.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvHomePlatforms.adapter = homePlatformAdapter
    }

    private fun onPlatformChipSelected(platform: Platform?) {
        selectedPlatform = platform
        homePlatformAdapter.setSelectedPlatform(platform)
        if (::gridHeaderAdapter.isInitialized) {
            gridHeaderAdapter.setSelectedPlatform(platform)
        }
        resetGridPagination()
        refreshCurrentSection()
        if (platform != null) {
            fetchPlatformCatalogIfNeeded(platform)
        }
    }

    private fun setupHomeViews() {
        FocusUtils.applyTvFocusScale(btnHeroWatch, scale = 1.06f)
        FocusUtils.applyTvFocusScale(btnHeroDetails, scale = 1.06f)

        btnHeroWatch.setOnClickListener {
            val item = currentHeroItem ?: return@setOnClickListener
            if (isLaunchingHero) return@setOnClickListener
            val targetPlatform = selectedPlatform?.takeIf { it in item.platforms }
                ?: item.platforms.firstOrNull { it != Platform.YOUTUBE }
                ?: item.platforms.firstOrNull()
                ?: Platform.NETFLIX

            uiScope.launch {
                isLaunchingHero = true
                try {
                    val enriched = withTimeoutOrNull(1_500L) {
                        withContext(Dispatchers.IO) {
                            runCatching { repository.enrichDirectLinks(item) }.getOrDefault(item)
                        }
                    } ?: item
                    if (currentHeroItem?.id == enriched.id) {
                        currentHeroItem = enriched
                    }
                    val launched = AppLauncher.openInPlatform(this@MainActivity, enriched, targetPlatform)
                    val msgRes = if (launched) R.string.toast_opening_app else R.string.toast_opening_store
                    Toast.makeText(
                        this@MainActivity,
                        getString(msgRes, targetPlatform.displayName),
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    isLaunchingHero = false
                }
            }
        }

        btnHeroDetails.setOnClickListener {
            currentHeroItem?.let(::openDetail)
        }

        trendingAdapter = MediaCardAdapter(
            isGrid = false,
            showRank = false,
            onItemClick = ::openDetail,
            onItemFocused = ::bindHero
        )
        rvTrending.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvTrending.adapter = trendingAdapter

        homeTop10Adapter = MediaCardAdapter(
            isGrid = false,
            showRank = true,
            onItemClick = ::openDetail,
            onItemFocused = ::bindHero
        )
        rvHomeTop10.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvHomeTop10.adapter = homeTop10Adapter

        newestAdapter = MediaCardAdapter(
            isGrid = false,
            showRank = false,
            onItemClick = ::openDetail,
            onItemFocused = ::bindHero
        )
        rvNewest.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvNewest.adapter = newestAdapter

        val homeTopTabs = listOf(
            tabHomeTopMovie to Category.MOVIE,
            tabHomeTopSeries to Category.SERIES,
            tabHomeTopAnime to Category.ANIME
        )
        homeTopTabs.forEach { (tab, category) ->
            FocusUtils.applyTvFocusScale(tab, scale = 1.06f)
            tab.setOnClickListener {
                homeTop10Category = category
                updateHomeTop10TabSelection()
                refreshHomeTop10Row()
            }
        }
    }

    private fun setupGridViews() {
        gridHeaderAdapter = GridHeaderAdapter(
            onPlatformSelected = ::onPlatformChipSelected,
            onCategorySelected = { category ->
                gridCategory = category
                resetGridPagination()
                refreshGridContent()
            },
            onSortToggle = {
                gridSortMode = when (gridSortMode) {
                    SortMode.NEWEST -> SortMode.IMDB
                    SortMode.IMDB -> SortMode.POPULAR
                    SortMode.POPULAR -> SortMode.NEWEST
                }
                resetGridPagination()
                refreshGridContent()
            }
        )

        gridAdapter = MediaCardAdapter(
            isGrid = true,
            showRank = false,
            onItemClick = ::openDetail,
            onNearEnd = { loadMoreGridItemsIfNeeded() }
        )

        platformRowAdapter = PlatformRowAdapter(
            onItemClick = ::openDetail
        )

        gridLayoutManager = GridLayoutManager(this, 5).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int = if (position == 0) 5 else 1
            }
        }
        rowsLayoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        mainGridConcatAdapter = ConcatAdapter(gridHeaderAdapter, gridAdapter)

        isShowingPlatformRows = false
        rvGrid.layoutManager = gridLayoutManager
        rvGrid.adapter = mainGridConcatAdapter
        rvGrid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy <= 0 || isShowingPlatformRows == true) return
                val total = gridLayoutManager.itemCount
                val lastVisible = gridLayoutManager.findLastVisibleItemPosition()
                if (total > 1 && lastVisible >= total - 5) {
                    loadMoreGridItemsIfNeeded()
                }
            }
        })
    }

    private fun loadCatalog() {
        loadingContainer.visibility = View.VISIBLE
        homeScrollView.visibility = View.GONE
        gridContainer.visibility = View.GONE

        uiScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                repository.loadCatalog(forceRefresh = false)
            }
            allItems = loaded
            loadingContainer.visibility = View.GONE
            refreshCurrentSection()
        }
    }

    private fun switchSection(section: NavSection) {
        currentSection = section
        resetGridPagination()
        when (section) {
            NavSection.TOP10 -> {
                if (gridCategory == null) gridCategory = Category.MOVIE
                gridSortMode = SortMode.POPULAR
            }
            NavSection.TRENDING -> {
                gridCategory = null
                gridSortMode = SortMode.POPULAR
            }
            NavSection.NEWEST -> {
                gridCategory = null
                gridSortMode = SortMode.NEWEST
            }
            NavSection.PLATFORMS -> {
                gridCategory = null
                gridSortMode = SortMode.POPULAR
                if (selectedPlatform == null) {
                    selectedPlatform = Platform.NETFLIX
                    homePlatformAdapter.setSelectedPlatform(selectedPlatform)
                    gridHeaderAdapter.setSelectedPlatform(selectedPlatform)
                }
                selectedPlatform?.let { fetchPlatformCatalogIfNeeded(it) }
            }
            NavSection.HOME -> Unit
        }
        updateNavSelection()
        syncGridHeaderState()
        refreshCurrentSection()
        if (section == NavSection.HOME) {
            homeScrollView.scrollTo(0, 0)
        } else {
            rvGrid.scrollToPosition(0)
        }
    }

    private fun resetGridPagination() {
        loadMoreJob?.cancel()
        currentGridPage = 1
        isLoadingMore = false
    }

    private fun fetchPlatformCatalogIfNeeded(platform: Platform) {
        platformFetchJob?.cancel()
        platformFetchJob = uiScope.launch {
            val beforeCount = allItems.count { platform in it.platforms }
            val page1 = withContext(Dispatchers.IO) {
                runCatching { repository.loadForPlatform(platform, page = 1) }.getOrDefault(allItems)
            }
            val afterCount1 = page1.count { platform in it.platforms }
            if (page1.size != allItems.size || afterCount1 != beforeCount) {
                allItems = page1
                refreshCurrentSection()
            }
            if (afterCount1 < 20) {
                val page2 = withContext(Dispatchers.IO) {
                    runCatching { repository.loadForPlatform(platform, page = 2) }.getOrDefault(allItems)
                }
                val afterCount2 = page2.count { platform in it.platforms }
                if (page2.size != allItems.size || afterCount2 != afterCount1) {
                    allItems = page2
                    refreshCurrentSection()
                }
            }
        }
    }

    private fun ensureAllPlatformsLoaded() {
        if (allPlatformsLoaded || allPlatformsJob?.isActive == true) return
        allPlatformsJob = uiScope.launch {
            val updated = withContext(Dispatchers.IO) {
                runCatching { repository.loadAllPlatformCatalogs() }.getOrDefault(allItems)
            }
            allPlatformsLoaded = true
            if (updated != allItems) {
                allItems = updated
                refreshCurrentSection()
            }
        }
    }

    private fun loadMoreGridItemsIfNeeded() {
        if (isShowingPlatformRows == true) return
        if (currentSection == NavSection.HOME || currentSection == NavSection.TOP10) return
        if (isLoadingMore || currentGridPage >= maxGridPages) return

        isLoadingMore = true
        val nextPage = currentGridPage + 1
        val targetCategory = gridCategory
        val targetPlatform = selectedPlatform
        val targetSort = gridSortMode

        loadMoreJob = uiScope.launch {
            val updated = withContext(Dispatchers.IO) {
                runCatching {
                    repository.loadMore(targetCategory, targetPlatform, targetSort, nextPage)
                }.getOrDefault(allItems)
            }
            currentGridPage = nextPage
            isLoadingMore = false
            if (updated != allItems) {
                allItems = updated
                refreshGridContent()
            }
        }
    }

    private fun updateNavSelection() {
        val mapping = listOf(
            navHome to NavSection.HOME,
            navTop10 to NavSection.TOP10,
            navTrending to NavSection.TRENDING,
            navNewest to NavSection.NEWEST,
            navPlatforms to NavSection.PLATFORMS
        )
        mapping.forEach { (view, section) ->
            val selected = section == currentSection
            view.isSelected = selected
            view.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (selected) R.color.cyan_accent else R.color.text_primary
                )
            )
        }
    }

    private fun updateHomeTop10TabSelection() {
        val tabs = listOf(
            tabHomeTopMovie to Category.MOVIE,
            tabHomeTopSeries to Category.SERIES,
            tabHomeTopAnime to Category.ANIME
        )
        tabs.forEach { (tab, category) ->
            tab.isSelected = category == homeTop10Category
        }
    }

    private fun syncGridHeaderState() {
        val platformSuffix = selectedPlatform?.let { " • ${it.displayName}" }.orEmpty()
        val title = when (currentSection) {
            NavSection.TOP10 -> "${getString(R.string.section_top10)}$platformSuffix"
            NavSection.TRENDING -> "${getString(R.string.nav_trending)}$platformSuffix"
            NavSection.NEWEST -> "${getString(R.string.nav_newest)}$platformSuffix"
            NavSection.PLATFORMS -> "${getString(R.string.nav_platforms)}$platformSuffix"
            NavSection.HOME -> getString(R.string.nav_home)
        }
        gridHeaderAdapter.updateState(
            title = title,
            showAllTab = currentSection != NavSection.TOP10,
            selectedCategory = gridCategory,
            selectedPlatform = selectedPlatform,
            sortMode = gridSortMode
        )
    }

    private fun refreshCurrentSection() {
        if (allItems.isEmpty()) return

        if (currentSection == NavSection.HOME) {
            homeScrollView.visibility = View.VISIBLE
            gridContainer.visibility = View.GONE
            refreshHomeContent()
        } else {
            homeScrollView.visibility = View.GONE
            gridContainer.visibility = View.VISIBLE
            refreshGridContent()
        }
    }

    private fun refreshHomeContent() {
        val trending = repository.getTrending(allItems, selectedPlatform)
        val newest = repository.getFilteredAndSorted(
            items = allItems,
            category = null,
            platform = selectedPlatform,
            sortMode = SortMode.NEWEST
        )

        trendingAdapter.submitList(trending.take(15), showRankBadges = false)
        refreshHomeTop10Row()
        newestAdapter.submitList(newest.take(15), showRankBadges = false)

        val heroCandidate = trending.firstOrNull() ?: newest.firstOrNull() ?: allItems.firstOrNull()
        heroCandidate?.let(::bindHero)
    }

    private fun refreshHomeTop10Row() {
        val top10 = repository.getTop10(
            items = allItems,
            category = homeTop10Category,
            platform = selectedPlatform,
            sortMode = SortMode.POPULAR
        )
        homeTop10Adapter.submitList(top10, showRankBadges = true)
    }

    private fun refreshGridContent() {
        syncGridHeaderState()

        val usePlatformRows = selectedPlatform == null && (
            currentSection == NavSection.TOP10 ||
                currentSection == NavSection.TRENDING ||
                currentSection == NavSection.NEWEST
            )

        if (usePlatformRows) {
            ensureAllPlatformsLoaded()
            if (isShowingPlatformRows != true) {
                isShowingPlatformRows = true
                mainGridConcatAdapter.removeAdapter(gridAdapter)
                mainGridConcatAdapter.addAdapter(platformRowAdapter)
                rvGrid.layoutManager = rowsLayoutManager
            }
            val sectionType = when (currentSection) {
                NavSection.TOP10 -> "TOP10"
                NavSection.TRENDING -> "TRENDS"
                else -> "NEWEST"
            }
            val sections = repository.getPlatformSections(
                items = allItems,
                sectionType = sectionType,
                category = gridCategory,
                sortMode = gridSortMode
            )
            platformRowAdapter.submitRows(
                newRows = sections,
                showRankBadges = currentSection == NavSection.TOP10
            )
            tvEmptyGrid.visibility = if (sections.isEmpty()) View.VISIBLE else View.GONE
            return
        }

        if (isShowingPlatformRows != false) {
            isShowingPlatformRows = false
            mainGridConcatAdapter.removeAdapter(platformRowAdapter)
            mainGridConcatAdapter.addAdapter(gridAdapter)
            rvGrid.layoutManager = gridLayoutManager
        }

        val items = when (currentSection) {
            NavSection.TOP10 -> repository.getTop10(
                items = allItems,
                category = gridCategory ?: Category.MOVIE,
                platform = selectedPlatform,
                sortMode = gridSortMode
            )
            NavSection.TRENDING -> {
                val base = repository.getTrending(allItems, selectedPlatform)
                repository.getFilteredAndSorted(
                    items = base,
                    category = gridCategory,
                    platform = selectedPlatform,
                    sortMode = gridSortMode
                )
            }
            NavSection.NEWEST, NavSection.PLATFORMS, NavSection.HOME -> repository.getFilteredAndSorted(
                items = allItems,
                category = gridCategory,
                platform = selectedPlatform,
                sortMode = gridSortMode
            )
        }

        val showRank = currentSection == NavSection.TOP10
        gridAdapter.submitList(items, showRankBadges = showRank)
        tvEmptyGrid.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun bindHero(item: MediaItem) {
        currentHeroItem = item
        tvHeroCategory.text = item.category.displayNameTh
        tvHeroYear.text = item.year
        tvHeroTitle.text = item.title
        tvHeroOverview.text = item.overview

        val rating = item.imdbRating
        if (rating != null && rating > 0.0) {
            tvHeroImdb.visibility = View.VISIBLE
            tvHeroImdb.text = getString(R.string.detail_imdb_format, rating)
        } else {
            tvHeroImdb.visibility = View.GONE
        }

        val epBadge = item.episodeBadgeText()
        if (epBadge != null) {
            tvHeroEpisode.visibility = View.VISIBLE
            tvHeroEpisode.text = epBadge
            if (item.hasNewEpisode()) {
                tvHeroEpisode.setBackgroundResource(R.drawable.bg_episode_new_badge)
                tvHeroEpisode.setTextColor(ContextCompat.getColor(this, R.color.text_on_cyan))
            } else {
                tvHeroEpisode.setBackgroundResource(R.drawable.bg_episode_badge)
                tvHeroEpisode.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            }
        } else {
            tvHeroEpisode.visibility = View.GONE
        }

        // Platform tag pills
        heroPlatformTags.removeAllViews()
        val padH = FocusUtils.dpToPxInt(this, 8f)
        val padV = FocusUtils.dpToPxInt(this, 2f)
        val marginEnd = FocusUtils.dpToPxInt(this, 6f)
        item.platforms.take(4).forEach { platform ->
            val tag = TextView(this).apply {
                text = platform.displayName
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.white_focus))
                background = FocusUtils.createPlatformTagDrawable(this@MainActivity, platform.brandColorHex)
                setPadding(padH, padV, padH, padV)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    this.marginEnd = marginEnd
                }
            }
            heroPlatformTags.addView(tag)
        }

        val heroImage = item.backdropUrl.ifBlank { item.posterUrl }
        ivHeroBackdrop.load(heroImage) {
            crossfade(true)
            placeholder(R.drawable.bg_poster_placeholder)
            error(R.drawable.bg_poster_placeholder)
        }
    }

    private fun openDetail(item: MediaItem) {
        val similar = repository.getSimilar(allItems, item, limit = 8)
        DetailActivity.start(this, item, similar)
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!handleBackToRailOrExit()) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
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
                if (!handleBackToRailOrExit()) {
                    finish()
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleBackToRailOrExit(): Boolean {
        val focused = currentFocus
        val isFocusInNavRail = focused != null && isDescendantOf(focused, navRail)
        if (!isFocusInNavRail) {
            getActiveNavView().requestFocus()
            return true
        }
        return false
    }

    private fun getActiveNavView(): View = when (currentSection) {
        NavSection.HOME -> navHome
        NavSection.TOP10 -> navTop10
        NavSection.TRENDING -> navTrending
        NavSection.NEWEST -> navNewest
        NavSection.PLATFORMS -> navPlatforms
    }

    private fun isDescendantOf(child: View, parent: View): Boolean {
        var current: View? = child
        while (current != null) {
            if (current === parent) return true
            current = current.parent as? View
        }
        return false
    }
}
