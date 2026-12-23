package me.xdan.aperture.ui.navigation

import me.xdan.aperture.domain.model.MediaKey

import androidx.tv.material3.pointerFocusRegion
import me.xdan.aperture.ui.platform.onMouseEnterExit
import me.xdan.aperture.ui.platform.LocalDesktopShortcuts
import me.xdan.aperture.ui.platform.LocalDesktopTitleBarInset
import me.xdan.aperture.ui.platform.usesMouse
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState

import me.xdan.aperture.ui.platform.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Videocam
import me.xdan.aperture.data.jellyfin.isDiscover
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.tv.material3.*
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.xdan.aperture.ui.screen.home.HomeScreen
import me.xdan.aperture.ui.screen.search.SearchScreen
import me.xdan.aperture.ui.screen.player.PlayerScreen
import me.xdan.aperture.ui.screen.home.HomeViewModel
import me.xdan.aperture.ui.screen.details.MediaDetailsModal
import me.xdan.aperture.ui.screen.onboarding.OnboardingScreen
import me.xdan.aperture.ui.screen.settings.SettingsScreen
import me.xdan.aperture.ui.screen.mylist.MyListScreen
import me.xdan.aperture.ui.screen.library.MoviesScreen
import me.xdan.aperture.ui.screen.library.ShowsScreen
import me.xdan.aperture.ui.component.ProvideFocusMemory
import me.xdan.aperture.ui.component.MediaContextMenu
import me.xdan.aperture.ui.component.DrawerFocusForeground
import me.xdan.aperture.ui.component.AnimatedDrawerFocus
import me.xdan.aperture.ui.component.ApertureBrandMark
import me.xdan.aperture.ui.screen.actions.MediaActionsViewModel
import me.xdan.aperture.ui.screen.onboarding.AppTutorial
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NavGraph(
    backstack: NavBackStack<Destination>,
    onNavigate: (Destination) -> Unit,
    mainViewModel: me.xdan.aperture.ui.MainViewModel = koinViewModel(),
    onPlayerStateChanged: (Boolean) -> Unit = {},
    onPreviewAmbientMode: () -> Unit = {}
) {
    val homeViewModel: HomeViewModel = koinViewModel()
    val searchViewModel: me.xdan.aperture.ui.screen.search.SearchViewModel = koinViewModel()
    val searchQuery by searchViewModel.query.collectAsState()
    val desktopSearchFocusRequester = remember { FocusRequester() }
    val profilesViewModel: me.xdan.aperture.ui.screen.profiles.ProfilesViewModel = koinViewModel()
    val profiles by profilesViewModel.profiles.collectAsState()
    val activeProfileId by profilesViewModel.activeProfileId.collectAsState()
    val profileRepository: me.xdan.aperture.domain.repository.ProfileRepository = org.koin.compose.koinInject()
    val libraryMode by profileRepository.activeLibraryMode.collectAsState(me.xdan.aperture.domain.model.LibraryMode.LOCAL)
    val jellyfinCatalog: me.xdan.aperture.data.jellyfin.JellyfinCatalog = org.koin.compose.koinInject()
    val allJellyfinLibraries by jellyfinCatalog.libraries.collectAsState(emptyList())
    val sidebarRepository: me.xdan.aperture.domain.sidebar.SidebarRepository = org.koin.compose.koinInject()
    val sidebarLayout by sidebarRepository.layout.collectAsState(me.xdan.aperture.domain.sidebar.SidebarLayout())
    val allSidebarCandidates = remember(libraryMode, allJellyfinLibraries) {
        sidebarCandidates(libraryMode, allJellyfinLibraries)
    }
    val hiddenLibraryHubEntries = remember(allSidebarCandidates, allJellyfinLibraries, sidebarLayout) {
        val libById = allJellyfinLibraries.associateBy { it.id }
        allSidebarCandidates
            .filter { it.key in sidebarLayout.hidden }
            .map { entry ->
                val resolvedIcon = SidebarIcons.byId(sidebarLayout.icons[entry.key]) ?: entry.icon
                val libId = (entry.destination as? Destination.Library)?.libraryId
                me.xdan.aperture.ui.screen.libraryhub.LibraryHubEntry(
                    key = entry.key,
                    label = entry.label,
                    icon = resolvedIcon,
                    destination = entry.destination,
                    libraryId = libId,
                    primaryImageTag = libId?.let { libById[it]?.primaryImageTag },
                )
            }
    }
    val sidebarEntries = remember(allSidebarCandidates, sidebarLayout) {
        val byKey = allSidebarCandidates.associateBy { it.key }
        val visible = sidebarLayout.arrange(allSidebarCandidates.map { it.key }).mapNotNull(byKey::get)
            .map { entry -> SidebarIcons.byId(sidebarLayout.icons[entry.key])?.let { entry.copy(icon = it) } ?: entry }
        visible + SidebarEntry("library_hub", "Library", Icons.Rounded.VideoLibrary, Destination.LibraryHub)
    }
    val mediaActionsViewModel: MediaActionsViewModel = koinViewModel()
    val mediaActionState by mediaActionsViewModel.state.collectAsState()
    val currentDestination = backstack.last()
    val showDrawer = currentDestination !is Destination.Player
    val isSubpage = showDrawer && backstack.size > 1 && (
        currentDestination is Destination.Category ||
            currentDestination is Destination.Collection ||
            currentDestination is Destination.AllTitles ||
            backstack.getOrNull(backstack.lastIndex - 1) is Destination.LibraryHub
        )
    val subpageParentLabel = if (!isSubpage) {
        null
    } else {
        when (val parent = backstack.getOrNull(backstack.lastIndex - 1)) {
            is Destination.Categories -> "Categories"
            is Destination.LibraryHub -> "Library"
            is Destination.Movies -> "Movies"
            is Destination.Shows -> "TV Shows"
            is Destination.Library -> allJellyfinLibraries.firstOrNull { it.id == parent.libraryId }?.name ?: "Collections"
            else -> "Back"
        }
    }
    val currentFocusKey = backstack.lastOrNull { it !is Destination.Player }?.focusKey()
    val activeSidebarKey = remember(backstack.toList(), sidebarEntries) {
        val visibleKeys = buildSet {
            add("home")
            sidebarEntries.forEach { add(it.key) }
            add("settings")
        }
        backstack.asReversed().firstNotNullOfOrNull { dest ->
            val key = when (dest) {
                is Destination.Category -> "categories"
                is Destination.AllTitles -> "library_hub"
                else -> dest.focusKey()
            }
            key?.takeIf { it in visibleKeys }
        } ?: "home"
    }

    LaunchedEffect(currentDestination is Destination.Player) {
        onPlayerStateChanged(currentDestination is Destination.Player)
    }
    
    var selectedMediaId by remember { mutableStateOf<Long?>(null) }
    var selectedEpisodeOnly by remember { mutableStateOf(false) }
    var detailsAwaitingFocusReturn by remember { mutableStateOf(false) }
    var contextMediaId by remember { mutableStateOf<Long?>(null) }
    var contextFromContinue by remember { mutableStateOf(false) }
    var contextEpisodeOnly by remember { mutableStateOf(false) }
    var contextOpensToRight by remember { mutableStateOf(true) }
    var contextFocusRequester by remember { mutableStateOf<FocusRequester?>(null) }
    val lastFocusedRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    var homeRestoreFocusKey by remember { mutableStateOf<String?>(null) }
    var settingsRestoreFocusKey by remember { mutableStateOf<String?>(null) }
    var playerOriginFocusKey by remember { mutableStateOf<String?>(null) }
    var pendingPlayerFocusRestore by remember { mutableStateOf<String?>(null) }
    val playJellyfin: (MediaKey.Jellyfin, Boolean) -> Unit = { key, fromStart ->
        playerOriginFocusKey = currentFocusKey
        onNavigate(Destination.Player(key, fromStart))
    }
    var isRescanVisible by remember { mutableStateOf(false) }
    val homeDrawerRequester = remember { FocusRequester() }
    val searchDrawerRequester = remember { FocusRequester() }
    val moviesDrawerRequester = remember { FocusRequester() }
    val showsDrawerRequester = remember { FocusRequester() }
    val myListDrawerRequester = remember { FocusRequester() }
    val categoriesDrawerRequester = remember { FocusRequester() }
    val libraryHubDrawerRequester = remember { FocusRequester() }
    val settingsDrawerRequester = remember { FocusRequester() }
    val homeContentEntryRequester = remember { FocusRequester() }
    val searchContentEntryRequester = remember { FocusRequester() }
    val settingsContentEntryRequester = remember { FocusRequester() }
    val myListContentEntryRequester = remember { FocusRequester() }
    val categoriesContentEntryRequester = remember { FocusRequester() }
    val libraryHubContentEntryRequester = remember { FocusRequester() }
    val moviesContentEntryRequester = remember { FocusRequester() }
    val showsContentEntryRequester = remember { FocusRequester() }
    // mutable: each Jellyfin library adds its own entry ("library:<id>")
    val drawerRequesters = remember {
        mutableMapOf(
            "home" to homeDrawerRequester,
            "search" to searchDrawerRequester,
            "movies" to moviesDrawerRequester,
            "shows" to showsDrawerRequester,
            "my_list" to myListDrawerRequester,
            "categories" to categoriesDrawerRequester,
            "library_hub" to libraryHubDrawerRequester,
            "settings" to settingsDrawerRequester
        )
    }
    val contentEntryRequesters = remember {
        mutableMapOf(
            "home" to homeContentEntryRequester,
            "search" to searchContentEntryRequester,
            "movies" to moviesContentEntryRequester,
            "shows" to showsContentEntryRequester,
            "my_list" to myListContentEntryRequester,
            "categories" to categoriesContentEntryRequester,
            "library_hub" to libraryHubContentEntryRequester,
            "settings" to settingsContentEntryRequester
        )
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var drawerFocusHandoff by remember { mutableStateOf(false) }
    var drawerOpeningRequested by remember { mutableStateOf(false) }
    var drawerHasFocus by remember { mutableStateOf(false) }
    val drawerFocusAllowed = showDrawer && selectedMediaId == null &&
        contextMediaId == null && contextFocusRequester == null && !detailsAwaitingFocusReturn
    val drawerCanReceiveFocus = drawerFocusAllowed && !drawerFocusHandoff && !isSubpage
    val focusScope = rememberCoroutineScope()
    val pendingFocusJob = remember { arrayOfNulls<Job>(1) }

    fun requestFocusWhenReady(
        requester: FocusRequester?,
        fallback: FocusRequester? = null,
        onFinished: (Boolean) -> Unit = {}
    ) {
        pendingFocusJob[0]?.cancel()
        if (requester == null && fallback == null) return
        pendingFocusJob[0] = focusScope.launch {
            delay(150.milliseconds)
            repeat(10) {
                val restored = requester?.let {
                    runCatching { it.requestFocus() }.getOrDefault(false)
                } == true || fallback?.let {
                    runCatching { it.requestFocus() }.getOrDefault(false)
                } == true
                if (restored) {
                    onFinished(true)
                    return@launch
                }
                delay(100.milliseconds)
            }
            onFinished(false)
        }
    }

    LaunchedEffect(drawerFocusAllowed, drawerFocusHandoff, drawerState.currentValue) {
        if (!drawerFocusAllowed || drawerFocusHandoff) {
            // disable sidebar entry until the destination content owns focus
            // the TV drawer otherwise opens itself when a page's old focus
            // target is disposed, or while a closing window hands focus back
            drawerOpeningRequested = false
            if (!drawerFocusAllowed) requestFocusWhenReady(null)
            drawerState.setValue(DrawerValue.Closed)
        }
    }

    // every drawer item returns to the content page that opened the drawer
    // its label is a destination, but the drawer itself is an overlay on the
    // current destination, so Right must not jump into the hovered label
    val drawerReturnFocusRequester = currentFocusKey?.let { key ->
        lastFocusedRequesters[key] ?: contentEntryRequesters[key]
    }
    val navigateFromDrawer: (Destination) -> Unit = drawerNavigate@ { destination ->
        if (destination.focusKey() == currentFocusKey) return@drawerNavigate
        if (
            currentDestination is Destination.Home &&
            destination !is Destination.Home
        ) {
            lastFocusedRequesters.remove("home")
            homeRestoreFocusKey = HOME_DEFAULT_FOCUS_KEY
        }
        if (
            currentDestination is Destination.Settings &&
            destination !is Destination.Settings
        ) {
            lastFocusedRequesters.remove("settings")
            settingsRestoreFocusKey = null
        }
        if (destination is Destination.Home) {
            lastFocusedRequesters.remove("home")
            homeRestoreFocusKey = HOME_DEFAULT_FOCUS_KEY
        }
        if (destination is Destination.Movies) {
            // A requester remembered from a previous Movies composition may
            // point to an off-screen or disposed grid card after visiting a
            // different tab. A genuine tab switch re-enters at the first card;
            // simply opening and closing the drawer still preserves position
            lastFocusedRequesters.remove("movies")
        }
        if (destination is Destination.Search) {
            lastFocusedRequesters.remove("search")
        }
        if (destination is Destination.Shows) {
            lastFocusedRequesters.remove("shows")
        }
        if (destination is Destination.MyList) {
            lastFocusedRequesters.remove("my_list")
        }
        if (destination is Destination.Categories) {
            lastFocusedRequesters.remove("categories")
        }
        if (destination is Destination.Settings) {
            lastFocusedRequesters.remove("settings")
            settingsRestoreFocusKey = null
        }
        if (destination is Destination.Library) {
            lastFocusedRequesters.remove(destination.focusKey())
        }
        while (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
        if (destination !is Destination.Home) backstack.add(destination)
    }
    val openDrawer: () -> Unit = {
        requestFocusWhenReady(null)
        drawerFocusHandoff = false
        drawerOpeningRequested = true
        val targetRequester = drawerRequesters[activeSidebarKey] ?: homeDrawerRequester
        pendingFocusJob[0]?.cancel()
        pendingFocusJob[0] = focusScope.launch {
            runCatching { targetRequester.requestFocus() }
            drawerState.setValue(DrawerValue.Open)
            kotlinx.coroutines.yield()
            runCatching { targetRequester.requestFocus() }
            drawerOpeningRequested = false
        }
    }
    val popSubpage: () -> Unit = {
        if (backstack.size > 1) {
            backstack.removeAt(backstack.lastIndex)
            val parentKey = backstack.lastOrNull { it !is Destination.Player }?.focusKey()
            if (!usesMouse && parentKey != null) {
                val primary = lastFocusedRequesters[parentKey]
                val fallback = contentEntryRequesters.getOrPut(parentKey) { FocusRequester() }
                requestFocusWhenReady(primary ?: fallback, fallback)
            }
        }
    }
    val pushSubpage: (Destination) -> Unit = { target ->
        drawerState.setValue(DrawerValue.Closed)
        backstack.add(target)
        val targetKey = target.focusKey()
        if (!usesMouse && targetKey != null) {
            val entry = contentEntryRequesters.getOrPut(targetKey) { FocusRequester() }
            requestFocusWhenReady(entry)
        }
    }
    val desktopShortcuts = LocalDesktopShortcuts.current
    val titleBarInsetDp = LocalDesktopTitleBarInset.current.dp
    // desktop: persistent collapsible sidebar rail, completely independent of TV drawer focus handoffs.
    var desktopSidebarOpen by remember { mutableStateOf(true) }
    var desktopScreenFilterQuery by remember { mutableStateOf("") }
    LaunchedEffect(currentDestination) {
        desktopScreenFilterQuery = ""
    }
    val toggleDesktopSidebar: () -> Unit = {
        desktopSidebarOpen = !desktopSidebarOpen
    }
    DisposableEffect(desktopShortcuts, currentDestination) {
        desktopShortcuts?.openSearch = {
            if (currentDestination.supportsDesktopTopFilter()) {
                runCatching { desktopSearchFocusRequester.requestFocus() }
            } else {
                navigateFromDrawer(Destination.Search)
                if (usesMouse) runCatching { searchContentEntryRequester.requestFocus() }
            }
        }
        desktopShortcuts?.openSettings = { navigateFromDrawer(Destination.Settings) }
        desktopShortcuts?.toggleSidebar = toggleDesktopSidebar
        desktopShortcuts?.rescanLibrary = { homeViewModel.rescan() }
        onDispose { }
    }
    val onDrawerMouseEnter: () -> Unit = {
        // desktop uses an explicit persistent toggle (and Cmd/Ctrl+\) instead of hover auto-open
    }
    val closeDrawerAndRestoreFocus: () -> Unit = {
        drawerOpeningRequested = false
        val primary = drawerReturnFocusRequester
        val fallback = currentFocusKey?.let(contentEntryRequesters::get)
        // move focus back into the page synchronously BEFORE disabling drawer focus or
        // closing the drawer. Otherwise disabling canFocus evacuates focus to a default
        // sibling (causing Spotlight/Home rows to jump away and snap back 150ms later)
        val restoredNow = primary?.let { runCatching { it.requestFocus() }.getOrDefault(false) } == true ||
            (fallback != null && fallback != primary && runCatching { fallback.requestFocus() }.getOrDefault(false))
        if (restoredNow) {
            requestFocusWhenReady(null)
            drawerFocusHandoff = false
            drawerState.setValue(DrawerValue.Closed)
        } else {
            drawerFocusHandoff = true
            drawerState.setValue(DrawerValue.Closed)
            requestFocusWhenReady(primary, fallback) {
                drawerFocusHandoff = false
            }
        }
    }
    val selectDrawerDestination: (Destination) -> Unit = selectDestination@ { destination ->
        val destinationFocusKey = destination.focusKey()
        if (destinationFocusKey == currentFocusKey) {
            if (!usesMouse) closeDrawerAndRestoreFocus()
            return@selectDestination
        }

        drawerFocusHandoff = true
        drawerOpeningRequested = false
        requestFocusWhenReady(null)
        if (!usesMouse) drawerState.setValue(DrawerValue.Closed)
        navigateFromDrawer(destination)
        requestFocusWhenReady(destinationFocusKey?.let(contentEntryRequesters::get)) {
            drawerFocusHandoff = false
        }
    }
    val playbackMediaChanged: (Long) -> Unit = { mediaId ->
        // Keep the original browsing card and episode-only/grouped presentation,
        // but reopen its details on the episode the player actually reached
        if (selectedMediaId != null) selectedMediaId = mediaId
        mainViewModel.setActiveMedia(mediaId)
    }
    val returnFromPlayer: () -> Unit = {
        val originFocusKey = playerOriginFocusKey ?: "home"
        // the browsing entry stays composed while playing. The details panel
        // restores its own focus; direct playback falls back to the origin card
        pendingPlayerFocusRestore = originFocusKey.takeIf { selectedMediaId == null }
        if (selectedMediaId != null) playerOriginFocusKey = null
        if (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
    }
    val isOnboardingCompleted by mainViewModel.isOnboardingCompleted.collectAsState()
    val libraryPreparation by mainViewModel.libraryPreparation.collectAsState()
    val selectedThemeId by mainViewModel.themeId.collectAsState()
    val onboardingAmbientSettings by mainViewModel.ambientSettings.collectAsState()
    val tutorialRequired by mainViewModel.isTutorialRequired.collectAsState()
    val tutorialExampleMedia by mainViewModel.tutorialExampleMedia.collectAsState()

    LaunchedEffect(contextMediaId) {
        if (contextMediaId != null) return@LaunchedEffect
        val requester = contextFocusRequester ?: return@LaunchedEffect
        delay(140.milliseconds)
        val restored = runCatching { requester.requestFocus() }.getOrDefault(false)
        if (!restored) {
            val fallback = when (currentFocusKey) {
                "home" -> homeContentEntryRequester
                "search" -> searchContentEntryRequester
                "movies" -> moviesContentEntryRequester
                "shows" -> showsContentEntryRequester
                "my_list" -> myListContentEntryRequester
                "settings" -> settingsContentEntryRequester
                else -> null
            }
            fallback?.let { runCatching { it.requestFocus() } }
        }
        contextFocusRequester = null
    }

    LaunchedEffect(currentDestination, pendingPlayerFocusRestore) {
        val focusKey = pendingPlayerFocusRestore ?: return@LaunchedEffect
        if (currentFocusKey != focusKey || currentDestination is Destination.Player) {
            return@LaunchedEffect
        }

        delay(160.milliseconds)
        // the remembered card may have gone (a watched title leaves Continue Watching), so fall
        // back to the screen's entry point, server libraries included. Retry for a few frames:
        // the player's window can still be closing, and nothing would have focus at all
        val rememberedRequester = lastFocusedRequesters[focusKey]
        val fallbackRequester = contentEntryRequesters[focusKey]
        for (attempt in 0 until 30) {
            val restored = listOfNotNull(rememberedRequester, fallbackRequester).any { requester ->
                runCatching { requester.requestFocus() }.getOrDefault(false)
            }
            if (restored) break
            withFrameNanos { }
        }
        pendingPlayerFocusRestore = null
        playerOriginFocusKey = null
        drawerFocusHandoff = false
    }

    if (isRescanVisible) {
        val finishRescan: () -> Unit = {
            isRescanVisible = false
            while (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
        }
        BackHandler(onBack = finishRescan)
        OnboardingScreen(
            progress = libraryPreparation,
            onStartPreparation = { mainViewModel.startLibraryPreparation(force = true) },
            onSkip = finishRescan,
            onComplete = finishRescan,
            rescanMode = true,
            onRescanComplete = finishRescan
        )
    } else if (isOnboardingCompleted == null) {
        // loading state, show nothing or a splash screen
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            androidx.compose.material3.LoadingIndicator(
                color = ApertureTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
            )
        }
    } else if (isOnboardingCompleted == false) {
        OnboardingScreen(
            progress = libraryPreparation,
            onStartPreparation = mainViewModel::startLibraryPreparation,
            onSkip = { mainViewModel.completeOnboarding(showTutorial = false) },
            onComplete = { mainViewModel.completeOnboarding(showTutorial = false) },
            onLearn = { mainViewModel.completeOnboarding(showTutorial = true) },
            selectedThemeId = selectedThemeId,
            onSelectTheme = mainViewModel::setTheme,
            ambientSettings = onboardingAmbientSettings,
            onSaveAmbient = mainViewModel::setAmbientSettings
        )
    } else {
        ProvideFocusMemory {
            val browsingContent: @Composable () -> Unit = {
                NavContent(
                    homeViewModel = homeViewModel,
                    searchViewModel = searchViewModel,
                    onPlayJellyfin = playJellyfin,
                    onPlayLocalDirect = { mediaId ->
                        playerOriginFocusKey = currentFocusKey
                        onNavigate(Destination.Player(MediaKey.Local(mediaId), false))
                    },
                    backstack = backstack,
                    displayedDestinations = backstack.filterNot { it is Destination.Player },
                    libraryHubEntries = hiddenLibraryHubEntries,
                    subpageParentLabel = subpageParentLabel,
                    onPushSubpage = pushSubpage,
                    onPopSubpage = popSubpage,
                    onSystemBack = {
                        when {
                            drawerState.currentValue == DrawerValue.Open -> closeDrawerAndRestoreFocus()
                            isSubpage -> popSubpage()
                            else -> openDrawer()
                        }
                    },
                    browsingPaused = !showDrawer || selectedMediaId != null || contextMediaId != null || drawerState.currentValue == DrawerValue.Open,
                    drawerRequesters = drawerRequesters,
                    contentEntryRequesters = contentEntryRequesters,
                    homeRestoreFocusKey = homeRestoreFocusKey,
                    settingsRestoreFocusKey = settingsRestoreFocusKey,
                    onHomeFocusKeyChanged = { homeRestoreFocusKey = it },
                    onSettingsFocusKeyChanged = { settingsRestoreFocusKey = it },
                    onPlayerBack = returnFromPlayer,
                    onPlaybackMediaChanged = playbackMediaChanged,
                    onActiveMediaChanged = mainViewModel::setActiveMedia,
                    onActiveArtworkChanged = mainViewModel::setActiveArtwork,
                    onForceRescan = {
                        isRescanVisible = true
                        mainViewModel.startLibraryPreparation(force = true)
                    },
                    onPreviewAmbientMode = onPreviewAmbientMode,
                    onOpenLibrary = { destination -> selectDrawerDestination(destination) },
                    canRecoverContentFocus = { focusKey ->
                        !usesMouse && focusKey == currentFocusKey && drawerFocusAllowed && !tutorialRequired &&
                            !drawerOpeningRequested && !drawerHasFocus &&
                            drawerState.currentValue == DrawerValue.Closed
                    },
                    onContentFocused = { focusKey, requester ->
                        lastFocusedRequesters[focusKey] = requester
                        if (focusKey == currentFocusKey) drawerFocusHandoff = false
                    },
                    onMediaClick = { focusKey, mediaId, requester, episodeOnly ->
                        lastFocusedRequesters[focusKey] = requester
                        mainViewModel.setActiveMedia(mediaId)
                        selectedEpisodeOnly = episodeOnly
                        selectedMediaId = mediaId
                    },
                    onMediaLongClick = { focusKey, media, requester, fromContinue, opensToRight, episodeOnly ->
                        lastFocusedRequesters[focusKey] = requester
                        contextMediaId = media.id
                        contextFromContinue = fromContinue
                        contextEpisodeOnly = episodeOnly
                        contextFocusRequester = requester
                        contextOpensToRight = opensToRight
                        mediaActionsViewModel.load(media.id)
                    }
                )
            }
            // keep the browsing page and its scroll/focus state beneath Player
            Box(Modifier.fillMaxSize()) {
                if (usesMouse) {
                    val activeProfile = profiles.firstOrNull { it.id == activeProfileId }
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalScreenFilterQuery provides desktopScreenFilterQuery
                    ) {
                    DesktopWorkspaceShell(
                        sidebarOpen = desktopSidebarOpen,
                        onToggleSidebar = toggleDesktopSidebar,
                        titleBarInsetDp = titleBarInsetDp,
                        currentDestination = backstack.lastOrNull { it !is Destination.Player } ?: Destination.Home,
                        sidebarEntries = sidebarEntries,
                        activeProfile = activeProfile,
                        searchQuery = desktopScreenFilterQuery,
                        onSearchQueryChange = { desktopScreenFilterQuery = it },
                        searchFocusRequester = desktopSearchFocusRequester,
                        onSelectHome = {
                            if (currentDestination !is Destination.Home) {
                                navigateFromDrawer(Destination.Home)
                            } else {
                                homeViewModel.regenerateSuggestions()
                            }
                        },
                        onSelectDestination = { selectDrawerDestination(it) },
                        onOpenSettings = { selectDrawerDestination(Destination.Settings) },
                        onOpenProfiles = { profileRepository.openPicker() },
                        onRescan = {
                            isRescanVisible = true
                            mainViewModel.startLibraryPreparation(force = true)
                        },
                        content = browsingContent,
                    )
                    }
                } else if (isSubpage) {
                    // subpages (Library Hub sections, Categories detail, Collections, A–Z) hide
                    // the TV sidebar rail and use evenly-wrapped 12dp margins with a clear Back top bar
                    val containerShape = RoundedCornerShape(28.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ApertureTheme.colorScheme.surfaceContainerLow)
                            .padding(12.dp)
                            .clip(containerShape)
                            .background(ApertureTheme.colorScheme.surface)
                    ) {
                        browsingContent()
                    }
                } else {
                NavigationDrawer(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ApertureTheme.colorScheme.surfaceContainerLow),
                    drawerState = drawerState,
                    drawerContent = { drawerValue ->
                        Surface(
                            modifier = Modifier
                                .fillMaxHeight()
                                .focusProperties {
                                    onEnter = {
                                        // A page's loading/empty focus target can disappear
                                        // after the handoff. Automatic Enter must still not
                                        // reopen the sidebar; Back or Left explicitly does
                                        val intentionalEntry = drawerOpeningRequested ||
                                            drawerState.currentValue == DrawerValue.Open ||
                                            requestedFocusDirection == FocusDirection.Left
                                        if (!drawerCanReceiveFocus || !intentionalEntry) {
                                            cancelFocusChange()
                                        }
                                    }
                                }
                                .onPreviewKeyEvent { event ->
                                    if (!usesMouse &&
                                        event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown &&
                                        event.key == androidx.compose.ui.input.key.Key.DirectionRight &&
                                        drawerState.currentValue == DrawerValue.Open
                                    ) {
                                        closeDrawerAndRestoreFocus()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .onFocusChanged { focusState ->
                                    val wasFocused = drawerHasFocus
                                    drawerHasFocus = focusState.hasFocus
                                    if (!wasFocused && focusState.hasFocus && !usesMouse && drawerCanReceiveFocus) {
                                        // always snap to the active tab whenever focus enters the
                                        // sidebar from page content (beats geometric Left search,
                                        // including mid-animation Left spam on Spotlight)
                                        val target = drawerRequesters[activeSidebarKey] ?: homeDrawerRequester
                                        runCatching { target.requestFocus() }
                                        focusScope.launch {
                                            kotlinx.coroutines.yield()
                                            if (drawerHasFocus && drawerCanReceiveFocus) {
                                                runCatching { target.requestFocus() }
                                            }
                                        }
                                    }
                                }
                                .then(if (usesMouse) Modifier.pointerFocusRegion() else Modifier)
                                .focusGroup(),
                            colors = SurfaceDefaults.colors(
                                containerColor = ApertureTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            AnimatedDrawerFocus(
                                open = drawerValue == DrawerValue.Open,
                                entryKey = activeSidebarKey
                            ) { focusMotion ->
                                val drawerItemColors = NavigationDrawerItemDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    focusedSelectedContainerColor = Color.Transparent,
                                    focusedContentColor = MaterialTheme.colorScheme.onSurface,
                                    focusedSelectedContentColor = MaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = if (drawerValue == DrawerValue.Open) Color.Transparent
                                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                    pressedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                                    pressedContentColor = MaterialTheme.colorScheme.inverseOnSurface
                                )
                                Column(
                                    modifier = Modifier
                                        .padding(start = 16.dp, end = 16.dp, top = 16.dp + titleBarInsetDp, bottom = 16.dp)
                                        .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        // exiting text stays composed while the rail narrows
                                        // its measurement must never move the entries vertically
                                        .height(56.dp)
                                        .padding(bottom = 16.dp)
                                        .then(
                                            if (usesMouse) {
                                                Modifier.clickable { toggleDesktopSidebar() }
                                            } else Modifier
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Keep the original 40dp mark, centered on the entry icons
                                    // the 56dp icon column also aligns the wordmark with labels
                                    Box(
                                        modifier = Modifier
                                            .width(NavigationDrawerItemDefaults.CollapsedDrawerItemWidth)
                                            .height(40.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ApertureBrandMark(
                                            modifier = Modifier.size(40.dp),
                                            spinBlades = drawerValue == DrawerValue.Open
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = drawerValue == DrawerValue.Open,
                                        enter = fadeIn(ApertureTheme.motion.brandEffects()) +
                                            slideInHorizontally(ApertureTheme.motion.brandSpatial()) { -it / 4 } +
                                            expandHorizontally(ApertureTheme.motion.brandSpatial(), expandFrom = Alignment.Start),
                                        exit = fadeOut(ApertureTheme.motion.brandFastEffects()) +
                                            slideOutHorizontally(ApertureTheme.motion.brandFastSpatial()) { -it / 4 } +
                                            shrinkHorizontally(ApertureTheme.motion.brandFastSpatial(), shrinkTowards = Alignment.Start)
                                    ) {
                                        Text(
                                            "Aperture",
                                            modifier = Modifier.requiredWidth(
                                                NavigationDrawerItemDefaults.ExpandedDrawerItemWidth -
                                                    NavigationDrawerItemDefaults.CollapsedDrawerItemWidth
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontFamily = ApertureBrandFontFamily,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                // destinations scroll between the pinned logo and profile, since a server can add many libraries
                                Column(
                                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                NavigationDrawerItem(
                                    colors = drawerItemColors,
                                    selected = currentDestination is Destination.Home,
                                    onClick = {
                                        drawerFocusHandoff = true
                                        drawerOpeningRequested = false
                                        requestFocusWhenReady(null)
                                        drawerState.setValue(DrawerValue.Closed)
                                        if (currentDestination !is Destination.Home) {
                                            navigateFromDrawer(Destination.Home)
                                        }
                                        homeRestoreFocusKey = HOME_DEFAULT_FOCUS_KEY
                                        homeViewModel.regenerateSuggestions()
                                        requestFocusWhenReady(homeContentEntryRequester) {
                                            drawerFocusHandoff = false
                                        }
                                    },
                                    modifier = Modifier
                                        .then(focusMotion.item("home"))
                                        .focusRequester(homeDrawerRequester)
                                        .focusProperties {
                                            canFocus = drawerCanReceiveFocus
                                            right = drawerReturnFocusRequester ?: homeContentEntryRequester
                                        },
                                    leadingContent = {
                                        DrawerFocusForeground(focusMotion, "home", drawerValue == DrawerValue.Open) {
                                            Icon(Icons.Rounded.Home, contentDescription = null)
                                        }
                                    }
                                ) {
                                    DrawerFocusForeground(focusMotion, "home", drawerValue == DrawerValue.Open) {
                                        Text("Home")
                                    }
                                }
                                // search, libraries and My List, as this profile arranged them in Settings › Sidebar
                                sidebarEntries.forEach { entry ->
                                    val drawerRequester = drawerRequesters.getOrPut(entry.key) { FocusRequester() }
                                    val contentRequester = contentEntryRequesters.getOrPut(entry.key) { FocusRequester() }
                                    NavigationDrawerItem(
                                        colors = drawerItemColors,
                                        selected = currentDestination == entry.destination,
                                        onClick = { selectDrawerDestination(entry.destination) },
                                        modifier = Modifier
                                            .then(focusMotion.item(entry.key))
                                            .focusRequester(drawerRequester)
                                            .focusProperties {
                                                canFocus = drawerCanReceiveFocus
                                                right = drawerReturnFocusRequester ?: contentRequester
                                            },
                                        leadingContent = {
                                            DrawerFocusForeground(focusMotion, entry.key, drawerValue == DrawerValue.Open) {
                                                Icon(entry.icon, contentDescription = null)
                                            }
                                        }
                                    ) {
                                        DrawerFocusForeground(focusMotion, entry.key, drawerValue == DrawerValue.Open) {
                                            Text(entry.label, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                // Who's watching, apart from the destinations at the bottom of the rail
                                }
                                // settings stays pinned below the list, so a long list of libraries can't push it out of view
                                NavigationDrawerItem(
                                    colors = drawerItemColors,
                                    selected = currentDestination is Destination.Settings,
                                    onClick = { selectDrawerDestination(Destination.Settings) },
                                    modifier = Modifier
                                        .then(focusMotion.item("settings"))
                                        .focusRequester(settingsDrawerRequester)
                                        .focusProperties {
                                            canFocus = drawerCanReceiveFocus
                                            right = drawerReturnFocusRequester ?: settingsContentEntryRequester
                                        },
                                    leadingContent = {
                                        DrawerFocusForeground(focusMotion, "settings", drawerValue == DrawerValue.Open) {
                                            Icon(Icons.Rounded.Settings, contentDescription = null)
                                        }
                                    }
                                ) {
                                    DrawerFocusForeground(focusMotion, "settings", drawerValue == DrawerValue.Open) {
                                        Text("Settings")
                                    }
                                }

                                val activeProfile = profiles.firstOrNull { it.id == activeProfileId }
                                if (activeProfile != null) {
                                    NavigationDrawerItem(
                                        colors = drawerItemColors,
                                        selected = false,
                                        onClick = {
                                            closeDrawerAndRestoreFocus()
                                            profileRepository.openPicker()
                                        },
                                        modifier = Modifier
                                            .then(focusMotion.item("profile"))
                                            .focusProperties {
                                                canFocus = drawerCanReceiveFocus
                                                drawerReturnFocusRequester?.let { right = it }
                                            },
                                        leadingContent = {
                                            me.xdan.aperture.ui.screen.profiles.ProfileAvatar(
                                                activeProfile.name, activeProfile.colorId, 28.dp
                                            )
                                        },
                                        supportingContent = {
                                            DrawerFocusForeground(focusMotion, "profile", drawerValue == DrawerValue.Open) {
                                                Text("Switch profiles", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                            }
                                        },
                                        trailingContent = {
                                            DrawerFocusForeground(focusMotion, "profile", drawerValue == DrawerValue.Open) {
                                                Icon(Icons.Rounded.ExpandMore, contentDescription = null)
                                            }
                                        }
                                    ) {
                                        DrawerFocusForeground(focusMotion, "profile", drawerValue == DrawerValue.Open) {
                                            // two lines have to fit the drawer's fixed 56dp two-line item
                                            Text(
                                                activeProfile.name,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }
                                    }
                                }
                                }
                            }
                        }
                    }
                ) {
                    val containerShape = RoundedCornerShape(28.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ApertureTheme.colorScheme.surfaceContainerLow)
                            .padding(top = 12.dp, end = 12.dp, bottom = 12.dp)
                            .clip(containerShape)
                            .background(ApertureTheme.colorScheme.surface)
                    ) {
                        browsingContent()
                    }
                }
                }
                if (!showDrawer) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        me.xdan.aperture.ui.theme.LocalSeasonalSnowState provides me.xdan.aperture.ui.theme.SeasonalSnowState.Disabled
                    ) {
                    NavContent(
                        homeViewModel = homeViewModel,
                        searchViewModel = searchViewModel,
                        onPlayJellyfin = playJellyfin,
                        onPlayLocalDirect = {},
                        backstack = backstack,
                        displayedDestinations = listOf(currentDestination),
                        libraryHubEntries = hiddenLibraryHubEntries,
                        subpageParentLabel = null,
                        onPushSubpage = pushSubpage,
                        onPopSubpage = popSubpage,
                        onSystemBack = returnFromPlayer,
                        browsingPaused = true,
                        drawerRequesters = emptyMap(),
                        contentEntryRequesters = contentEntryRequesters,
                        homeRestoreFocusKey = homeRestoreFocusKey,
                        settingsRestoreFocusKey = settingsRestoreFocusKey,
                        onHomeFocusKeyChanged = {},
                        onSettingsFocusKeyChanged = {
                            settingsRestoreFocusKey = it
                            selectedMediaId = null
                            playerOriginFocusKey = null
                        },
                        onPlayerBack = returnFromPlayer,
                        onPlaybackMediaChanged = playbackMediaChanged,
                        onActiveMediaChanged = mainViewModel::setActiveMedia,
                        onActiveArtworkChanged = mainViewModel::setActiveArtwork,
                        onForceRescan = {
                            isRescanVisible = true
                            mainViewModel.startLibraryPreparation(force = true)
                        },
                        onPreviewAmbientMode = onPreviewAmbientMode,
                        onOpenLibrary = { destination -> selectDrawerDestination(destination) },
                        canRecoverContentFocus = { false },
                        onContentFocused = { focusKey, requester ->
                            lastFocusedRequesters[focusKey] = requester
                            if (focusKey == currentFocusKey) drawerFocusHandoff = false
                        },
                        onMediaClick = { focusKey, mediaId, requester, episodeOnly ->
                            lastFocusedRequesters[focusKey] = requester
                            mainViewModel.setActiveMedia(mediaId)
                            selectedEpisodeOnly = episodeOnly
                            selectedMediaId = mediaId
                        },
                        onMediaLongClick = { _, media, requester, fromContinue, opensToRight, episodeOnly ->
                            contextMediaId = media.id
                            contextFromContinue = fromContinue
                            contextEpisodeOnly = episodeOnly
                            contextFocusRequester = requester
                            contextOpensToRight = opensToRight
                            mediaActionsViewModel.load(media.id)
                        }
                    )
                    }
                }
            }

            // compose this after NavigationDrawer so Aperture owns the top-level
            // back contract. Dialog windows and the overlays below still get
            // first refusal, while Player is outside this handler entirely
            BackHandler(
                enabled = drawerFocusAllowed &&
                    !tutorialRequired
            ) {
                if (drawerState.currentValue == DrawerValue.Open) {
                    closeDrawerAndRestoreFocus()
                } else if (isSubpage) {
                    popSubpage()
                } else {
                    openDrawer()
                }
            }

            contextMediaId?.takeIf { mediaActionState.media?.id == it }?.let { mediaId ->
                MediaContextMenu(
                    state = mediaActionState,
                    fromContinueWatching = contextFromContinue,
                    opensToRight = contextOpensToRight,
                    onDismiss = {
                        contextMediaId = null
                    },
                    onInfo = {
                        contextFocusRequester = null
                        contextMediaId = null
                        mainViewModel.setActiveMedia(mediaId)
                        selectedEpisodeOnly = contextEpisodeOnly
                        selectedMediaId = mediaId
                    },
                    onPlayFromBeginning = {
                        contextFocusRequester = null
                        contextMediaId = null
                        selectedEpisodeOnly = contextEpisodeOnly
                        selectedMediaId = mediaId
                        playerOriginFocusKey = currentFocusKey
                        onNavigate(Destination.Player(MediaKey.Local(mediaId), true))
                    },
                    onRemoveContinue = {
                        mediaActionsViewModel.clearProgress(mediaId)
                        contextMediaId = null
                    },
                    onToggleList = {
                        mediaActionsViewModel.toggleFavorite(mediaId)
                        contextMediaId = null
                    },
                    onToggleWatched = {
                        mediaActionsViewModel.toggleWatched(mediaId)
                        contextMediaId = null
                    },
                    onHide = {
                        mediaActionsViewModel.hide(mediaId)
                        contextMediaId = null
                    },
                    onRefreshAssets = {
                        mediaActionsViewModel.refreshAssets(mediaId)
                        contextMediaId = null
                    }
                )
            }

            MediaDetailsModal(
                mediaId = selectedMediaId,
                episodeOnly = selectedEpisodeOnly,
                isPlaybackActive = !showDrawer,
                viewModel = koinViewModel(),
                onPlay = { mediaId, startFromBeginning ->
                    playerOriginFocusKey = currentFocusKey
                    onNavigate(Destination.Player(MediaKey.Local(mediaId), startFromBeginning))
                },
                onClose = {
                    detailsAwaitingFocusReturn = true
                    selectedMediaId = null
                },
                restoreFocus = {
                    drawerState.setValue(DrawerValue.Closed)
                    val focusKey = currentFocusKey
                    val rememberedRequester = focusKey?.let { lastFocusedRequesters[it] }
                    val fallbackRequester = when (focusKey) {
                        "home" -> homeContentEntryRequester
                        "search" -> searchContentEntryRequester
                        "my_list" -> myListContentEntryRequester
                        "movies" -> moviesContentEntryRequester
                        "shows" -> showsContentEntryRequester
                        "settings" -> settingsContentEntryRequester
                        else -> null
                    }
                    val restored = rememberedRequester?.let { requester ->
                        runCatching { requester.requestFocus() }.getOrDefault(false)
                    } == true
                    if (!restored) {
                        fallbackRequester?.let { requester ->
                            runCatching { requester.requestFocus() }
                        }
                    }
                    detailsAwaitingFocusReturn = false
                    drawerFocusHandoff = false
                }
            )

            if (tutorialRequired) {
                AppTutorial(
                    exampleTitle = tutorialExampleMedia?.title,
                    onNavigate = { destination ->
                        if (currentDestination::class != destination::class) navigateFromDrawer(destination)
                    },
                    onShowExample = { show ->
                        selectedMediaId = tutorialExampleMedia?.id.takeIf { show }
                    },
                    onFinish = mainViewModel::completeTutorial
                )
            }
        }
    }
}

private const val HOME_DEFAULT_FOCUS_KEY = "spotlight"

private fun Destination.focusKey(): String? = when (this) {
    Destination.Home -> "home"
    Destination.Search -> "search"
    Destination.Movies -> "movies"
    Destination.Shows -> "shows"
    Destination.MyList -> "my_list"
    Destination.Categories -> "categories"
    is Destination.Category -> "category:${name}"
    Destination.Settings -> "settings"
    is Destination.Library -> "library:$libraryId"
    Destination.LibraryHub -> "library_hub"
    is Destination.AllTitles -> "all_titles:$filter"
    is Destination.Collection -> "collection:$collectionId"
    is Destination.Player -> null
}

/** A sidebar destination the profile can arrange */
internal data class SidebarEntry(
    val key: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val destination: Destination
)

/**
 * what the sidebar can offer between Home and Settings for a library mode, in default order:
 * search, this device's Movies and Shows, each indexed server library, then My List
 */
internal fun sidebarCandidates(
    mode: me.xdan.aperture.domain.model.LibraryMode,
    libraries: List<me.xdan.aperture.data.local.entity.RemoteLibraryEntity>
): List<SidebarEntry> = buildList {
    add(SidebarEntry("search", "Search", Icons.Rounded.Search, Destination.Search))
    if (mode.usesLocal) {
        add(SidebarEntry("movies", "Movies", Icons.Rounded.Movie, Destination.Movies))
        add(SidebarEntry("shows", "Shows", Icons.Rounded.Tv, Destination.Shows))
    }
    if (mode.usesJellyfin) {
        libraries
            .filter { it.collectionType in me.xdan.aperture.data.jellyfin.JellyfinSync.INDEXED_COLLECTIONS }
            // in hybrid mode the server's films and shows are inside Movies and Shows already
            .filterNot { mode.usesLocal && it.collectionType in setOf("movies", "tvshows") }
            .forEach { add(SidebarEntry("library:${it.id}", it.name, libraryIcon(it), Destination.Library(it.id))) }
    }
    add(SidebarEntry("categories", "Categories", Icons.Rounded.Category, Destination.Categories))
    add(SidebarEntry("my_list", "My List", Icons.AutoMirrored.Rounded.PlaylistAdd, Destination.MyList))
}

/** A Jellyfin library's default sidebar icon, by its type; a profile can pick another */
private fun libraryIcon(library: me.xdan.aperture.data.local.entity.RemoteLibraryEntity): androidx.compose.ui.graphics.vector.ImageVector = when {
    library.collectionType == "movies" -> Icons.Rounded.Movie
    library.collectionType == "tvshows" -> Icons.Rounded.Tv
    library.collectionType == "homevideos" -> Icons.Rounded.Videocam
    library.collectionType == "boxsets" -> Icons.Rounded.CollectionsBookmark
    library.isDiscover -> Icons.Rounded.Explore
    else -> Icons.Rounded.Folder
}

@Composable
private fun NavContent(
    homeViewModel: HomeViewModel,
    searchViewModel: me.xdan.aperture.ui.screen.search.SearchViewModel,
    onPlayJellyfin: (MediaKey.Jellyfin, Boolean) -> Unit,
    onPlayLocalDirect: (Long) -> Unit,
    backstack: NavBackStack<Destination>,
    displayedDestinations: List<Destination>,
    libraryHubEntries: List<me.xdan.aperture.ui.screen.libraryhub.LibraryHubEntry>,
    subpageParentLabel: String?,
    onPushSubpage: (Destination) -> Unit,
    onPopSubpage: () -> Unit,
    onSystemBack: () -> Unit,
    browsingPaused: Boolean,
    onMediaClick: (String, Long, FocusRequester, Boolean) -> Unit,
    onMediaLongClick: (String, me.xdan.aperture.data.local.entity.MediaEntity, FocusRequester, Boolean, Boolean, Boolean) -> Unit,
    drawerRequesters: Map<String, FocusRequester>,
    contentEntryRequesters: MutableMap<String, FocusRequester>,
    homeRestoreFocusKey: String?,
    settingsRestoreFocusKey: String?,
    onHomeFocusKeyChanged: (String) -> Unit,
    onSettingsFocusKeyChanged: (String) -> Unit,
    onPlayerBack: () -> Unit,
    onPlaybackMediaChanged: (Long) -> Unit,
    onActiveMediaChanged: (Long) -> Unit,
    onActiveArtworkChanged: (String) -> Unit,
    onForceRescan: () -> Unit,
    onPreviewAmbientMode: () -> Unit,
    onOpenLibrary: (Destination) -> Unit,
    canRecoverContentFocus: (String) -> Boolean,
    onContentFocused: (String, FocusRequester) -> Unit
) {
    // NavDisplay caches entries while their destination keys stay unchanged
    // the browsing stack deliberately stays unchanged underneath Player
    val currentBrowsingPaused by rememberUpdatedState(browsingPaused)
    val libraryMode by org.koin.compose.koinInject<me.xdan.aperture.domain.repository.ProfileRepository>()
        .activeLibraryMode.collectAsState(me.xdan.aperture.domain.model.LibraryMode.LOCAL)
    val currentCanRecoverContentFocus by rememberUpdatedState(canRecoverContentFocus)
    androidx.compose.runtime.CompositionLocalProvider(
        me.xdan.aperture.ui.component.LocalActiveArtwork provides onActiveArtworkChanged
    ) {
    val spatialMotion = ApertureTheme.motion.brandSpatial<androidx.compose.ui.unit.IntOffset>()
    val scaleMotion = ApertureTheme.motion.brandSpatial<Float>()
    val effectsMotion = ApertureTheme.motion.brandEffects<Float>()
    val fastEffectsMotion = ApertureTheme.motion.brandFastEffects<Float>()
    val fastScaleMotion = ApertureTheme.motion.brandFastSpatial<Float>()
    NavDisplay(
        backStack = displayedDestinations,
        onBack = onSystemBack,
        transitionSpec = {
            (fadeIn(effectsMotion) +
                slideInVertically(spatialMotion) { it / 28 } +
                scaleIn(scaleMotion, initialScale = 0.985f)) togetherWith
                (fadeOut(fastEffectsMotion) + scaleOut(fastScaleMotion, targetScale = 0.985f))
        },
        popTransitionSpec = {
            (fadeIn(effectsMotion) +
                slideInVertically(spatialMotion) { -it / 28 } +
                scaleIn(scaleMotion, initialScale = 0.985f)) togetherWith
                (fadeOut(fastEffectsMotion) + scaleOut(fastScaleMotion, targetScale = 0.985f))
        },
    ) { destination ->
        NavEntry<Destination>(destination) {
            val focusKey = destination.focusKey()
            val drawerFocusRequester = if (subpageParentLabel != null) null else focusKey?.let(drawerRequesters::get)
            val contentEntryFocusRequester = focusKey?.let { key ->
                contentEntryRequesters.getOrPut(key) { FocusRequester() }
            } ?: FocusRequester.Default
            val mediaClick: (Long, FocusRequester) -> Unit = { mediaId, requester ->
                focusKey?.let { onMediaClick(it, mediaId, requester, false) }
            }
            val episodeAwareMediaClick: (Long, FocusRequester, Boolean) -> Unit =
                { mediaId, requester, episodeOnly ->
                    focusKey?.let { onMediaClick(it, mediaId, requester, episodeOnly) }
                }
            val mediaLongClick: (me.xdan.aperture.data.local.entity.MediaEntity, FocusRequester, Boolean, Boolean) -> Unit =
                { media, requester, fromContinue, opensToRight ->
                    focusKey?.let { onMediaLongClick(it, media, requester, fromContinue, opensToRight, false) }
                }
            val contentFocused: (FocusRequester) -> Unit = { requester ->
                focusKey?.let { onContentFocused(it, requester) }
            }
            var pageHasFocus by remember { mutableStateOf(false) }
            // parked focus (desktop: the mouse left what it hovered) comes back on the next key
            val recoveryEnabled = focusKey != null && currentCanRecoverContentFocus(focusKey) &&
                !androidx.tv.material3.PointerFocus.isParked
            LaunchedEffect(recoveryEnabled, pageHasFocus) {
                if (!recoveryEnabled || pageHasFocus) return@LaunchedEffect
                // A loading/empty target may be removed after a successful handoff
                // wait for the replacement cards (including their enter animation)
                // to attach, and retry only while this page owns navigation
                delay(150.milliseconds)
                repeat(20) {
                    // check live drawer intent after every suspension: focus can
                    // enter the drawer before recomposition cancels this effect
                    if (pageHasFocus || androidx.tv.material3.PointerFocus.isParked ||
                        !currentCanRecoverContentFocus(focusKey)
                    ) return@LaunchedEffect
                    runCatching { contentEntryFocusRequester.requestFocus() }
                    delay(100.milliseconds)
                }
            }
            // one details panel and long-press menu per page, for its Jellyfin titles
            val details = me.xdan.aperture.ui.screen.jellyfin.rememberJellyfinDetails()
            val openCatalogItem: (me.xdan.aperture.domain.catalog.CatalogItem, FocusRequester) -> Unit = { item, from ->
                val jfKey = item.key as? MediaKey.Jellyfin
                if (item.kind == me.xdan.aperture.domain.catalog.CatalogItem.Kind.COLLECTION && jfKey != null) {
                    onPushSubpage(Destination.Collection(jfKey.itemId, item.title))
                } else {
                    details.open(item, from)
                }
            }
            val needsShellSubpageHeader = subpageParentLabel != null && (
                destination is Destination.MyList ||
                    destination is Destination.Categories ||
                    destination is Destination.Search ||
                    destination is Destination.Movies ||
                    destination is Destination.Shows
                )
            val shellSubpageTitle = when (destination) {
                is Destination.MyList -> "My List"
                is Destination.Categories -> "Categories"
                is Destination.Search -> "Search"
                is Destination.Movies -> "Movies"
                is Destination.Shows -> "TV Shows"
                else -> ""
            }
            Box(
                Modifier.fillMaxSize()
                    .onFocusChanged { pageHasFocus = it.hasFocus }
                    .focusGroup()
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    me.xdan.aperture.ui.component.LocalCatalogLongClick provides details::openMenu
                ) {
                Column(Modifier.fillMaxSize()) {
                    if (needsShellSubpageHeader && subpageParentLabel != null) {
                        me.xdan.aperture.ui.component.SubpageTopBar(
                            parentLabel = subpageParentLabel,
                            title = shellSubpageTitle,
                            onBack = onPopSubpage,
                            modifier = Modifier.padding(start = 32.dp, end = 24.dp, top = 20.dp, bottom = 4.dp),
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                when (destination) {
                    is Destination.Home -> if (libraryMode == me.xdan.aperture.domain.model.LibraryMode.JELLYFIN) {
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinHomeScreen(
                            viewModel = koinViewModel(),
                            browsingPaused = currentBrowsingPaused || details.item != null || details.menu != null,
                            onItemClick = openCatalogItem,
                            onPlayDirect = { key -> onPlayJellyfin(key, false) },
                            drawerFocusRequester = drawerFocusRequester,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    } else HomeScreen(
                        viewModel = homeViewModel,
                        browsingPaused = currentBrowsingPaused,
                        onMediaClick = episodeAwareMediaClick,
                        onMediaLongClick = mediaLongClick,
                        drawerFocusRequester = drawerFocusRequester,
                        contentEntryFocusRequester = contentEntryFocusRequester,
                        restoreFocusKey = homeRestoreFocusKey,
                        onFocusKeyChanged = onHomeFocusKeyChanged,
                        onContentFocused = contentFocused,
                        onActiveMediaChanged = onActiveMediaChanged,
                        onOpenLibrary = onOpenLibrary,
                        onPlayDirect = onPlayLocalDirect,
                    )
                    is Destination.Search -> {
                        SearchScreen(
                            viewModel = searchViewModel,
                            onMediaClick = mediaClick,
                            onMediaLongClick = mediaLongClick,
                            onRemoteClick = openCatalogItem,
                            drawerFocusRequester = drawerFocusRequester,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                            showInlineSearchBar = true,
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    }
                    is Destination.Categories -> {
                        me.xdan.aperture.ui.screen.categories.CategoriesScreen(
                            viewModel = koinViewModel(),
                            onOpenCategory = { name -> onPushSubpage(Destination.Category(name)) },
                            drawerFocusRequester = drawerFocusRequester,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                        )
                    }
                    is Destination.Category -> {
                        me.xdan.aperture.ui.screen.categories.CategoryDetailScreen(
                            categoryName = destination.name,
                            viewModel = koinViewModel(),
                            onBack = onPopSubpage,
                            onMediaClick = mediaClick,
                            onMediaLongClick = mediaLongClick,
                            onRemoteClick = openCatalogItem,
                            drawerFocusRequester = null,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    }
                    is Destination.MyList -> {
                        MyListScreen(
                            viewModel = koinViewModel(),
                            onMediaClick = mediaClick,
                            onMediaLongClick = mediaLongClick,
                            onRemoteClick = openCatalogItem,
                            drawerFocusRequester = drawerFocusRequester,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    }
                    is Destination.Movies -> {
                        MoviesScreen(
                            viewModel = koinViewModel(),
                            onMediaClick = mediaClick,
                            onMediaLongClick = mediaLongClick,
                            drawerFocusRequester = drawerFocusRequester,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                            onActiveMediaChanged = onActiveMediaChanged,
                            onRemoteClick = openCatalogItem,
                            browsingPaused = currentBrowsingPaused || details.item != null || details.menu != null,
                            onOpenAz = { onPushSubpage(Destination.AllTitles("movies")) },
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    }
                    is Destination.Shows -> {
                        ShowsScreen(
                            viewModel = koinViewModel(),
                            onMediaClick = episodeAwareMediaClick,
                            onMediaLongClick = { media, requester, fromContinue, opensToRight, episodeOnly ->
                                focusKey?.let {
                                    onMediaLongClick(it, media, requester, fromContinue, opensToRight, episodeOnly)
                                }
                            },
                            drawerFocusRequester = drawerFocusRequester,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                            onActiveMediaChanged = onActiveMediaChanged,
                            onRemoteClick = openCatalogItem,
                            browsingPaused = currentBrowsingPaused || details.item != null || details.menu != null,
                            onOpenAz = { onPushSubpage(Destination.AllTitles("shows")) },
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    }
                    is Destination.Settings -> SettingsScreen(
                        drawerFocusRequester = drawerFocusRequester,
                        contentEntryFocusRequester = contentEntryFocusRequester,
                        restoreFocusKey = settingsRestoreFocusKey,
                        onFocusKeyChanged = onSettingsFocusKeyChanged,
                        onContentFocused = contentFocused,
                        onForceRescan = onForceRescan,
                        onPreviewAmbientMode = onPreviewAmbientMode
                    )
                    is Destination.Library -> {
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinLibraryScreen(
                            viewModel = koinViewModel(key = "library:${destination.libraryId}") {
                                org.koin.core.parameter.parametersOf(destination.libraryId)
                            },
                            onItemClick = openCatalogItem,
                            drawerFocusRequester = drawerFocusRequester,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                            subpageParentLabel = subpageParentLabel,
                            onSubpageBack = onPopSubpage.takeIf { subpageParentLabel != null },
                            browsingPaused = currentBrowsingPaused || details.item != null || details.menu != null,
                            onOpenAz = { filter -> onPushSubpage(Destination.AllTitles(filter)) },
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    }
                    is Destination.LibraryHub -> {
                        me.xdan.aperture.ui.screen.libraryhub.LibraryHubScreen(
                            entries = libraryHubEntries,
                            onOpenDestination = onPushSubpage,
                            drawerFocusRequester = drawerFocusRequester,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                        )
                    }
                    is Destination.AllTitles -> {
                        me.xdan.aperture.ui.screen.libraryhub.LibraryAzScreen(
                            filter = destination.filter,
                            viewModel = koinViewModel(key = "all_titles:${destination.filter}") {
                                org.koin.core.parameter.parametersOf(destination.filter)
                            },
                            parentLabel = subpageParentLabel ?: "Library",
                            onBack = onPopSubpage,
                            onMediaClick = mediaClick,
                            onMediaLongClick = mediaLongClick,
                            onRemoteClick = openCatalogItem,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    }
                    is Destination.Collection -> {
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinCollectionScreen(
                            collectionId = destination.collectionId,
                            collectionTitle = destination.title,
                            parentLabel = subpageParentLabel ?: "Collections",
                            onBack = onPopSubpage,
                            onItemClick = openCatalogItem,
                            drawerFocusRequester = null,
                            contentEntryFocusRequester = contentEntryFocusRequester,
                            onContentFocused = contentFocused,
                        )
                        me.xdan.aperture.ui.screen.jellyfin.JellyfinDetailsHost(details, onPlayJellyfin)
                    }
                    is Destination.Player -> when (val media = destination.media) {
                        is MediaKey.Local -> PlayerScreen(
                            mediaId = media.id,
                            startFromBeginning = destination.startFromBeginning,
                            viewModel = koinViewModel(),
                            onBack = onPlayerBack,
                            onFinished = onPlayerBack,
                            onPlaybackMediaChanged = onPlaybackMediaChanged,
                            onLeavePlayerToOpenSubtitles = {
                                onSettingsFocusKeyChanged("open_subtitles")
    
                                if (backstack.size > 1) {
                                    backstack.removeAt(backstack.lastIndex)
                                }
    
                                backstack.add(Destination.Settings)
                            }
                        )
                        is MediaKey.Jellyfin -> PlayerScreen(
                            mediaId = me.xdan.aperture.ui.screen.player.PlayerViewModel.jellyfinDisplayId(media.itemId),
                            startFromBeginning = destination.startFromBeginning,
                            jellyfinItemId = media.itemId,
                            viewModel = koinViewModel(),
                            onBack = onPlayerBack,
                            onFinished = onPlayerBack
                        )
                    }
                    else -> Box(modifier = Modifier.fillMaxSize()) {
                        Text("Coming Soon", modifier = Modifier.padding(32.dp))
                    }
                }
                    }
                }
                }
            }
        }
    }
    }
}
