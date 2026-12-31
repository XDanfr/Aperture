package me.xdan.aperture.desktop

import me.xdan.aperture.ui.platform.DesktopShortcutBridge
import me.xdan.aperture.ui.platform.LocalDesktopShortcuts
import me.xdan.aperture.ui.platform.LocalDesktopTitleBarInset
import me.xdan.aperture.ui.platform.LocalIsFullscreen
import me.xdan.aperture.ui.platform.LocalToggleFullscreen
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.focus.onFocusChanged
import androidx.tv.material3.PointerFocus
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import coil3.ImageLoader
import coil3.SingletonImageLoader
import kotlinx.coroutines.delay
import me.xdan.aperture.companion.CompanionHub
import me.xdan.aperture.di.desktopModule
import me.xdan.aperture.di.sharedModule
import me.xdan.aperture.platform.AppBuild
import me.xdan.aperture.platform.AppConfig
import me.xdan.aperture.platform.AppPlatform
import me.xdan.aperture.ui.ApertureApp
import me.xdan.aperture.ui.ApertureAppState
import me.xdan.aperture.ui.platform.DesktopBackDispatcher
import me.xdan.aperture.ui.platform.DesktopKeyRepeat
import me.xdan.aperture.ui.platform.LocalDesktopBackDispatcher
import me.xdan.aperture.ui.platform.isBackKey
import me.xdan.aperture.ui.screen.player.PlaybackPlatform
import me.xdan.aperture.ui.screen.player.PlayerEngine
import org.koin.core.context.startKoin
import java.awt.Dimension
import java.util.prefs.Preferences

private object WindowBoundsPrefs {
    private val prefs = Preferences.userNodeForPackage(WindowBoundsPrefs::class.java).node("window")

    fun loadSize(): DpSize {
        val w = prefs.getFloat("width", 1280f).coerceIn(720f, 3840f)
        val h = prefs.getFloat("height", 800f).coerceIn(480f, 2160f)
        return DpSize(w.dp, h.dp)
    }

    fun loadPosition(): WindowPosition {
        val hasPos = prefs.getBoolean("hasPosition", false)
        return if (hasPos) {
            val x = prefs.getFloat("x", 0f)
            val y = prefs.getFloat("y", 0f)
            WindowPosition.Absolute(x.dp, y.dp)
        } else {
            WindowPosition(Alignment.Center)
        }
    }

    fun save(size: DpSize, position: WindowPosition) {
        if (size.width.value >= 720f && size.height.value >= 480f) {
            prefs.putFloat("width", size.width.value)
            prefs.putFloat("height", size.height.value)
        }
        if (position is WindowPosition.Absolute) {
            prefs.putBoolean("hasPosition", true)
            prefs.putFloat("x", position.x.value)
            prefs.putFloat("y", position.y.value)
        }
    }
}

