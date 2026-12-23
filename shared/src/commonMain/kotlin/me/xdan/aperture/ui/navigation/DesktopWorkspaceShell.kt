package me.xdan.aperture.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.textInputFocusTracking
import me.xdan.aperture.data.local.entity.ProfileEntity
import me.xdan.aperture.ui.component.ApertureBrandMark
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.navDestinationShape
import me.xdan.aperture.ui.platform.LocalIsFullscreen
import me.xdan.aperture.ui.platform.LocalToggleFullscreen
import me.xdan.aperture.ui.screen.profiles.ProfileAvatar
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme

/** fixed leading icon column width inside the desktop sidebar so icons never drift during collapse. */
private val RAIL_ICON_SLOT_WIDTH = 52.dp

/**
 * current desktop top-bar filter query scoped to the active browsing screen
 * (Movies, TV Shows, My List, Jellyfin Libraries / Discover, Categories, and inside a Category)
 * always empty on Home, Search, Settings, and on Android TV
 */
val LocalScreenFilterQuery = staticCompositionLocalOf { "" }

internal fun Destination.supportsDesktopTopFilter(): Boolean = when (this) {
    is Destination.Movies,
    is Destination.Shows,
    is Destination.MyList,
    is Destination.Library,
    is Destination.LibraryHub,
    is Destination.AllTitles,
    is Destination.Collection,
    is Destination.Categories,
    is Destination.Category,
    is Destination.Settings -> true
    else -> false
}

/**
 * native desktop Material 3 Expressive workspace shell — intentionally distinct from TV's
 * leanback NavigationDrawer. Pairs a spring-collapsible tonal sidebar rail (fixed leading icon
 * column for jank-free open/close) with a functional top search bar and rounded content canvas
 */
