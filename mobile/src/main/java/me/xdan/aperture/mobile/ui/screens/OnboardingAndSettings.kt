package me.xdan.aperture.mobile.ui.screens

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WebAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import me.xdan.aperture.mobile.BuildConfig
import me.xdan.aperture.mobile.R
import me.xdan.aperture.mobile.data.ConnectionState
import me.xdan.aperture.mobile.data.Library
import me.xdan.aperture.ui.theme.seasonalSnowCap
import me.xdan.aperture.mobile.data.NavBarStyle
import me.xdan.aperture.mobile.data.NavTabIds
import me.xdan.aperture.mobile.data.ThemeChoice
import me.xdan.aperture.mobile.data.availableTabOptions
import me.xdan.aperture.mobile.data.resolveLibraryCategories
import me.xdan.aperture.mobile.data.resolveTabs
import me.xdan.aperture.mobile.ui.CompanionViewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import me.xdan.aperture.mobile.ui.components.CollectionIcons
import me.xdan.aperture.mobile.ui.components.CompanionEmphasizedType
import me.xdan.aperture.mobile.ui.components.ExpressiveConnectedGroup
import me.xdan.aperture.mobile.ui.components.ExpressiveShapeMedallion
import me.xdan.aperture.mobile.ui.components.ExpressiveWatermarkShape
import me.xdan.aperture.mobile.ui.components.LocalDeviceNoun
import me.xdan.aperture.mobile.ui.components.ScreenHeader
import me.xdan.aperture.mobile.ui.components.deviceIcon
import me.xdan.aperture.mobile.ui.theme.CompanionMotion
import me.xdan.aperture.mobile.ui.theme.PhoneThemeOptions
import me.xdan.aperture.mobile.ui.theme.brandPalette
import me.xdan.aperture.mobile.ui.theme.rememberCompanionHaptics
import me.xdan.aperture.mobile.ui.theme.supportsMaterialYou
import me.xdan.aperture.ui.component.ApertureBrandArtwork
import me.xdan.aperture.ui.component.ApertureBrandPose
import me.xdan.aperture.ui.component.ApertureThemeSwatch
import me.xdan.aperture.ui.theme.ApertureThemeOptions
import me.xdan.aperture.ui.theme.DynamicThemeId
import me.xdan.aperture.ui.theme.tokens.ApertureCornerRadius
import me.xdan.aperture.ui.theme.tokens.nestedRadius
import me.xdan.aperture.ui.theme.tokens.nestedRoundedShape
import me.xdan.aperture.ui.theme.tokens.segmentedItemShape

@Composable
private fun BrandHero(modifier: Modifier = Modifier) {
    // the shared Aperture mark, assembling once like the TV's launch animation
    val assembly = remember { Animatable(0f) }
    LaunchedEffect(Unit) { assembly.animateTo(1f, CompanionMotion.brandSlowSpatial()) }
    ApertureBrandArtwork(
        modifier = modifier,
        palette = MaterialTheme.colorScheme.brandPalette(),
        pose = { ApertureBrandPose(assembly = assembly.value, rotation = (1f - assembly.value) * -90f) }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(viewModel: CompanionViewModel) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var paired by remember { mutableStateOf(false) }
    LaunchedEffect(paired) {
        if (paired) {
            delay(900)
            viewModel.completeOnboarding()
        }
    }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AnimatedContent(targetState = page, label = "onboarding") { current ->
                if (current == 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Surface(
                            shape = RoundedCornerShape(32.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))) {
                                ExpressiveWatermarkShape(
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                    size = 160.dp,
                                    rotationDegrees = 14f,
                                    modifier = Modifier.align(Alignment.TopEnd).graphicsLayer {
                                        translationX = 40.dp.toPx()
                                        translationY = (-40).dp.toPx()
                                    },
                                )
                                Column(
                                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    BrandHero(Modifier.size(148.dp))
                                    Text(
                                        "Aperture Companion",
                                        style = CompanionEmphasizedType.displayEmphasized,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        "Browse the library on your TV or computer, start something playing, and control playback from your phone. " +
                                            "Your videos stay where they are; only details and artwork come to your phone.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = { page = 1 },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight),
                            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight)
                        ) { Text("Get started", style = CompanionEmphasizedType.titleMediumEmphasized) }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        Text("Pair with Aperture", style = MaterialTheme.typography.headlineMedium)
                        if (paired) {
                            Text("Paired! Loading your library…", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        } else {
                            PairingFlow(viewModel, onPaired = { paired = true })
                            TextButton(onClick = viewModel::completeOnboarding, modifier = Modifier.align(Alignment.End)) {
                                Text("Skip for now")
                            }
                        }
                    }
                }
            }
        }
    }
}

