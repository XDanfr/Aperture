package me.xdan.aperture.mobile

import android.os.Build
import android.os.Bundle
import me.xdan.aperture.ui.theme.seasonalSnowCap
import android.window.SplashScreenView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import me.xdan.aperture.mobile.ui.components.BottomChromeScrim
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.mobile.ui.components.CompanionFeedbackHost
import me.xdan.aperture.mobile.ui.components.companionBottomProgressiveBlur
import me.xdan.aperture.mobile.ui.components.navTabBloomShape
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import me.xdan.aperture.mobile.data.ConnectionState
import me.xdan.aperture.mobile.data.LibraryEntry
import me.xdan.aperture.mobile.data.NavBarStyle
import me.xdan.aperture.mobile.data.NavTabIds
import me.xdan.aperture.mobile.data.ResolvedTab
import me.xdan.aperture.mobile.data.TvRepository
import me.xdan.aperture.mobile.data.resolveTabs
import me.xdan.aperture.mobile.ui.CompanionViewModel
import me.xdan.aperture.mobile.ui.components.LocalDeviceNoun
import me.xdan.aperture.mobile.ui.theme.rememberCompanionHaptics
import me.xdan.aperture.mobile.ui.screens.ClassicSubpageHeader
import me.xdan.aperture.mobile.ui.screens.CollectionTabScreen
import me.xdan.aperture.mobile.ui.screens.CustomizeLibrarySheet
import me.xdan.aperture.mobile.ui.screens.DetailsSheet
import me.xdan.aperture.mobile.ui.screens.DeviceSwitcherSheet
import me.xdan.aperture.mobile.ui.screens.DiscoverScreen
import me.xdan.aperture.mobile.ui.screens.HomeScreen
import me.xdan.aperture.mobile.ui.screens.LaunchOverlay
import me.xdan.aperture.mobile.ui.screens.LibraryLoading
import me.xdan.aperture.mobile.ui.screens.LibraryScreen
import me.xdan.aperture.mobile.ui.screens.MyListTabScreen
import me.xdan.aperture.mobile.ui.screens.NotPairedPrompt
import me.xdan.aperture.mobile.ui.screens.NowPlayingBar
import me.xdan.aperture.mobile.ui.screens.NowPlayingSheet
import me.xdan.aperture.mobile.ui.screens.OnboardingScreen
import me.xdan.aperture.mobile.ui.screens.PairingPage
import me.xdan.aperture.mobile.ui.screens.ProfileSwitcherSheet
import me.xdan.aperture.mobile.ui.screens.SearchFilter
import me.xdan.aperture.mobile.ui.screens.SearchOverlay
import me.xdan.aperture.mobile.ui.screens.SettingsScreen
import me.xdan.aperture.mobile.ui.screens.profileAccentColor
import me.xdan.aperture.mobile.ui.components.deviceIcon
import me.xdan.aperture.mobile.ui.theme.CompanionMotion
import me.xdan.aperture.mobile.ui.theme.CompanionTheme
import me.xdan.aperture.mobile.ui.theme.brandPalette
import me.xdan.aperture.mobile.ui.theme.companionColorScheme
import me.xdan.aperture.mobile.ui.theme.splashPaletteIdFor
import me.xdan.aperture.mobile.ui.theme.splashThemeFor
import me.xdan.aperture.ui.component.ApertureBrandArtwork
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.DefaultThemeId

class MainActivity : ComponentActivity() {
    private val viewModel: CompanionViewModel by viewModels()