fun main(args: Array<String>) {
    // `--check-libmpv [file]`: report whether libmpv loads, then exit. The packaging scripts run it
    // on each built app; the optional file catches the result where a GUI launcher has no console
    val check = args.indexOf("--check-libmpv")
    if (check >= 0) {
        val result = me.xdan.aperture.desktop.mpv.MpvSelfCheck.run()
        println(result.message)
        args.getOrNull(check + 1)?.let { java.io.File(it).writeText(result.message + "\n") }
        kotlin.system.exitProcess(if (result.ok) 0 else 1)
    }
    DarkTitleBar.preferDarkWindowAppearance()
    AppBuild.install(
        AppConfig(
            platform = AppPlatform.Desktop,
            versionName = DesktopBuildConfig.VERSION_NAME,
            versionCode = 1,
            isDebug = System.getProperty("aperture.debug") == "true",
            tmdbApiKey = DesktopBuildConfig.TMDB_API_KEY,
            openSubtitlesApiKey = DesktopBuildConfig.OPENSUBTITLES_API_KEY,
            sideloadUpdatesEnabled = false,
            githubSponsorshipEnabled = true,
            sponsorPromptsEnabled = true,
        )
    )
    val koin = startKoin { modules(sharedModule, desktopModule) }.koin
    SingletonImageLoader.setSafe { koin.get<ImageLoader>() }
    val appState = ApertureAppState(koin.get())
    val companionHub = koin.get<CompanionHub>()
    val lanPrefSyncer = koin.get<me.xdan.aperture.companion.LanPreferencesSyncer>()
    val backDispatcher = DesktopBackDispatcher()
    val shortcuts = DesktopShortcutBridge()

    application {
        val windowState = rememberWindowState(
            size = remember { WindowBoundsPrefs.loadSize() },
            position = remember { WindowBoundsPrefs.loadPosition() },
        )
        var fullscreen by remember { mutableStateOf(false) }
        LaunchedEffect(fullscreen) {
            windowState.placement = if (fullscreen) WindowPlacement.Fullscreen else WindowPlacement.Floating
        }
        DisposableEffect(Unit) {
            companionHub.start()
            lanPrefSyncer.start()
            onDispose {
                lanPrefSyncer.stop()
                companionHub.stop()
            }
        }
        val icon = remember { BitmapPainter(useResource("aperture-icon.png", ::loadImageBitmap)) }

        fun quit() {
            if (windowState.placement == WindowPlacement.Floating) {
                WindowBoundsPrefs.save(windowState.size, windowState.position)
            }
            companionHub.stop()
            koin.get<PlayerEngine>().release()
            exitApplication()
        }

        val isMac = DarkTitleBar.isMac
        val titleBarInsetDp = if (isMac && !fullscreen) 32 else 0

        Window(
            onCloseRequest = ::quit,
            state = windowState,
            title = "Aperture",
            icon = icon,
            onPreviewKeyEvent = { event ->
                handleWindowKey(event, appState, backDispatcher, shortcuts) { fullscreen = !fullscreen }
            },
            // compose Desktop only maps Tab to focus moves; arrows that no screen used move focus here,
            // after the screen had its chance, the way a D-pad does on Android
            onKeyEvent = { event -> moveFocusWithArrow(event) }
        ) {
            MenuBar {
                Menu("File") {
                    Item(
                        "Rescan Library",
                        shortcut = KeyShortcut(Key.R, meta = isMac, ctrl = !isMac),
                        onClick = { shortcuts.rescanLibrary?.invoke() },
                    )
                    Separator()
                    Item(
                        "Close Window",
                        shortcut = KeyShortcut(Key.W, meta = isMac, ctrl = !isMac),
                        onClick = ::quit,
                    )
                }
                Menu("View") {
                    Item(
                        "Search",
                        shortcut = KeyShortcut(Key.F, meta = isMac, ctrl = !isMac),
                        onClick = { shortcuts.openSearch?.invoke() },
                    )
                    Item(
                        "Toggle Sidebar",
                        shortcut = KeyShortcut(Key.Backslash, meta = isMac, ctrl = !isMac),
                        onClick = { shortcuts.toggleSidebar?.invoke() },
                    )
                    Separator()
                    Item(
                        if (fullscreen) "Exit Fullscreen" else "Enter Fullscreen",
                        shortcut = if (isMac) KeyShortcut(Key.F, meta = true, ctrl = true) else KeyShortcut(Key.F11),
                        onClick = { fullscreen = !fullscreen },
                    )
                }
                Menu("Settings") {
                    Item(
                        "Preferences…",
                        shortcut = KeyShortcut(Key.Comma, meta = isMac, ctrl = !isMac),
                        onClick = { shortcuts.openSettings?.invoke() },
                    )
                }
            }
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(720, 480)
                DarkTitleBar.useDarkTitleBar(window)
            }
            WindowFocus.manager = LocalFocusManager.current
            CompositionLocalProvider(
                LocalDesktopBackDispatcher provides backDispatcher,
                LocalToggleFullscreen provides { fullscreen = !fullscreen },
                LocalDesktopTitleBarInset provides titleBarInsetDp,
                LocalIsFullscreen provides fullscreen,
                LocalDesktopShortcuts provides shortcuts,
            ) {
                DesktopRoot(onPointerActivity = appState::onPointerActivity, onBack = backDispatcher::dispatch) {
                    ApertureApp(appState = appState, onExit = ::quit)
                    if (isMac && !fullscreen) {
                        WindowDraggableArea(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(titleBarInsetDp.dp)
                                .align(Alignment.TopStart)
                        )
                    }
                    ToastHost(koin.get<PlaybackPlatform>() as DesktopPlaybackPlatform)
                }
            }
        }
    }
}

/**
 * keys that move or use focus. When the mouse has parked focus, they first bring it back. (Not
 * space: the player uses it for play/pause wherever focus is.)
 */
private val FocusKeys = setOf(
    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Tab,
)

private val ArrowDirections = mapOf(
    Key.DirectionUp to FocusDirection.Up,
    Key.DirectionDown to FocusDirection.Down,
    Key.DirectionLeft to FocusDirection.Left,
    Key.DirectionRight to FocusDirection.Right,
)

/** moves focus with an unhandled arrow key. Released keys are consumed with their press. */
private val arrowsThatMovedFocus = mutableSetOf<Key>()

