package me.xdan.aperture.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.xdan.aperture.data.local.entity.ProfileEntity
import me.xdan.aperture.ui.component.ApertureBrandMark
import me.xdan.aperture.ui.component.expressive.ExpressiveShapeMedallion
import me.xdan.aperture.ui.component.expressive.navDestinationShape
import me.xdan.aperture.ui.platform.LocalIsFullscreen
import me.xdan.aperture.ui.platform.LocalToggleFullscreen
import me.xdan.aperture.ui.screen.profiles.ProfileAvatar
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme

/**
 * native desktop Material 3 Expressive workspace shell — intentionally distinct from TV's
 * leanback NavigationDrawer. Pairs a spring-collapsible tonal sidebar rail with sculpted
 * active medallions and a crisp top workspace bar inside the rounded content canvas
 */
@Composable
internal fun DesktopWorkspaceShell(
    sidebarOpen: Boolean,
    onToggleSidebar: () -> Unit,
    titleBarInsetDp: Dp,
    currentDestination: Destination,
    sidebarEntries: List<SidebarEntry>,
    activeProfile: ProfileEntity?,
    onSelectHome: () -> Unit,
    onSelectDestination: (Destination) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfiles: () -> Unit,
    onRescan: () -> Unit,
    content: @Composable () -> Unit,
) {
    val sidebarWidth by animateDpAsState(
        targetValue = if (sidebarOpen) 252.dp else 78.dp,
        animationSpec = ApertureTheme.motion.brandSpatial(),
        label = "desktopSidebarWidth",
    )
    val toggleFullscreen = LocalToggleFullscreen.current
    val isFullscreen = LocalIsFullscreen.current

    val pageMeta = remember(currentDestination, sidebarEntries) {
        when (currentDestination) {
            is Destination.Home -> Triple("home", "Home", Icons.Rounded.Home)
            is Destination.Movies -> Triple("movies", "Movies", Icons.Rounded.Movie)
            is Destination.Shows -> Triple("shows", "TV Shows", Icons.Rounded.Tv)
            is Destination.MyList -> Triple("mylist", "My List", Icons.Rounded.Bookmark)
            is Destination.Search -> Triple("search", "Search", Icons.Rounded.Search)
            is Destination.Settings -> Triple("settings", "Settings", Icons.Rounded.Settings)
            is Destination.Library -> {
                val match = sidebarEntries.firstOrNull { it.destination == currentDestination }
                Triple("jellyfin:${currentDestination.libraryId}", match?.label ?: "Library", match?.icon ?: Icons.Rounded.VideoLibrary)
            }
            else -> Triple("home", "Aperture", Icons.Rounded.Home)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(ApertureTheme.colorScheme.surfaceContainerLow)
    ) {
        // ---------- Left M3 Expressive Sidebar ----------
        Column(
            modifier = Modifier
                .width(sidebarWidth)
                .fillMaxHeight()
                .padding(
                    start = 12.dp,
                    end = 10.dp,
                    top = 12.dp + titleBarInsetDp,
                    bottom = 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // brand header + collapse toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = if (sidebarOpen) 8.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (sidebarOpen) Arrangement.SpaceBetween else Arrangement.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onToggleSidebar)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ApertureBrandMark(
                        modifier = Modifier.size(34.dp),
                        spinBlades = sidebarOpen,
                    )
                    AnimatedVisibility(
                        visible = sidebarOpen,
                        enter = fadeIn(ApertureTheme.motion.brandEffects()) + expandHorizontally(ApertureTheme.motion.brandSpatial()),
                        exit = fadeOut(ApertureTheme.motion.brandFastEffects()) + shrinkHorizontally(ApertureTheme.motion.brandFastSpatial()),
                    ) {
                        Text(
                            text = "Aperture",
                            style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ApertureBrandFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ApertureTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
                if (sidebarOpen) {
                    DesktopToolbarIconButton(
                        icon = Icons.AutoMirrored.Rounded.MenuOpen,
                        contentDescription = "Collapse sidebar",
                        onClick = onToggleSidebar,
                        size = 34.dp,
                    )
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
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (sidebarOpen) 12.dp else 8.dp,
                            vertical = 10.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (sidebarOpen) Arrangement.spacedBy(10.dp) else Arrangement.Center,
                    ) {
                        ProfileAvatar(activeProfile.name, activeProfile.colorId, 30.dp)
                        if (sidebarOpen) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = activeProfile.name,
                                    style = ApertureTheme.typography.mediaTitle.copy(fontWeight = FontWeight.SemiBold),
                                    color = ApertureTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Switch profile",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = ApertureTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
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

        // ---------- Right Workspace Canvas ----------
        val canvasShape = RoundedCornerShape(28.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(
                    top = titleBarInsetDp + 8.dp,
                    end = 10.dp,
                    bottom = 10.dp,
                )
                .clip(canvasShape)
                .background(ApertureTheme.colorScheme.surface)
                .border(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.24f), canvasShape)
        ) {
            // crisp M3 Expressive Top Workspace Bar :/
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ApertureTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!sidebarOpen) {
                    DesktopToolbarIconButton(
                        icon = Icons.Rounded.Menu,
                        contentDescription = "Expand sidebar",
                        onClick = onToggleSidebar,
                    )
                }
                if (currentDestination !is Destination.Home) {
                    ExpressiveShapeMedallion(
                        shape = navDestinationShape(pageMeta.first),
                        containerColor = ApertureTheme.colorScheme.primaryContainer,
                        contentColor = ApertureTheme.colorScheme.onPrimaryContainer,
                        size = 34.dp,
                    ) {
                        Icon(pageMeta.third, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = pageMeta.second,
                        style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ApertureBrandFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ApertureTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.weight(1f))

                if (currentDestination !is Destination.Search) {
                    val searchHover = remember { MutableInteractionSource() }
                    val searchIsHovered by searchHover.collectIsHoveredAsState()
                    val searchPillBg by animateColorAsState(
                        if (searchIsHovered) ApertureTheme.colorScheme.surfaceContainerHighest else ApertureTheme.colorScheme.surfaceContainerHigh,
                        ApertureTheme.motion.brandFastEffects(),
                        label = "topSearchBg",
                    )
                    Surface(
                        onClick = onOpenSearch,
                        shape = CircleShape,
                        color = searchPillBg,
                        border = BorderStroke(1.dp, ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.30f)),
                        interactionSource = searchHover,
                        modifier = Modifier
                            .widthIn(min = 240.dp, max = 340.dp)
                            .height(38.dp)
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = ApertureTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Search library…",
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = ApertureTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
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
    val corner by animateDpAsState(
        targetValue = if (selected) 26.dp else if (hovered) 18.dp else 14.dp,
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
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (expanded) 10.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(12.dp) else Arrangement.Center,
        ) {
            if (selected) {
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
            if (expanded) {
                Text(
                    text = label,
                    style = androidx.compose.material3.MaterialTheme.typography.titleSmall.copy(
                        fontFamily = ApertureBrandFontFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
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
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
        }
    }
}