/** shown on browse tabs when there's no paired TV yet */
@Composable
fun NotPairedPrompt(onPair: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BrandHero(Modifier.size(120.dp))
        Text("Nothing paired", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Pair with Aperture on your TV or computer to browse and control it from here.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = onPair) { Text("Pair a device") }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    viewModel: CompanionViewModel,
    contentPadding: PaddingValues,
    onPair: () -> Unit,
    onOpenSearch: () -> Unit,
    onCustomizeLibrary: () -> Unit,
    onOpenDeviceSwitcher: () -> Unit = {},
    onOpenProfileSwitcher: () -> Unit = {},
    showHeader: Boolean = true,
) {
    val choice by viewModel.themeChoice.collectAsState()
    val tv by viewModel.pairedTv.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val selectedProfileId by viewModel.selectedProfileId.collectAsState()
    val tvState by viewModel.tvState.collectAsState()
    val connection by viewModel.connection.collectAsState()
    val library by viewModel.library.collectAsState()
    val navBarStyle by viewModel.navBarStyle.collectAsState()
    val savedTabs by viewModel.navTabs.collectAsState()
    val activeTabs = remember(savedTabs, library) { resolveTabs(savedTabs, library) }
    val haptics = rememberCompanionHaptics()
    var confirmForget by remember { mutableStateOf(false) }
    var customizeTabsOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(top = if (showHeader) 0.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showHeader) {
            ScreenHeader(
                title = "Settings",
                actions = {
                    if (library != null) {
                        IconButton(onClick = onOpenSearch) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search")
                        }
                    }
                }
            )
        }

        Column(
            Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val jellyfinSession by viewModel.jellyfinSession.collectAsState()
            var showJellyfinSignIn by remember { mutableStateOf(false) }
            SettingsSection("Direct Jellyfin & Playback") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = segmentedItemShape(0, if (tv != null) 2 else 1)
                ) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = {
                            Text(
                                jellyfinSession?.let { "${it.userName} · ${it.serverName}" } ?: "Direct Jellyfin sign-in",
                                style = CompanionEmphasizedType.titleMediumEmphasized
                            )
                        },
                        supportingContent = {
                            Text(
                                jellyfinSession?.serverUrl ?: "Browse and stream directly on this phone with ExoPlayer"
                            )
                        },
                        trailingContent = {
                            if (jellyfinSession != null) {
                                TextButton(onClick = viewModel::signOutJellyfin) { Text("Sign out") }
                            } else {
                                Button(onClick = { showJellyfinSignIn = true }) { Text("Sign in") }
                            }
                        }
                    )
                }
                if (tv != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = segmentedItemShape(1, 2)
                    ) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Rescan ${tv!!.name} library", style = CompanionEmphasizedType.titleMediumEmphasized) },
                            supportingContent = { Text("Trigger a remote media scan on the connected device") },
                            trailingContent = {
                                TextButton(onClick = viewModel::rescanPairedTv) { Text("Rescan") }
                            }
                        )
                    }
                }
            }
            if (showJellyfinSignIn) {
                var jfUrl by remember { mutableStateOf(tvState?.jellyfinServerId?.takeIf { it.startsWith("url:") }?.removePrefix("url:").orEmpty()) }
                var jfUser by remember { mutableStateOf("") }
                var jfPass by remember { mutableStateOf("") }
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showJellyfinSignIn = false },
                    title = { Text("Sign in to Jellyfin") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.OutlinedTextField(
                                value = jfUrl,
                                onValueChange = { jfUrl = it },
                                label = { Text("Server URL") },
                                singleLine = true
                            )
                            androidx.compose.material3.OutlinedTextField(
                                value = jfUser,
                                onValueChange = { jfUser = it },
                                label = { Text("Username") },
                                singleLine = true
                            )
                            androidx.compose.material3.OutlinedTextField(
                                value = jfPass,
                                onValueChange = { jfPass = it },
                                label = { Text("Password") },
                                singleLine = true
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.signInJellyfin(jfUrl, jfUser, jfPass)
                                showJellyfinSignIn = false
                            },
                            enabled = jfUrl.isNotBlank() && jfUser.isNotBlank()
                        ) { Text("Sign in") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showJellyfinSignIn = false }) { Text("Cancel") }
                    }
                )
            }

            SettingsSection("${LocalDeviceNoun.current.replaceFirstChar { it.uppercase() }}") {
                val current = tv
                if (current == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = segmentedItemShape(0, 1),
                        modifier = Modifier.seasonalSnowCap(
                            cornerInset = nestedRadius(ApertureCornerRadius.segmentedOuter, 2.dp),
                            maxHeight = 4.8.dp,
                            seedBias = 101,
                            catchChance = 0.44f
                        )
                    ) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = {
                                ExpressiveShapeMedallion(
                                    shape = MaterialShapes.Cookie6Sided.toShape(),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    size = 40.dp,
                                ) { Icon(Icons.Rounded.Tv, null, modifier = Modifier.size(20.dp)) }
                            },
                            headlineContent = { Text("Nothing paired", style = CompanionEmphasizedType.titleMediumEmphasized) },
                            trailingContent = { Button(onClick = onPair) { Text("Pair") } }
                        )
                    }
                } else {
                    val profiles = tvState?.profiles.orEmpty()
                    val deviceSegmentCount = if (profiles.size > 1) 2 else 1
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = segmentedItemShape(0, deviceSegmentCount),
                        modifier = Modifier.seasonalSnowCap(
                            cornerInset = nestedRadius(ApertureCornerRadius.segmentedOuter, 2.dp),
                            maxHeight = 4.8.dp,
                            seedBias = 102,
                            catchChance = 0.44f
                        )
                    ) {
                        Column {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                leadingContent = {
                                    ExpressiveShapeMedallion(
                                        shape = MaterialShapes.Cookie6Sided.toShape(),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        size = 40.dp,
                                    ) { Icon(deviceIcon(tvState?.deviceKind ?: current.deviceKind), null, modifier = Modifier.size(20.dp)) }
                                },
                                headlineContent = { Text(tvState?.tvName ?: current.name, style = CompanionEmphasizedType.titleMediumEmphasized) },
                                supportingContent = {
                                    Text(
                                        when (val c = connection) {
                                            ConnectionState.Connected -> tvState?.profileName
                                                ?.let { "Connected · Watching as $it" }
                                                ?: "Connected · ${current.host}"
                                            ConnectionState.Connecting -> "Connecting…"
                                            is ConnectionState.Offline -> "Offline · retrying in ${c.retryInSeconds}s"
                                            ConnectionState.Revoked -> "This phone was removed on the ${LocalDeviceNoun.current}"
                                            ConnectionState.NotPaired -> "Not paired"
                                        }
                                    )
                                }
                            )
                            FlowRow(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(onClick = onOpenDeviceSwitcher) {
                                    Icon(Icons.Rounded.Devices, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (pairedDevices.size > 1) "Switch (${pairedDevices.size})" else "Devices", maxLines = 1, softWrap = false)
                                }
                                TextButton(onClick = { confirmForget = true }) {
                                    Icon(Icons.Rounded.LinkOff, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Unpair", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    if (profiles.size > 1) {
                        val activeProf = selectedProfileId?.let { id -> profiles.firstOrNull { it.id == id } }
                        Surface(
                            onClick = onOpenProfileSwitcher,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = segmentedItemShape(1, deviceSegmentCount)
                        ) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                leadingContent = {
                                    ExpressiveShapeMedallion(
                                        shape = MaterialShapes.Cookie9Sided.toShape(),
                                        containerColor = activeProf?.let { profileAccentColor(it.colorId) } ?: MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = if (activeProf != null) Color(0xFF121016) else MaterialTheme.colorScheme.onSecondaryContainer,
                                        size = 40.dp,
                                    ) {
                                        if (activeProf != null) {
                                            Text(
                                                activeProf.name.trim().firstOrNull()?.uppercase() ?: "?",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                },
                                headlineContent = { Text("Browsing profile", style = CompanionEmphasizedType.titleMediumEmphasized) },
                                supportingContent = {
                                    Text(
                                        if (activeProf != null) "${activeProf.name} (phone only)"
                                        else "Following ${LocalDeviceNoun.current} (${tvState?.profileName ?: "active"})"
                                    )
                                }
                            )
                        }
                    }
                }
            }

            SettingsSection("Navigation & Library") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = segmentedItemShape(0, 3),
                    modifier = Modifier.seasonalSnowCap(
                        cornerInset = nestedRadius(ApertureCornerRadius.segmentedOuter, 2.dp),
                        maxHeight = 4.8.dp,
                        seedBias = 103,
                        catchChance = 0.44f
                    )
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Bottom bar style", style = CompanionEmphasizedType.labelEmphasized)
                        ExpressiveConnectedGroup(
                            options = NavBarStyle.entries,
                            selectedOption = navBarStyle,
                            onSelect = { viewModel.setNavBarStyle(it) },
                            label = { it.label },
                            icon = { style ->
                                if (style == NavBarStyle.FLOATING) Icons.Rounded.ViewCarousel else Icons.Rounded.WebAsset
                            },
                        )
                    }
                }
                Surface(
                    onClick = { customizeTabsOpen = true },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = segmentedItemShape(1, 3)
                ) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            ExpressiveShapeMedallion(
                                shape = MaterialShapes.Clover4Leaf.toShape(),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                size = 40.dp,
                            ) { Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(20.dp)) }
                        },
                        headlineContent = { Text("Navigation tabs", style = CompanionEmphasizedType.titleMediumEmphasized) },
                        supportingContent = {
                            Text("${activeTabs.joinToString(" · ") { it.label }} (${activeTabs.size}/${NavTabIds.MAX_TABS})")
                        }
                    )
                }
                Surface(
                    onClick = onCustomizeLibrary,
                    enabled = library != null,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = segmentedItemShape(2, 3)
                ) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            ExpressiveShapeMedallion(
                                shape = MaterialShapes.SoftBurst.toShape(),
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                size = 40.dp,
                            ) { Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(20.dp)) }
                        },
                        headlineContent = { Text("Library order", style = CompanionEmphasizedType.titleMediumEmphasized) },
                        supportingContent = { Text("Reorder categories shown on the Library tab") }
                    )
                }
            }

            SettingsSection("Theme") {
                val hasMaterialYou = supportsMaterialYou()
                val themeCardCount = if (hasMaterialYou) 4 else 3
                val palettesIdx = if (hasMaterialYou) 2 else 1
                val seasonalIdx = themeCardCount - 1

                ThemeSegmentedRow(
                    selected = choice == ThemeChoice.SYNC_TV,
                    segmentIndex = 0,
                    segmentCount = themeCardCount,
                    icon = Icons.Rounded.Sync,
                    title = "Match ${LocalDeviceNoun.current.replaceFirstChar { it.uppercase() }}",
                    subtitle = tvState?.let { state ->
                        when {
                            state.themeId == DynamicThemeId -> "${LocalDeviceNoun.current.replaceFirstChar { it.uppercase() }} uses Artwork Dynamic · Aperture Purple here"
                            state.themeId == me.xdan.aperture.ui.theme.PhoneThemeId && state.themeDeviceId == viewModel.deviceId ->
                                "${LocalDeviceNoun.current.replaceFirstChar { it.uppercase() }} matches this phone · Material You"
                            state.themeId == me.xdan.aperture.ui.theme.PhoneThemeId -> "${LocalDeviceNoun.current.replaceFirstChar { it.uppercase() }} matches another phone's colours"
                            else -> ApertureThemeOptions.firstOrNull { it.id == state.themeId }?.label
                        }
                    } ?: "Follows the ${LocalDeviceNoun.current}'s theme",
                    onClick = {
                        haptics.tick()
                        viewModel.setThemeChoice(ThemeChoice.SYNC_TV)
                    }
                )
                if (hasMaterialYou) {
                    ThemeSegmentedRow(
                        selected = choice == ThemeChoice.MATERIAL_YOU,
                        segmentIndex = 1,
                        segmentCount = themeCardCount,
                        icon = Icons.Rounded.Wallpaper,
                        title = "Material You",
                        subtitle = "Colours from your wallpaper, light or dark with your phone",
                        onClick = {
                            haptics.tick()
                            viewModel.setThemeChoice(ThemeChoice.MATERIAL_YOU)
                        }
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = segmentedItemShape(palettesIdx, themeCardCount),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val paletteTileShape = nestedRoundedShape(
                        outer = ApertureCornerRadius.segmentedOuter,
                        padding = 14.dp,
                        minRadius = ApertureCornerRadius.medium
                    )
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(16.dp))
                            Text("Aperture palettes", style = MaterialTheme.typography.titleSmall)
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PhoneThemeOptions.forEach { option ->
                                val selected = choice == option.id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(76.dp).clip(paletteTileShape)
                                        .selectable(selected = selected, role = Role.RadioButton) {
                                            haptics.tick()
                                            viewModel.setThemeChoice(option.id)
                                        }
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        Modifier
                                            .size(64.dp)
                                            .then(
                                                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                else Modifier
                                            )
                                            .padding(4.dp)
                                    ) {
                                        ApertureThemeSwatch(
                                            option = option,
                                            outlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Text(
                                        option.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                val seasonalTouches by viewModel.seasonalTouches.collectAsState()
                Surface(
                    onClick = {
                        val next = !seasonalTouches
                        haptics.toggle(next)
                        viewModel.setSeasonalTouches(next)
                    },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = segmentedItemShape(seasonalIdx, themeCardCount)
                ) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            ExpressiveShapeMedallion(
                                shape = MaterialShapes.Flower.toShape(),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                size = 40.dp,
                            ) { Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(20.dp)) }
                        },
                        headlineContent = { Text("Seasonal Touches", style = CompanionEmphasizedType.titleMediumEmphasized) },
                        supportingContent = { Text("Material snow and frosted button accents") },
                        trailingContent = {
                            Switch(
                                checked = seasonalTouches,
                                onCheckedChange = { enabled ->
                                    haptics.toggle(enabled)
                                    viewModel.setSeasonalTouches(enabled)
                                }
                            )
                        }
                    )
                }
            }

            SettingsSection("About") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = segmentedItemShape(0, 1),
                    modifier = Modifier.seasonalSnowCap(
                        cornerInset = nestedRadius(ApertureCornerRadius.segmentedOuter, 2.dp),
                        maxHeight = 4.8.dp,
                        seedBias = 104,
                        catchChance = 0.44f
                    )
                ) {
                    Box(Modifier.fillMaxWidth().clip(segmentedItemShape(0, 1))) {
                        ExpressiveWatermarkShape(
                            shape = MaterialShapes.Cookie12Sided.toShape(),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                            size = 92.dp,
                            rotationDegrees = 16f,
                            modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer {
                                translationX = 24.dp.toPx()
                                translationY = 26.dp.toPx()
                            },
                        )
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = {
                                ExpressiveShapeMedallion(
                                    shape = MaterialShapes.Cookie9Sided.toShape(),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    size = 40.dp,
                                ) { Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(20.dp)) }
                            },
                            headlineContent = { Text("Aperture Companion ${BuildConfig.VERSION_NAME}", style = CompanionEmphasizedType.titleMediumEmphasized) },
                            supportingContent = { Text("Companion remote for Aperture") }
                        )
                    }
                }
            }

            val uriHandler = LocalUriHandler.current
            SettingsSection("The Movie Database") {
                Surface(
                    onClick = { uriHandler.openUri("https://www.themoviedb.org") },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = segmentedItemShape(0, 1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .seasonalSnowCap(
                            cornerInset = nestedRadius(ApertureCornerRadius.segmentedOuter, 2.dp),
                            maxHeight = 4.8.dp,
                            seedBias = 105,
                            catchChance = 0.44f
                        )
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Image(
                                painter = painterResource(R.drawable.tmdb_logo),
                                contentDescription = "TMDB logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(20.dp)
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open themoviedb.org",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            "This product uses the TMDB API but is not endorsed or certified by TMDB.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "themoviedb.org",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmForget) {
        AlertDialog(
            onDismissRequest = { confirmForget = false },
            title = { Text("Unpair this ${LocalDeviceNoun.current}?") },
            text = { Text("You'll need to scan the ${LocalDeviceNoun.current}'s code again to reconnect.") },
            confirmButton = {
                TextButton(onClick = { confirmForget = false; viewModel.forgetTv() }) { Text("Unpair") }
            },
            dismissButton = { TextButton(onClick = { confirmForget = false }) { Text("Cancel") } }
        )
    }

    if (customizeTabsOpen) {
        CustomizeTabsSheet(
            savedTabs = savedTabs,
            library = library,
            onSave = viewModel::setNavTabs,
            onReset = viewModel::resetNavTabs,
            onDismiss = { customizeTabsOpen = false }
        )
    }
}

@Composable
private fun DraggableReorderRow(
    itemKey: String,
    icon: ImageVector,
    label: String,
    isDragging: Boolean,
    dragOffsetY: Float,
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    val containerColor by animateColorAsState(
        targetValue = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = CompanionMotion.brandFastEffects(),
        label = "reorderColor"
    )
    val elevation by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 0.dp,
        animationSpec = CompanionMotion.brandFastSpatial(),
        label = "reorderElev"
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        shadowElevation = elevation,
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = if (isDragging) dragOffsetY else 0f
                val s = if (isDragging) 1.02f else 1f
                scaleX = s
                scaleY = s
            }
    ) {
        Row(
            Modifier.padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(itemKey) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount.y)
                            },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() }
                        )
                    }
            ) {
                Icon(
                    Icons.Rounded.DragHandle,
                    contentDescription = "Drag to reorder $label",
                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailing != null) {
                trailing()
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeTabsSheet(
    savedTabs: List<String>?,
    library: Library?,
    onSave: (List<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val active = remember(savedTabs, library) { resolveTabs(savedTabs, library) }
    val allOptions = remember(library) { availableTabOptions(library) }
    val activeIds = remember(active) { active.map { it.id }.toSet() }
    val available = remember(allOptions, activeIds) { allOptions.filter { it.id !in activeIds } }
    val canAdd = active.size < NavTabIds.MAX_TABS

    val listState = rememberLazyListState()
    val haptics = rememberCompanionHaptics()
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var orderedIds by remember { mutableStateOf(active.map { it.id }) }
    LaunchedEffect(active, draggedId) {
        if (draggedId == null) orderedIds = active.map { it.id }
    }
    val tabById = remember(active) { active.associateBy { it.id } }
    val displayedTabs = remember(orderedIds, tabById) { orderedIds.mapNotNull(tabById::get) }
    val currentSave by rememberUpdatedState(onSave)
    val currentOrderedIds by rememberUpdatedState(orderedIds)

    fun handleDrag(itemId: String, deltaY: Float) {
        dragOffsetY += deltaY
        val key = "active:$itemId"
        val visible = listState.layoutInfo.visibleItemsInfo
        val draggedInfo = visible.firstOrNull { it.key == key } ?: return
        val draggedCenter = draggedInfo.offset + dragOffsetY + draggedInfo.size / 2f
        val targetInfo = visible.firstOrNull { info ->
            val infoKey = info.key as? String ?: return@firstOrNull false
            if (!infoKey.startsWith("active:") || infoKey == key) return@firstOrNull false
            draggedCenter in info.offset.toFloat()..(info.offset + info.size).toFloat()
        } ?: return
        val targetId = (targetInfo.key as String).removePrefix("active:")
        val ids = currentOrderedIds.toMutableList()
        val fromIdx = ids.indexOf(itemId)
        val toIdx = ids.indexOf(targetId)
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) return
        ids.add(toIdx, ids.removeAt(fromIdx))
        orderedIds = ids
        dragOffsetY -= (targetInfo.offset - draggedInfo.offset)
        haptics.tick()
        currentSave(ids)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        me.xdan.aperture.ui.theme.SeasonalSnowPopupHost(flakeCount = 20) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "header") {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Navigation tabs", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Reorder or add up to ${NavTabIds.MAX_TABS} tabs · ${active.size}/${NavTabIds.MAX_TABS}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = {
                        haptics.confirm()
                        onReset()
                    }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }

            itemsIndexed(displayedTabs, key = { _, item -> "active:${item.id}" }) { _, tab ->
                val isDragging = draggedId == tab.id
                DraggableReorderRow(
                    itemKey = tab.id,
                    icon = tab.selectedIcon,
                    label = tab.label,
                    isDragging = isDragging,
                    dragOffsetY = dragOffsetY,
                    modifier = if (isDragging) Modifier else Modifier.animateItem(placementSpec = CompanionMotion.brandSpatial()),
                    onDragStart = {
                        draggedId = tab.id
                        dragOffsetY = 0f
                        haptics.contextClick()
                    },
                    onDrag = { deltaY -> handleDrag(tab.id, deltaY) },
                    onDragEnd = {
                        draggedId = null
                        dragOffsetY = 0f
                    },
                    trailing = if (tab.removable && active.size > NavTabIds.MIN_TABS) {
                        {
                            IconButton(
                                onClick = {
                                    haptics.toggle(false)
                                    onSave(orderedIds.filterNot { it == tab.id })
                                }
                            ) {
                                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Remove ${tab.label}")
                            }
                        }
                    } else null
                )
            }

            if (available.isNotEmpty()) {
                item(key = "add_header") {
                    Text(
                        if (canAdd) "Add a tab" else "Remove a tab to add another (max ${NavTabIds.MAX_TABS})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp)
                    )
                }
                itemsIndexed(available, key = { _, item -> "avail:${item.id}" }) { _, tab ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (canAdd) 1f else 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(tab.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(tab.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    haptics.toggle(true)
                                    val ids = orderedIds.toMutableList()
                                    val settingsIdx = ids.indexOf(NavTabIds.SETTINGS)
                                    if (settingsIdx >= 0) ids.add(settingsIdx, tab.id) else ids.add(tab.id)
                                    onSave(ids)
                                },
                                enabled = canAdd
                            ) { Icon(Icons.Rounded.Add, contentDescription = "Add ${tab.label}") }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") { Spacer(Modifier.height(16.dp)) }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeLibrarySheet(
    libraryOrder: List<String>?,
    library: Library,
    onSave: (List<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val categories = remember(libraryOrder, library) { resolveLibraryCategories(libraryOrder, library) }
    val listState = rememberLazyListState()
    val haptics = rememberCompanionHaptics()
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var orderedIds by remember { mutableStateOf(categories.map { it.id }) }
    LaunchedEffect(categories, draggedId) {
        if (draggedId == null) orderedIds = categories.map { it.id }
    }
    val categoryById = remember(categories) { categories.associateBy { it.id } }
    val displayed = remember(orderedIds, categoryById) { orderedIds.mapNotNull(categoryById::get) }
    val currentSave by rememberUpdatedState(onSave)
    val currentOrderedIds by rememberUpdatedState(orderedIds)

    fun handleDrag(itemId: String, deltaY: Float) {
        dragOffsetY += deltaY
        val key = "cat:$itemId"
        val visible = listState.layoutInfo.visibleItemsInfo
        val draggedInfo = visible.firstOrNull { it.key == key } ?: return
        val draggedCenter = draggedInfo.offset + dragOffsetY + draggedInfo.size / 2f
        val targetInfo = visible.firstOrNull { info ->
            val infoKey = info.key as? String ?: return@firstOrNull false
            if (!infoKey.startsWith("cat:") || infoKey == key) return@firstOrNull false
            draggedCenter in info.offset.toFloat()..(info.offset + info.size).toFloat()
        } ?: return
        val targetId = (targetInfo.key as String).removePrefix("cat:")
        val ids = currentOrderedIds.toMutableList()
        val fromIdx = ids.indexOf(itemId)
        val toIdx = ids.indexOf(targetId)
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) return
        ids.add(toIdx, ids.removeAt(fromIdx))
        orderedIds = ids
        dragOffsetY -= (targetInfo.offset - draggedInfo.offset)
        haptics.tick()
        currentSave(ids)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        me.xdan.aperture.ui.theme.SeasonalSnowPopupHost(flakeCount = 20) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "header") {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Library order", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Drag to reorder categories on Library",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = {
                        haptics.confirm()
                        onReset()
                    }) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }

            itemsIndexed(displayed, key = { _, cat -> "cat:${cat.id}" }) { _, category ->
                val isDragging = draggedId == category.id
                DraggableReorderRow(
                    itemKey = category.id,
                    icon = CollectionIcons.forId(category.iconId),
                    label = category.name,
                    isDragging = isDragging,
                    dragOffsetY = dragOffsetY,
                    modifier = if (isDragging) Modifier else Modifier.animateItem(placementSpec = CompanionMotion.brandSpatial()),
                    onDragStart = {
                        draggedId = category.id
                        dragOffsetY = 0f
                        haptics.contextClick()
                    },
                    onDrag = { deltaY -> handleDrag(category.id, deltaY) },
                    onDragEnd = {
                        draggedId = null
                        dragOffsetY = 0f
                    }
                )
            }

            item(key = "bottom_spacer") { Spacer(Modifier.height(16.dp)) }
        }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            title,
            style = CompanionEmphasizedType.labelEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
    }
}