    /** where the system splash drew the launcher mark (window px), once it hands over */
    private var splashMark by mutableStateOf<Rect?>(null)
    private var splashView: SplashScreenView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // only a cold launch plays the brand animation; folding or rotating must not replay it
        val playLaunch = savedInstanceState == null
        val splashPrefs = getSharedPreferences("splash", MODE_PRIVATE)
        // Android 13+ shows the splash style set on the previous run; earlier versions, purple
        val shownSplashPaletteId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            splashPaletteIdFor(splashPrefs.getString(KEY_SPLASH_PALETTE, null))
        } else DefaultThemeId
        if (playLaunch && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { view ->
                splashView = view
                splashMark = view.iconView?.let { icon ->
                    val location = IntArray(2).also(icon::getLocationInWindow)
                    // see SPLASH_MARK_FRACTION and tools/generate_brand_assets.py
                    val size = icon.width * SPLASH_MARK_FRACTION
                    val left = location[0] + (icon.width - size) / 2f
                    val top = location[1] + (icon.height - size) / 2f
                    Rect(left, top, left + size, top + size)
                } ?: Rect.Zero
            }
        }
        setContent {
            val paletteId by viewModel.paletteId.collectAsState()
            var launching by rememberSaveable { mutableStateOf(playLaunch) }
            // keep the next launch's system splash in the current theme's colours
            LaunchedEffect(paletteId) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    splashPrefs.getString(KEY_SPLASH_PALETTE, null) != paletteId
                ) {
                    splashScreen.setSplashScreenTheme(splashThemeFor(paletteId))
                    splashPrefs.edit().putString(KEY_SPLASH_PALETTE, paletteId).apply()
                }
            }
            val pairedTv by viewModel.pairedTv.collectAsState()
            val seasonalTouches by viewModel.seasonalTouches.collectAsState()
            CompanionTheme(paletteId) {
                val context = LocalContext.current
                val reducedMotion = remember(context) {
                    Build.FINGERPRINT.equals("robolectric", ignoreCase = true) ||
                        runCatching {
                            android.provider.Settings.Global.getFloat(
                                context.contentResolver,
                                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                                1f
                            ) == 0f
                        }.getOrDefault(false)
                }
                val cs = MaterialTheme.colorScheme
                val snowActive = seasonalTouches && !launching
                val snowPalette = me.xdan.aperture.ui.theme.seasonalSnowPalette(
                    primary = cs.primary,
                    secondary = cs.secondary,
                    tertiary = cs.tertiary,
                    primaryContainer = cs.primaryContainer,
                    onSurface = cs.onSurface,
                    background = cs.background,
                    surfaceContainerLowest = cs.surfaceContainerLowest,
                )
                me.xdan.aperture.ui.theme.ProvideSeasonalSnow(
                    enabled = snowActive,
                    palette = snowPalette,
                    reducedMotion = reducedMotion,
                ) {
                CompositionLocalProvider(
                    LocalDeviceNoun provides (pairedTv?.noun ?: TvRepository.UNKNOWN_NOUN)
                ) {
                    val onboarded by viewModel.onboardingDone.collectAsState()
                    Box(Modifier.fillMaxSize()) {
                        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                            if (!onboarded) OnboardingScreen(viewModel) else CompanionHome(viewModel)
                        }
                        if (snowActive) {
                            me.xdan.aperture.ui.theme.SeasonalSnowOverlay(flakeCount = 34)
                        }
                        if (launching) {
                            val dark = isSystemInDarkTheme()
                            LaunchOverlay(
                                splashPalette = remember {
                                    companionColorScheme(context, shownSplashPaletteId, dark).brandPalette()
                                },
                                palette = MaterialTheme.colorScheme.brandPalette(),
                                splashMark = { splashMark?.takeUnless { it == Rect.Zero } },
                                onFirstFrame = {
                                    splashView?.remove()
                                    splashView = null
                                },
                                onFinished = { launching = false }
                            )
                        }
                    }
                }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onForeground()
    }

    override fun onStop() {
        viewModel.onBackground()
        super.onStop()
    }
}

private const val KEY_SPLASH_PALETTE = "palette_id"