@Composable
internal fun DesktopWorkspaceShell(
    sidebarOpen: Boolean,
    onToggleSidebar: () -> Unit,
    titleBarInsetDp: Dp,
    currentDestination: Destination,
    sidebarEntries: List<SidebarEntry>,
    activeProfile: ProfileEntity?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchFocusRequester: FocusRequester,
    onSelectHome: () -> Unit,
    onSelectDestination: (Destination) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfiles: () -> Unit,
    onRescan: () -> Unit,
    content: @Composable () -> Unit,
) {
    val sidebarWidth by animateDpAsState(
        targetValue = if (sidebarOpen) 252.dp else 76.dp,
        animationSpec = ApertureTheme.motion.brandSpatial(),
        label = "desktopSidebarWidth",
    )
    val toggleFullscreen = LocalToggleFullscreen.current
    val isFullscreen = LocalIsFullscreen.current

    val pageTitle = remember(currentDestination, sidebarEntries) {
        when (currentDestination) {
            is Destination.Home -> "Home"
            is Destination.Movies -> "Movies"
            is Destination.Shows -> "TV Shows"
            is Destination.MyList -> "My List"
            is Destination.Categories -> "Categories"
            is Destination.Category -> currentDestination.name
            is Destination.Search -> "Search"
            is Destination.Settings -> "Settings"
            is Destination.Library -> sidebarEntries.firstOrNull { it.destination == currentDestination }?.label ?: "Library"
            is Destination.LibraryHub -> "Library"
            is Destination.AllTitles -> when (currentDestination.filter) {
                "movies" -> "Movies (A–Z)"
                "shows" -> "TV Shows (A–Z)"
                else -> "All Titles (A–Z)"
            }
            is Destination.Collection -> currentDestination.title
            else -> "Aperture"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(ApertureTheme.colorScheme.surfaceContainerLow)
    ) {
        // ---------- Left M3 Expressive Sidebar ----------
        // fixed 12dp start padding + 52dp icon slot = 76dp collapsed width, so icons stay pinned
        // to the exact same X coordinate throughout both open and close spring animations
        Column(
            modifier = Modifier
                .width(sidebarWidth)
                .fillMaxHeight()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp + titleBarInsetDp,
                    bottom = 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // brand header + collapse toggle (fixed leading slot)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(RAIL_ICON_SLOT_WIDTH)
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleSidebar)
                        .pointerHoverIcon(PointerIcon.Hand),
                    contentAlignment = Alignment.Center,
                ) {
                    ApertureBrandMark(
                        modifier = Modifier.size(34.dp),
                        spinBlades = sidebarOpen,
                    )
                }
                AnimatedVisibility(
                    visible = sidebarOpen,
                    enter = fadeIn(ApertureTheme.motion.brandEffects()),
                    exit = fadeOut(ApertureTheme.motion.brandFastEffects()),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Aperture",
                            style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ApertureTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.clickable(onClick = onToggleSidebar).pointerHoverIcon(PointerIcon.Hand),
                        )
                        DesktopToolbarIconButton(
                            icon = Icons.AutoMirrored.Rounded.MenuOpen,
                            contentDescription = "Collapse sidebar",
                            onClick = onToggleSidebar,
                            size = 34.dp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // primary navigation list
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DesktopNavItem(
                    key = "home",
                    label = "Home",
                    icon = Icons.Rounded.Home,
                    selected = currentDestination is Destination.Home,
                    expanded = sidebarOpen,
                    onClick = onSelectHome,
                )

                val coreEntries = sidebarEntries.filter { it.destination !is Destination.Library }
                val jellyfinEntries = sidebarEntries.filter { it.destination is Destination.Library }

                coreEntries.forEach { entry ->
                    DesktopNavItem(
                        key = entry.key,
                        label = entry.label,
                        icon = entry.icon,
                        selected = currentDestination == entry.destination,
                        expanded = sidebarOpen,
                        onClick = { onSelectDestination(entry.destination) },
                    )
                }

                if (jellyfinEntries.isNotEmpty()) {
                    if (sidebarOpen) {
                        Text(
                            text = "LIBRARIES",
                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ApertureTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp),
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                    }
                    jellyfinEntries.forEach { entry ->
                        DesktopNavItem(
                            key = entry.key,
                            label = entry.label,
                            icon = entry.icon,
                            selected = currentDestination == entry.destination,
                            expanded = sidebarOpen,
                            onClick = { onSelectDestination(entry.destination) },
                        )
                    }
                }
            }

            // bottom pinned Settings + Profile card
            DesktopNavItem(
                key = "settings",
                label = "Settings",
                icon = Icons.Rounded.Settings,
                selected = currentDestination is Destination.Settings,
                expanded = sidebarOpen,
                onClick = onOpenSettings,
            )

            if (activeProfile != null) {
                val profileHover = remember { MutableInteractionSource() }
                val isHovered by profileHover.collectIsHoveredAsState()
                val isPressed by profileHover.collectIsPressedAsState()
                val profileScale by animateFloatAsState(
                    if (isPressed) 0.96f else 1f,
                    ApertureTheme.motion.brandFastSpatial(),
                    label = "profileScale",
                )
                val profileBg by animateColorAsState(
                    if (isHovered) ApertureTheme.colorScheme.surfaceContainerHighest else ApertureTheme.colorScheme.surfaceContainerHigh,
                    ApertureTheme.motion.brandFastEffects(),
                    label = "profileCardBg",
                )
                Surface(
                    onClick = onOpenProfiles,
                    shape = RoundedCornerShape(if (sidebarOpen) 22.dp else 18.dp),
                    color = profileBg,
                    border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.24f)),
                    interactionSource = profileHover,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .graphicsLayer { scaleX = profileScale; scaleY = profileScale }
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.width(RAIL_ICON_SLOT_WIDTH).fillMaxHeight(),
                            contentAlignment = Alignment.Center,
                        ) {
                            ProfileAvatar(activeProfile.name, activeProfile.colorId, 30.dp)
                        }
                        AnimatedVisibility(
                            visible = sidebarOpen,
                            enter = fadeIn(ApertureTheme.motion.brandEffects()),
                            exit = fadeOut(ApertureTheme.motion.brandFastEffects()),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = activeProfile.name,
                                        style = ApertureTheme.typography.mediaTitle.copy(fontWeight = FontWeight.SemiBold),
                                        color = ApertureTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Switch profile",
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                        color = ApertureTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.UnfoldMore,
                                    contentDescription = "Switch profile",
                                    tint = ApertureTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------- Right Column: Seamless Top Chrome + Rounded Workspace Canvas ----------
        val canvasShape = RoundedCornerShape(28.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(
                    top = titleBarInsetDp + 6.dp,
                    end = 10.dp,
                    bottom = 10.dp,
                )
        ) {
            // top Workspace Bar sits in the outer surfaceContainerLow chrome band (matching the
            // sidebar seamlessly) above the rounded surface viewport:
            // - Plain tab title shown ONLY when the sidebar is collapsed (no duplicate icon)
            // - Functional live search field wired directly to SearchViewModel & Cmd/Ctrl+F
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 4.dp, top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedVisibility(
                    visible = !sidebarOpen,
                    enter = fadeIn(ApertureTheme.motion.brandEffects()) + expandHorizontally(ApertureTheme.motion.brandSpatial()),
                    exit = fadeOut(ApertureTheme.motion.brandFastEffects()) + shrinkHorizontally(ApertureTheme.motion.brandFastSpatial()),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DesktopToolbarIconButton(
                            icon = Icons.Rounded.Menu,
                            contentDescription = "Expand sidebar",
                            onClick = onToggleSidebar,
                        )
                        val titleEffects = ApertureTheme.motion.brandEffects<Float>()
                        val titleFastEffects = ApertureTheme.motion.brandFastEffects<Float>()
                        val titleSpatial = ApertureTheme.motion.brandFastSpatial<androidx.compose.ui.unit.IntOffset>()
                        AnimatedContent(
                            targetState = pageTitle,
                            transitionSpec = {
                                (fadeIn(titleEffects) + slideInVertically(titleSpatial) { it / 3 }) togetherWith
                                    (fadeOut(titleFastEffects) + slideOutVertically(titleSpatial) { -it / 3 })
                            },
                            label = "topBarTitle",
                        ) { title ->
                            Text(
                                text = title,
                                style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = ApertureBrandFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ApertureTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // contextual in-screen filter bar: hidden on Home, Search, and Settings;
                // narrows down Movies, TV Shows, My List, Discover, Libraries, and Categories
                if (currentDestination.supportsDesktopTopFilter()) {
                var searchFocused by remember { mutableStateOf(false) }
                val searchBorder by animateColorAsState(
                    if (searchFocused) ApertureTheme.colorScheme.primary
                    else ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.30f),
                    ApertureTheme.motion.brandFastEffects(),
                    label = "topSearchBorder",
                )
                val searchBg by animateColorAsState(
                    if (searchFocused) ApertureTheme.colorScheme.surfaceContainerHighest
                    else ApertureTheme.colorScheme.surfaceContainerHigh,
                    ApertureTheme.motion.brandFastEffects(),
                    label = "topSearchBg",
                )
                Surface(
                    shape = CircleShape,
                    color = searchBg,
                    border = BorderStroke(if (searchFocused) 1.5.dp else 1.dp, searchBorder),
                    modifier = Modifier
                        .widthIn(min = 240.dp, max = 360.dp)
                        .height(38.dp)
                        .clickable {
                            runCatching { searchFocusRequester.requestFocus() }
                        },
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = if (searchFocused) ApertureTheme.colorScheme.primary else ApertureTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            cursorBrush = SolidColor(ApertureTheme.colorScheme.primary),
                            textStyle = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                                color = ApertureTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { state ->
                                    searchFocused = state.isFocused
                                }
                                .textInputFocusTracking(),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Filter $pageTitle…",
                                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                            color = ApertureTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable { onSearchQueryChange("") }
                                    .pointerHoverIcon(PointerIcon.Hand),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear filter",
                                    tint = ApertureTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ApertureTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Text(
                                    text = "⌘F",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = ApertureTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                }

                DesktopToolbarIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Rescan library",
                    onClick = onRescan,
                )

                if (toggleFullscreen != null) {
                    DesktopToolbarIconButton(
                        icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                        onClick = toggleFullscreen,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(canvasShape)
                    .background(ApertureTheme.colorScheme.surface)
                    .border(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.24f), canvasShape)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun DesktopNavItem(
    key: String,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "navPressScale",
    )
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else if (hovered) 18.dp else 14.dp,
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "navCorner",
    )
    val bg by animateColorAsState(
        targetValue = when {
            selected -> ApertureTheme.colorScheme.primaryContainer
            hovered -> ApertureTheme.colorScheme.surfaceContainerHigh
            else -> Color.Transparent
        },
        animationSpec = ApertureTheme.motion.brandFastEffects(),
        label = "navBg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected -> ApertureTheme.colorScheme.onPrimaryContainer
            hovered -> ApertureTheme.colorScheme.onSurface
            else -> ApertureTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ApertureTheme.motion.brandFastEffects(),
        label = "navFg",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = bg,
        contentColor = fg,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        // always start-aligned with a fixed 52dp icon slot so icons never shift horizontally
        // during collapse or expand animations
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(RAIL_ICON_SLOT_WIDTH).fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                val medallionEffects = ApertureTheme.motion.brandFastEffects<Float>()
                val medallionScale = ApertureTheme.motion.brandFastSpatial<Float>()
                AnimatedContent(
                    targetState = selected,
                    transitionSpec = {
                        (fadeIn(medallionEffects) + scaleIn(medallionScale, initialScale = 0.72f)) togetherWith
                            (fadeOut(medallionEffects) + scaleOut(medallionScale, targetScale = 0.72f))
                    },
                    label = "navMedallion",
                ) { isSelected ->
                    if (isSelected) {
                        ExpressiveShapeMedallion(
                            shape = navDestinationShape(key),
                            containerColor = ApertureTheme.colorScheme.primary,
                            contentColor = ApertureTheme.colorScheme.onPrimary,
                            size = 32.dp,
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(ApertureTheme.motion.brandEffects()),
                exit = fadeOut(ApertureTheme.motion.brandFastEffects()),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = label,
                    style = androidx.compose.material3.MaterialTheme.typography.titleSmall.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun DesktopToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 38.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else if (hovered) 1.05f else 1f,
        animationSpec = ApertureTheme.motion.brandFastSpatial(),
        label = "tbBtnScale",
    )
    val bg by animateColorAsState(
        if (hovered) ApertureTheme.colorScheme.surfaceContainerHighest else ApertureTheme.colorScheme.surfaceContainerHigh,
        ApertureTheme.motion.brandFastEffects(),
        label = "tbBtnBg",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        contentColor = ApertureTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.22f)),
        interactionSource = interaction,
        modifier = Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
        }
    }
}