@Composable
private fun ThemeSegmentedRow(
    selected: Boolean,
    segmentIndex: Int,
    segmentCount: Int,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    var shed by remember { mutableIntStateOf(0) }
    val cardShape = segmentedItemShape(index = segmentIndex, count = segmentCount)
    val snowInset = if (segmentIndex == 0 || segmentCount == 1) {
        nestedRadius(ApertureCornerRadius.segmentedOuter, 2.dp)
    } else {
        ApertureCornerRadius.segmentedInner
    }
    Surface(
        onClick = { shed++; onClick() },
        shape = cardShape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.seasonalSnowCap(cornerInset = snowInset, maxHeight = 4.2.dp, shedVersion = shed, seedBias = title.hashCode(), catchChance = 0.46f),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            if (selected) Icon(Icons.Rounded.Check, null)
        }
    }
}

/** full-screen pairing reached from Settings or empty states, with predictive back */
@Composable
fun PairingPage(viewModel: CompanionViewModel, onDone: () -> Unit) {
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(enabled = true) { events ->
        try {
            events.collect { event ->
                backProgress = event.progress
                backEdge = event.swipeEdge
            }
            onDone()
        } catch (_: CancellationException) {
            val anim = Animatable(backProgress)
            anim.animateTo(0f, CompanionMotion.brandFastSpatial()) {
                backProgress = value
            }
        }
    }

    val slideSign = if (backEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
    val cornerDp = (28f * backProgress).dp
    val scale = 1f - 0.08f * backProgress

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = slideSign * backProgress * size.width * 0.14f
                shape = RoundedCornerShape(cornerDp)
                clip = backProgress > 0f
            }
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDone) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Pair with Aperture", style = MaterialTheme.typography.headlineSmall)
            }
            PairingFlow(viewModel, onPaired = onDone)
        }
    }
}