// how much of the splash icon the mark fills (checked on a fold5)
private const val SPLASH_MARK_FRACTION = 100f / 176f * 108f / 72f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompanionHome(viewModel: CompanionViewModel) {
    var tabId by rememberSaveable { mutableStateOf(NavTabIds.HOME) }
    var pairing by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchInitialFilter by remember { mutableStateOf(SearchFilter.ALL) }
    var customizeLibraryOpen by remember { mutableStateOf(false) }
    var deviceSwitcherOpen by remember { mutableStateOf(false) }
    var profileSwitcherOpen by remember { mutableStateOf(false) }
    var jellyfinSignInOpen by remember { mutableStateOf(false) }
    var jellyfinSignInServerUrl by remember { mutableStateOf("") }
    var jellyfinSignInServerName by remember { mutableStateOf("Jellyfin") }
    var jellyfinSignInUser by remember { mutableStateOf("") }
    var librarySubpageHeader by remember { mutableStateOf<ClassicSubpageHeader?>(null) }
    var openEntry by remember { mutableStateOf<LibraryEntry?>(null) }
    var nowPlayingExpanded by rememberSaveable { mutableStateOf(false) }

    val activeMode by viewModel.activeMode.collectAsState()
    val jellyfinSession by viewModel.jellyfinSession.collectAsState()
    val jellyfinUsers by viewModel.jellyfinServerUsers.collectAsState()
    val localPlaybackItem by viewModel.localPlaybackItem.collectAsState()
    val isThisDeviceMode = activeMode == me.xdan.aperture.mobile.data.MobileMode.THIS_DEVICE
    val scope = rememberCoroutineScope()

    val connection by viewModel.connection.collectAsState()
    val library by viewModel.library.collectAsState()
    val nowPlaying by viewModel.nowPlaying.collectAsState()
    val tvState by viewModel.tvState.collectAsState()
    val pairedTv by viewModel.pairedTv.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val selectedProfileId by viewModel.selectedProfileId.collectAsState()
    val navBarStyle by viewModel.navBarStyle.collectAsState()
    val savedTabs by viewModel.navTabs.collectAsState()
    val libraryOrder by viewModel.libraryOrder.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val profiles = tvState?.profiles.orEmpty()
    val activeBrowsingProfile = remember(profiles, selectedProfileId) {
        selectedProfileId?.let { id -> profiles.firstOrNull { it.id == id } }
            ?: profiles.firstOrNull { it.activeOnTv }
    }
    val hasActiveSource = if (isThisDeviceMode) jellyfinSession != null else connection != ConnectionState.NotPaired

    val canControl = if (isThisDeviceMode) jellyfinSession != null else connection == ConnectionState.Connected
    val visibleTabs = remember(savedTabs, library) { resolveTabs(savedTabs, library) }
    val activeTab = visibleTabs.firstOrNull { it.id == tabId } ?: visibleTabs.first()
    if (tabId != activeTab.id) tabId = activeTab.id
    val openContextualSearch: () -> Unit = {
        val lib = library
        val collection = activeTab.collectionKey?.let { key -> lib?.collections?.firstOrNull { it.key == key } }
        searchInitialFilter = when {
            activeTab.id == NavTabIds.DISCOVER -> SearchFilter.DISCOVER
            activeTab.id == NavTabIds.MY_LIST -> SearchFilter.MY_LIST
            collection?.kind == me.xdan.aperture.companion.protocol.CollectionKind.MOVIES -> SearchFilter.MOVIES
            collection?.kind == me.xdan.aperture.companion.protocol.CollectionKind.SHOWS -> SearchFilter.SHOWS
            collection?.kind == me.xdan.aperture.companion.protocol.CollectionKind.DISCOVER -> SearchFilter.DISCOVER
            else -> SearchFilter.ALL
        }
        searchOpen = true
    }

    if (pairing) {
        PairingPage(viewModel, onDone = { pairing = false })
        return
    }

    // back from any non-Home tab returns to Home; Back on Home exits the app natively
    BackHandler(
        enabled = activeTab.id != NavTabIds.HOME &&
            !searchOpen &&
            openEntry == null &&
            !nowPlayingExpanded &&
            !customizeLibraryOpen
    ) {
        tabId = NavTabIds.HOME
    }

    val hasPopupOverlay = searchOpen || openEntry != null || nowPlayingExpanded || customizeLibraryOpen || deviceSwitcherOpen || profileSwitcherOpen || jellyfinSignInOpen
    val isFloatingNav = navBarStyle == NavBarStyle.FLOATING
    val navBarInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val floatingNavHeight = 90.dp + navBarInsetBottom
    val floatingBottomPadding = if (nowPlaying != null) floatingNavHeight + 78.dp else floatingNavHeight
    val hasConnectionBanner = !isThisDeviceMode && connectionMessage(connection, LocalDeviceNoun.current) != null

    Box(Modifier.fillMaxSize()) {
        val parentSnow = me.xdan.aperture.ui.theme.LocalSeasonalSnowState.current
        CompositionLocalProvider(
            me.xdan.aperture.ui.theme.LocalSeasonalSnowState provides if (hasPopupOverlay) me.xdan.aperture.ui.theme.SeasonalSnowState.Disabled else parentSnow
        ) {
        Scaffold(
            containerColor = if (isFloatingNav) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surfaceContainerLow,
            topBar = {
                Column(Modifier.fillMaxWidth()) {
                    if (!isThisDeviceMode) {
                        ConnectionBanner(connection, onRetry = viewModel::reconnect, onPair = { pairing = true })
                    }
                    if (!isFloatingNav) {
                        ClassicFramedTopBar(
                            activeTab = activeTab,
                            subpageHeader = if (activeTab.id == NavTabIds.LIBRARY) librarySubpageHeader else null,
                            hasLibrary = library != null && hasActiveSource,
                            applyStatusBarPadding = !hasConnectionBanner,
                            activeProfile = if (isThisDeviceMode) {
                                jellyfinSession?.let {
                                    me.xdan.aperture.companion.protocol.CompanionProfile(0L, it.userName, "purple", true)
                                }
                            } else activeBrowsingProfile.takeIf { profiles.size > 1 },
                            activeDeviceKind = if (isThisDeviceMode) "phone" else pairedTv?.deviceKind ?: "tv",
                            onOpenProfileSwitcher = { profileSwitcherOpen = true },
                            onOpenDeviceSwitcher = { deviceSwitcherOpen = true },
                            onOpenSearch = openContextualSearch,
                            onCustomizeLibrary = { customizeLibraryOpen = true },
                        )
                    }
                }
            },
            bottomBar = {
                if (!isFloatingNav) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        AnimatedVisibility(
                            visible = nowPlaying != null,
                            enter = expandVertically(CompanionMotion.brandSpatial()) + fadeIn(CompanionMotion.brandEffects()),
                            exit = shrinkVertically(CompanionMotion.brandFastSpatial()) + fadeOut(CompanionMotion.brandFastEffects())
                        ) {
                            nowPlaying?.let { live ->
                                NowPlayingBar(
                                    live = live,
                                    onExpand = { nowPlayingExpanded = true },
                                    onCommand = viewModel::send
                                )
                            }
                        }
                        val haptics = rememberCompanionHaptics()
                        ShortNavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            visibleTabs.forEach { item ->
                                ShortNavigationBarItem(
                                    selected = activeTab.id == item.id,
                                    onClick = {
                                        if (activeTab.id != item.id) {
                                            haptics.tick()
                                            tabId = item.id
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            if (activeTab.id == item.id) item.selectedIcon else item.icon,
                                            contentDescription = null
                                        )
                                    },
                                    label = {
                                        Text(
                                            item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets(0)
        ) { padding ->
            val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val topInset = if (isFloatingNav && !hasConnectionBanner) statusBar else 0.dp
            val effectiveBottomPadding = if (isFloatingNav) floatingBottomPadding else 0.dp
            val contentPadding = PaddingValues(top = if (isFloatingNav) 8.dp else 0.dp, bottom = effectiveBottomPadding)
            val classicFrameShape = RoundedCornerShape(28.dp)
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(
                        top = padding.calculateTopPadding(),
                        bottom = if (isFloatingNav) 0.dp else padding.calculateBottomPadding(),
                    )
                    .then(
                        if (!isFloatingNav) {
                            Modifier
                                .padding(horizontal = 8.dp)
                                .clip(classicFrameShape)
                                .background(MaterialTheme.colorScheme.background)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
                                    shape = classicFrameShape,
                                )
                        } else Modifier
                    )
                    .companionBottomProgressiveBlur(
                        enabled = isFloatingNav && !searchOpen,
                        blurHeight = if (nowPlaying != null) 186.dp else 132.dp,
                        maxRadius = 18.dp,
                    )
            ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    val fromIndex = visibleTabs.indexOfFirst { it.id == initialState.id }
                    val toIndex = visibleTabs.indexOfFirst { it.id == targetState.id }
                    val forward = toIndex >= fromIndex
                    val enterOffset = if (forward) { w: Int -> (w * 0.22f).toInt() } else { w: Int -> -(w * 0.22f).toInt() }
                    val exitOffset = if (forward) { w: Int -> -(w * 0.18f).toInt() } else { w: Int -> (w * 0.18f).toInt() }
                    (slideInHorizontally(
                        animationSpec = CompanionMotion.brandSpatial(),
                        initialOffsetX = enterOffset
                    ) + fadeIn(CompanionMotion.brandFastEffects())) togetherWith
                        (slideOutHorizontally(
                            animationSpec = CompanionMotion.brandFastSpatial(),
                            targetOffsetX = exitOffset
                        ) + fadeOut(CompanionMotion.brandFastEffects()))
                },
                label = "tab",
                modifier = Modifier.fillMaxSize()
            ) { current ->
                val tabParentSnow = me.xdan.aperture.ui.theme.LocalSeasonalSnowState.current
                // immediately detach outgoing tab snow surfaces on frame 0 of a tab transition
                // so snow never lingers in place while the old tab slides/fades out
                CompositionLocalProvider(
                    me.xdan.aperture.ui.theme.LocalSeasonalSnowState provides
                        if (current.id == activeTab.id) tabParentSnow else me.xdan.aperture.ui.theme.SeasonalSnowState.Disabled
                ) {
                val lib = library
                val onOpen: (LibraryEntry) -> Unit = { openEntry = it }
                if (current.id == NavTabIds.HOME && hasActiveSource && lib != null) {
                    HomeScreen(
                        library = lib,
                        topInset = topInset,
                        bottomPadding = effectiveBottomPadding,
                        canPlay = canControl,
                        onOpen = onOpen,
                        onPlay = { media ->
                            if (isThisDeviceMode) viewModel.playOnThisDevice(media, false)
                            else viewModel.playOnTv(media.id)
                        },
                        onResume = { media -> openEntry = lib.entryFor(media) },
                        onOpenSearch = openContextualSearch,
                        librarySource = if (isThisDeviceMode) me.xdan.aperture.companion.protocol.MediaSource.JELLYFIN else tvState?.librarySource.orEmpty(),
                        showHomeBar = isFloatingNav,
                        activeProfileName = if (isThisDeviceMode) jellyfinSession?.userName else activeBrowsingProfile?.name.takeIf { profiles.size > 1 },
                        activeProfileColorId = if (isThisDeviceMode) "purple" else activeBrowsingProfile?.colorId.takeIf { profiles.size > 1 },
                        onOpenProfileSwitcher = if (isThisDeviceMode || profiles.size > 1) ({ profileSwitcherOpen = true }) else null,
                        activeDeviceKind = if (isThisDeviceMode) "phone" else pairedTv?.deviceKind ?: "tv",
                        onOpenDeviceSwitcher = { deviceSwitcherOpen = true },
                    )
                } else {
                Box(Modifier.padding(top = topInset)) {
                    when {
                        current.id == NavTabIds.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            contentPadding = contentPadding,
                            onPair = { pairing = true },
                            onOpenSearch = openContextualSearch,
                            onCustomizeLibrary = { customizeLibraryOpen = true },
                            onOpenDeviceSwitcher = { deviceSwitcherOpen = true },
                            onOpenProfileSwitcher = { profileSwitcherOpen = true },
                            showHeader = isFloatingNav,
                        )
                        !hasActiveSource -> Box(Modifier.padding(contentPadding)) {
                            NotPairedPrompt(
                                onPair = { pairing = true },
                                onSignInJellyfin = {
                                    jellyfinSignInServerUrl = ""
                                    jellyfinSignInServerName = "Jellyfin"
                                    jellyfinSignInUser = ""
                                    jellyfinSignInOpen = true
                                }
                            )
                        }
                        lib == null -> LibraryLoading(Modifier.padding(contentPadding))
                        current.id == NavTabIds.DISCOVER -> DiscoverScreen(
                            library = lib,
                            contentPadding = contentPadding,
                            onOpen = onOpen,
                            onOpenSearch = openContextualSearch,
                            showHeader = isFloatingNav,
                        )
                        current.id == NavTabIds.MY_LIST -> MyListTabScreen(
                            library = lib,
                            contentPadding = contentPadding,
                            onOpen = onOpen,
                            onOpenSearch = openContextualSearch,
                            showHeader = isFloatingNav,
                        )
                        current.collectionKey != null -> {
                            val collection = lib.collections.firstOrNull { it.key == current.collectionKey }
                            if (collection != null) {
                                CollectionTabScreen(
                                    collection = collection,
                                    library = lib,
                                    contentPadding = contentPadding,
                                    onOpen = onOpen,
                                    onOpenSearch = openContextualSearch,
                                    showHeader = isFloatingNav,
                                )
                            } else {
                                LibraryScreen(
                                    library = lib,
                                    libraryOrder = libraryOrder,
                                    contentPadding = contentPadding,
                                    onOpen = onOpen,
                                    onOpenSearch = openContextualSearch,
                                    onCustomizeLibrary = { customizeLibraryOpen = true },
                                    showHeader = isFloatingNav,
                                    onSubpageHeaderChange = { librarySubpageHeader = it },
                                )
                            }
                        }
                        else -> LibraryScreen(
                            library = lib,
                            libraryOrder = libraryOrder,
                            contentPadding = contentPadding,
                            onOpen = onOpen,
                            onOpenSearch = openContextualSearch,
                            onCustomizeLibrary = { customizeLibraryOpen = true },
                            showHeader = isFloatingNav,
                            onSubpageHeaderChange = { librarySubpageHeader = it },
                        )
                    }
                }
                }
                }
            }
            }
        }
        }

        // Tempo-matched floating bottom chrome: scrim + mini player + floating pill nav bar
        if (isFloatingNav && !searchOpen) {
            AnimatedVisibility(
                visible = true,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(CompanionMotion.brandFastEffects()),
                exit = fadeOut(CompanionMotion.brandFastEffects()),
            ) {
                BottomChromeScrim(height = if (nowPlaying != null) 196.dp else 128.dp)
            }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                AnimatedVisibility(
                    visible = nowPlaying != null,
                    enter = expandVertically(CompanionMotion.brandSpatial()) + fadeIn(CompanionMotion.brandEffects()),
                    exit = shrinkVertically(CompanionMotion.brandFastSpatial()) + fadeOut(CompanionMotion.brandFastEffects()),
                ) {
                    nowPlaying?.let { live ->
                        NowPlayingBar(
                            live = live,
                            onExpand = { nowPlayingExpanded = true },
                            onCommand = viewModel::send,
                        )
                    }
                }
                FloatingNavBar(
                    tabs = visibleTabs,
                    selectedId = activeTab.id,
                    onSelect = { tabId = it },
                )
            }
        }

        // floating M3 Expressive pill snackbar directly above the bottom chrome
        CompanionFeedbackHost(
            feedback = feedback,
            onDismiss = viewModel::dismissFeedback,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .padding(bottom = when {
                    isFloatingNav && nowPlaying != null -> 160.dp
                    isFloatingNav -> 82.dp
                    nowPlaying != null -> 150.dp
                    else -> 80.dp
                }),
        )

        // global search overlay accessible from every screen, with predictive back
        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(CompanionMotion.brandFastEffects()) + scaleIn(
                initialScale = 0.96f,
                animationSpec = CompanionMotion.brandSpatial()
            ),
            exit = fadeOut(CompanionMotion.brandFastEffects()) + scaleOut(
                targetScale = 0.96f,
                animationSpec = CompanionMotion.brandFastSpatial()
            )
        ) {
            SearchOverlay(
                library = library,
                onDismiss = { searchOpen = false },
                onOpen = { entry -> openEntry = entry },
                initialFilter = searchInitialFilter,
            )
        }
    }

    // re-resolve against the latest library so progress and favourites stay current
    val entry = openEntry?.let { e ->
        val lib = library
        when (e) {
            is LibraryEntry.Movie -> lib?.items?.firstOrNull { it.id == e.media.id }?.let(LibraryEntry::Movie) ?: e
            is LibraryEntry.Show -> lib?.show(e.group.title)?.let(LibraryEntry::Show) ?: e
        }
    }
    if (entry != null) {
        DetailsSheet(
            entry = entry,
            canControlTv = canControl,
            isDiscover = (entry as? LibraryEntry.Movie)?.media?.let { library?.isDiscover(it) } == true,
            isThisDeviceMode = isThisDeviceMode,
            onDismiss = { openEntry = null },
            onPlay = { media, fromStart ->
                viewModel.playOnTv(media.id, fromStart)
                openEntry = null
            },
            onFavourite = { media, fav -> viewModel.setFavourite(media.id, fav) },
            onPlayLocally = if (jellyfinSession != null) {
                { media, fromStart ->
                    viewModel.playOnThisDevice(media, fromStart)
                    openEntry = null
                }
            } else null
        )
    }
    localPlaybackItem?.let { item ->
        me.xdan.aperture.mobile.ui.screens.MobilePlayerScreen(
            item = item,
            jellyfin = viewModel.jellyfinRepository,
            viewModel = viewModel,
            onPlayNext = viewModel::playNextLocalEpisode,
            onFallbackTranscode = viewModel::retryLocalPlaybackWithTranscode,
            onClose = viewModel::closeLocalPlayer
        )
    }

    val live = nowPlaying
    if (nowPlayingExpanded && live != null) {
        NowPlayingSheet(
            live = live,
            library = library,
            onDismiss = { nowPlayingExpanded = false },
            onCommand = viewModel::send,
            onOpenDetails = { openEntry = it },
            onFavourite = { mediaId, fav -> viewModel.setFavourite(mediaId, fav) },
            loadFrame = viewModel::chapterFrame,
        )
    } else if (live == null) {
        nowPlayingExpanded = false
    }

    val lib = library
    if (customizeLibraryOpen && lib != null) {
        CustomizeLibrarySheet(
            libraryOrder = libraryOrder,
            library = lib,
            onSave = viewModel::setLibraryOrder,
            onReset = viewModel::resetLibraryOrder,
            onDismiss = { customizeLibraryOpen = false }
        )
    }

    if (deviceSwitcherOpen) {
        DeviceSwitcherSheet(
            devices = pairedDevices,
            activeDevice = pairedTv,
            connection = connection,
            isThisDeviceActive = isThisDeviceMode,
            jellyfinSubtitle = jellyfinSession?.let { "${it.serverName} · ${it.userName}" } ?: "Sign in to Jellyfin",
            onSelectThisDevice = {
                if (jellyfinSession != null) viewModel.useThisDevice()
                else {
                    jellyfinSignInServerUrl = ""
                    jellyfinSignInServerName = "Jellyfin"
                    jellyfinSignInUser = ""
                    jellyfinSignInOpen = true
                }
            },
            onSelectDevice = viewModel::switchDevice,
            onRemoveDevice = viewModel::forgetDevice,
            onPairNew = { pairing = true },
            onDismiss = { deviceSwitcherOpen = false },
        )
    }

    if (profileSwitcherOpen) {
        if (isThisDeviceMode && jellyfinSession != null) {
            me.xdan.aperture.mobile.ui.screens.JellyfinProfileSwitcherSheet(
                users = jellyfinUsers,
                activeUserId = jellyfinSession?.userId,
                serverName = jellyfinSession?.serverName ?: "Jellyfin",
                onSelectUser = { user ->
                    if (user.isSignedIn) {
                        scope.launch { viewModel.switchJellyfinProfile(user.id) }
                    } else {
                        jellyfinSignInServerUrl = user.serverUrl
                        jellyfinSignInServerName = user.serverName
                        jellyfinSignInUser = user.name
                        jellyfinSignInOpen = true
                    }
                },
                onAddAccount = {
                    jellyfinSignInServerUrl = jellyfinSession?.serverUrl.orEmpty()
                    jellyfinSignInServerName = jellyfinSession?.serverName ?: "Jellyfin"
                    jellyfinSignInUser = ""
                    jellyfinSignInOpen = true
                },
                onDismiss = { profileSwitcherOpen = false },
            )
        } else if (profiles.isNotEmpty()) {
            ProfileSwitcherSheet(
                profiles = profiles,
                selectedProfileId = selectedProfileId,
                deviceNoun = LocalDeviceNoun.current,
                onSelectProfile = viewModel::selectProfile,
                onDismiss = { profileSwitcherOpen = false },
            )
        }
    }

    if (jellyfinSignInOpen) {
        me.xdan.aperture.mobile.ui.screens.MobileJellyfinSignInSheet(
            viewModel = viewModel,
            initialServerUrl = jellyfinSignInServerUrl,
            initialServerName = jellyfinSignInServerName,
            initialUsername = jellyfinSignInUser,
            onSignedIn = { jellyfinSignInOpen = false },
            onDismiss = { jellyfinSignInOpen = false },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingNavBar(
    tabs: List<ResolvedTab>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    val haptics = rememberCompanionHaptics()
    val scope = rememberCoroutineScope()
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val density = LocalDensity.current

    var isScrubbing by remember { mutableStateOf(false) }
    var fingerLeanPx by remember { mutableFloatStateOf(0f) }

    val selectedIndex = tabs.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val currentTabs by rememberUpdatedState(tabs)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // expressive squash-and-stretch + corner-radius morph pulse on every tab snap (matches Tempo)
    val snapPulse = remember { Animatable(0f) }
    val firstSelection = remember { booleanArrayOf(true) }
    LaunchedEffect(selectedIndex) {
        if (firstSelection[0]) {
            firstSelection[0] = false
        } else {
            snapPulse.snapTo(1f)
            snapPulse.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 440f)
            )
        }
    }

    val pillColor by animateColorAsState(
        targetValue = if (isScrubbing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
        animationSpec = CompanionMotion.brandFastEffects(),
        label = "pillColor"
    )
    val baseScaleX by animateFloatAsState(
        targetValue = if (isScrubbing) 1.03f else 1f,
        animationSpec = CompanionMotion.brandFastSpatial(),
        label = "pillBaseScaleX"
    )
    val baseScaleY by animateFloatAsState(
        targetValue = if (isScrubbing) 1.10f else 1f,
        animationSpec = CompanionMotion.brandFastSpatial(),
        label = "pillBaseScaleY"
    )
    val pillElevation by animateDpAsState(
        targetValue = if (isScrubbing) 8.dp else 0.dp,
        animationSpec = CompanionMotion.brandFastSpatial(),
        label = "pillElevation"
    )

    val pulse = snapPulse.value
    val morph = (abs(pulse) + if (isScrubbing) 0.4f else 0f).coerceIn(0f, 1f)
    val pillCorner = (29f - 9f * morph).dp
    val pillScaleX = (baseScaleX + 0.08f * pulse).coerceIn(0.92f, 1.14f)
    val pillScaleY = (baseScaleY - 0.09f * pulse).coerceIn(0.88f, 1.16f)

    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .seasonalSnowCap(cornerInset = 28.dp, maxHeight = 4.6.dp, shedVersion = selectedIndex, seedBias = 17, catchChance = 0.56f)
        ) {
            BoxWithConstraints(
                Modifier
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .fillMaxWidth()
            ) {
                val count = tabs.size.coerceAtLeast(1)
                val slotWidth = maxWidth / count
                val totalWidthPx = with(density) { maxWidth.toPx() }
                val slotWidthPx = totalWidthPx / count
                val currentTotalWidthPx by rememberUpdatedState(totalWidthPx)
                val currentSlotWidthPx by rememberUpdatedState(slotWidthPx)

                val maxOffPx = (totalWidthPx - slotWidthPx).coerceAtLeast(0f)
                val targetOffsetPx = (slotWidthPx * selectedIndex + if (isScrubbing) fingerLeanPx else 0f)
                    .coerceIn(0f, maxOffPx)
                val animatedOffsetPx by animateFloatAsState(
                    targetValue = targetOffsetPx,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
                    label = "pillOffsetPx"
                )

                fun computeLean(pointerX: Float, slotIdx: Int, sW: Float, tW: Float): Float {
                    val slotCenter = slotIdx * sW + sW / 2f
                    val rawPull = (pointerX - slotCenter) * 0.22f
                    val maxLean = (sW * 0.16f).coerceAtMost(tW * 0.08f)
                    val clamped = rawPull.coerceIn(-maxLean, maxLean)
                    return when {
                        slotIdx == 0 && clamped < 0f -> 0f
                        slotIdx >= currentTabs.lastIndex && clamped > 0f -> 0f
                        else -> clamped
                    }
                }

                // opaque M3 Expressive pill: magnetically snaps to each tab with squash-and-stretch + corner morph.
                Surface(
                    shape = RoundedCornerShape(pillCorner),
                    color = pillColor,
                    shadowElevation = pillElevation,
                    modifier = Modifier
                        .offset { IntOffset(x = animatedOffsetPx.roundToInt(), y = 0) }
                        .width(slotWidth)
                        .height(58.dp)
                        .graphicsLayer {
                            scaleX = pillScaleX
                            scaleY = pillScaleY
                        }
                ) {}

                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .pointerInput(count) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downX = down.position.x
                                var activeScrub = false

                                val holdJob = scope.launch {
                                    delay(150L)
                                    if (!activeScrub) {
                                        activeScrub = true
                                        isScrubbing = true
                                        val sW = currentSlotWidthPx
                                        val tW = currentTotalWidthPx
                                        fingerLeanPx = computeLean(downX, currentSelectedIndex, sW, tW)
                                        haptics.contextClick()
                                    }
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        val sW = currentSlotWidthPx
                                        val tW = currentTotalWidthPx
                                        if (!change.pressed) {
                                            holdJob.cancel()
                                            if (!activeScrub) {
                                                val tappedIdx = (change.position.x / sW).toInt().coerceIn(0, currentTabs.lastIndex)
                                                if (tappedIdx != currentSelectedIndex) {
                                                    haptics.tick()
                                                    currentOnSelect(currentTabs[tappedIdx].id)
                                                }
                                            }
                                            break
                                        }
                                        val dx = abs(change.position.x - downX)
                                        if (!activeScrub && dx > touchSlop) {
                                            holdJob.cancel()
                                            activeScrub = true
                                            isScrubbing = true
                                            haptics.contextClick()
                                        }
                                        if (activeScrub) {
                                            change.consume()
                                            val idx = (change.position.x / sW).toInt().coerceIn(0, currentTabs.lastIndex)
                                            fingerLeanPx = computeLean(change.position.x, idx, sW, tW)
                                            if (idx != currentSelectedIndex) {
                                                haptics.tick()
                                                currentOnSelect(currentTabs[idx].id)
                                            }
                                        }
                                    }
                                } finally {
                                    holdJob.cancel()
                                    if (activeScrub) {
                                        isScrubbing = false
                                        fingerLeanPx = 0f
                                    }
                                }
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab.id == selectedId
                        val activeContent = if (isScrubbing) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = CompanionMotion.brandFastEffects(),
                            label = "navContent"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isSelected && isScrubbing -> 1.15f
                                isSelected -> 1.06f
                                else -> 1f
                            },
                            animationSpec = CompanionMotion.brandFastSpatial(),
                            label = "navIconScale"
                        )
                        val bloomScale by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0.4f,
                            animationSpec = CompanionMotion.brandFastSpatial(),
                            label = "navBloom"
                        )
                        val bloomShape = navTabBloomShape(tab.id)
                        val bloomColor = if (isScrubbing) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        }
                        CompositionLocalProvider(LocalContentColor provides contentColor) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .padding(horizontal = 2.dp)
                                    .semantics(mergeDescendants = true) {
                                        selected = isSelected
                                        role = Role.Tab
                                        onClick {
                                            if (!isSelected) currentOnSelect(tab.id)
                                            true
                                        }
                                    }
                            ) {
                                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                    if (isSelected) {
                                        Box(
                                            Modifier
                                                .size(30.dp)
                                                .graphicsLayer {
                                                    scaleX = bloomScale
                                                    scaleY = bloomScale
                                                    rotationZ = pulse * 24f
                                                }
                                                .clip(bloomShape)
                                                .background(bloomColor)
                                        )
                                    }
                                    Icon(
                                        if (isSelected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                }
                                Text(
                                    tab.label,
                                    style = if (isSelected) {
                                        CompanionEmphasizedType.labelEmphasized.copy(
                                            fontSize = TextUnit(11f, TextUnitType.Sp),
                                            lineHeight = TextUnit(14f, TextUnitType.Sp),
                                        )
                                    } else {
                                        MaterialTheme.typography.labelSmall
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun connectionMessage(connection: ConnectionState, noun: String): String? = when (connection) {
    ConnectionState.Connected, ConnectionState.NotPaired -> null
    ConnectionState.Connecting -> "Connecting to your $noun…"
    is ConnectionState.Offline -> "Can't reach your $noun · Is Aperture open on it?"
    ConnectionState.Revoked -> "This phone was removed on the $noun"
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectionBanner(connection: ConnectionState, onRetry: () -> Unit, onPair: () -> Unit) {
    val message = connectionMessage(connection, LocalDeviceNoun.current)
    AnimatedVisibility(visible = message != null, enter = expandVertically(), exit = shrinkVertically()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (connection == ConnectionState.Connecting) {
                    LoadingIndicator(Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(message.orEmpty(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                when (connection) {
                    is ConnectionState.Offline -> TextButton(onClick = onRetry) { Text("Retry") }
                    ConnectionState.Revoked -> TextButton(onClick = onPair) { Text("Pair again") }
                    else -> Unit
                }
            }
        }
    }
}

/**
 * seamless outer top bar for Classic framed navigation mode. Lives in the same
 * `surfaceContainerLow` chrome band as the bottom bar, wrapping the `28.dp` rounded content
 * viewport: shows the Aperture mark + Search on Home, title + Reorder + Search on Library,
 * back + title + Search on pushed Library subpages, and title + Search on Settings / pinned tabs
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ClassicFramedTopBar(
    activeTab: ResolvedTab,
    subpageHeader: ClassicSubpageHeader?,
    hasLibrary: Boolean,
    applyStatusBarPadding: Boolean,
    activeProfile: me.xdan.aperture.companion.protocol.CompanionProfile? = null,
    activeDeviceKind: String? = null,
    onOpenProfileSwitcher: () -> Unit = {},
    onOpenDeviceSwitcher: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onCustomizeLibrary: () -> Unit,
) {
    val palette = MaterialTheme.colorScheme.brandPalette()
    val headerKey = Triple(activeTab.id, subpageHeader?.title, subpageHeader?.subtitle)
    val enterEffects = CompanionMotion.brandEffects<Float>()
    val exitEffects = CompanionMotion.brandFastEffects<Float>()
    val slideSpatial = CompanionMotion.brandFastSpatial<IntOffset>()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = headerKey,
            transitionSpec = {
                (fadeIn(enterEffects) + slideInVertically(slideSpatial) { it / 4 }) togetherWith
                    (fadeOut(exitEffects) + slideOutVertically(slideSpatial) { -it / 4 })
            },
            label = "classicTopBar",
            modifier = Modifier.weight(1f),
        ) { (tabId, subTitle, subCount) ->
            when {
                subTitle != null && subpageHeader != null -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = subpageHeader.onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = subTitle,
                                style = CompanionEmphasizedType.titleEmphasized,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subCount.isNullOrBlank()) {
                                Text(
                                    text = subCount,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                tabId == NavTabIds.HOME -> {
                    Row(
                        modifier = Modifier.padding(start = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ApertureBrandArtwork(
                            modifier = Modifier.size(30.dp),
                            palette = palette,
                        )
                        Text(
                            text = "Aperture",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = palette.play,
                            maxLines = 1,
                        )
                    }
                }
                else -> {
                    Text(
                        text = activeTab.label,
                        style = CompanionEmphasizedType.headlineSmallEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }

        if (subpageHeader == null && activeTab.id == NavTabIds.LIBRARY && hasLibrary) {
            IconButton(onClick = onCustomizeLibrary) {
                Icon(Icons.Rounded.SwapVert, contentDescription = "Reorder library")
            }
        }
        if (activeDeviceKind != null && subpageHeader == null && activeTab.id == NavTabIds.HOME) {
            Surface(
                onClick = onOpenDeviceSwitcher,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                modifier = Modifier.padding(end = 6.dp).size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(deviceIcon(activeDeviceKind), contentDescription = "Switch device", modifier = Modifier.size(19.dp))
                }
            }
        }
        if (activeProfile != null && subpageHeader == null) {
            Surface(
                onClick = onOpenProfileSwitcher,
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = profileAccentColor(activeProfile.colorId),
                contentColor = Color(0xFF121016),
                modifier = Modifier.padding(end = 6.dp).size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = activeProfile.name.trim().firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        if (hasLibrary) {
            Surface(
                onClick = onOpenSearch,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