private fun moveFocusWithArrow(event: KeyEvent): Boolean {
    val direction = ArrowDirections[event.key] ?: return false
    if (event.isAltPressed || event.isMetaPressed || event.isCtrlPressed) return false
    return when (event.type) {
        KeyEventType.KeyDown -> (WindowFocus.manager?.moveFocus(direction) == true).also { moved ->
            if (moved) arrowsThatMovedFocus += event.key
        }
        KeyEventType.KeyUp -> arrowsThatMovedFocus.remove(event.key)
        else -> false
    }
}

/** what the window-level key handling needs to know about focus */
private object WindowFocus {
    var manager: FocusManager? = null
    /** whether anything in the app has focus */
    var appHasFocus = false
}

/**
 * Browser-style Back: Alt+Left everywhere, ⌘[ on macOS, or Backspace outside text fields
 */
private fun KeyEvent.isBackShortcut(): Boolean = !PointerFocus.isTextInputFocused &&
    ((key == Key.DirectionLeft && isAltPressed) ||
        (key == Key.LeftBracket && isMetaPressed) ||
        (key == Key.Backspace && !isCtrlPressed && !isMetaPressed && !isAltPressed))

/** the release of a key whose press only restored focus, so it doesn't also click */
private var swallowedKeyUp: Key? = null

/**
 * Window-wide keys, before any screen sees them: Escape, Alt+Left, ⌘[, and Backspace are Back;
 * F11 or Alt/⌘+Enter toggles fullscreen; ⌘/Ctrl+F opens Search, ⌘/Ctrl+, opens Settings,
 * ⌘/Ctrl+\ toggles the sidebar, ⌘/Ctrl+R rescans; focus keys restore parked mouse focus
 */
private fun handleWindowKey(
    event: KeyEvent,
    appState: ApertureAppState,
    backDispatcher: DesktopBackDispatcher,
    shortcuts: DesktopShortcutBridge,
    toggleFullscreen: () -> Unit
): Boolean {
    DesktopKeyRepeat.track(event)
    val keyCode = event.key.keyCode
    val isBack = event.isBackKey() || event.isBackShortcut()
    val primaryModifier = if (DarkTitleBar.isMac) event.isMetaPressed else event.isCtrlPressed
    when (event.type) {
        KeyEventType.KeyDown -> {
            if (event.key == Key.F11 || (event.key == Key.Enter && (event.isAltPressed || event.isMetaPressed))) {
                toggleFullscreen()
                return true
            }
            if (primaryModifier && !event.isAltPressed) {
                when (event.key) {
                    Key.F -> {
                        if (DarkTitleBar.isMac && event.isCtrlPressed) toggleFullscreen()
                        else shortcuts.openSearch?.invoke()
                        return true
                    }
                    Key.Comma -> {
                        shortcuts.openSettings?.invoke()
                        return true
                    }
                    Key.Backslash -> {
                        shortcuts.toggleSidebar?.invoke()
                        return true
                    }
                    Key.R -> {
                        shortcuts.rescanLibrary?.invoke()
                        return true
                    }
                    else -> Unit
                }
            }
            if (appState.onKeyDown(keyCode, isBack)) return true
            if (isBack) return true
            if (event.key in FocusKeys && PointerFocus.restore()) {
                swallowedKeyUp = event.key
                return true
            }
            val direction = ArrowDirections[event.key]
            if (direction != null && !WindowFocus.appHasFocus &&
                WindowFocus.manager?.moveFocus(direction) == true
            ) {
                swallowedKeyUp = event.key
                return true
            }
        }
        KeyEventType.KeyUp -> {
            if (event.key == swallowedKeyUp) {
                swallowedKeyUp = null
                return true
            }
            if (appState.onKeyUp(keyCode)) return true
            if (isBack) {
                backDispatcher.dispatch()
                return true
            }
        }
    }
    return false
}

/**
 * native desktop root container (1.0x system DPI instead of TV density zoom): tracks focus,
 * pointer activity, and mouse back button across the entire window
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DesktopRoot(
    onPointerActivity: () -> Unit,
    onBack: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .onFocusChanged {
                WindowFocus.appHasFocus = it.hasFocus
                if (it.hasFocus) PointerFocus.onFocusTaken()
            }
            .onPointerEvent(PointerEventType.Move) { onPointerActivity() }
            .onPointerEvent(PointerEventType.Press) { event ->
                onPointerActivity()
                if (event.buttons.isBackPressed) onBack()
            },
        content = content,
    )
}

/** Android-toast-style notices from the player */
@Composable
private fun ToastHost(platform: DesktopPlaybackPlatform) {
    val toast by platform.toast.collectAsState()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(toast) {
        if (toast == null) return@LaunchedEffect
        visible = true
        delay(2_000)
        visible = false
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.padding(bottom = 48.dp)) {
            Surface(
                shape = RoundedCornerShape(50),
                colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.inverseSurface)
            ) {
                Text(
                    toast?.message.orEmpty(),
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}
