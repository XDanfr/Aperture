package me.xdan.aperture.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Carousel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import androidx.tv.material3.rememberCarouselState
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay
import me.xdan.aperture.ui.component.expressive.ExpressiveWatermarkShape
import me.xdan.aperture.ui.component.expressive.expressiveFocusedPrimary
import me.xdan.aperture.ui.platform.usesMouse
import me.xdan.aperture.ui.theme.ApertureBrandFontFamily
import me.xdan.aperture.ui.theme.ApertureTheme
import me.xdan.aperture.util.BackdropImageUsage
import me.xdan.aperture.util.ScreenMetrics
import me.xdan.aperture.util.backdropImageSpec
import me.xdan.aperture.util.backdropImageUrl
import org.koin.compose.koinInject

/** unified slide model for both local and Jellyfin Spotlight featured carousels */
data class SpotlightSlide(
    val id: String,
    val title: String,
    val overline: String? = null,
    val overview: String? = null,
    val backdrop: String? = null,
    val logo: String? = null,
    val progress: Float = 0f,
    val actionLabel: String = "Watch Now",
    val showDirectPlayOnDesktop: Boolean = true,
)

/**
 * native Android TV Featured Carousel following Google's TV design guidelines
 * (https://developer.android.com/design/ui/tv/guides/components/featured-carousel).
 *
 * supports both variants:
 * - **Immersive** (`isCard = false`): Edge-to-edge hero that melts seamlessly into the page
 *   background and sidebar (Google's recommended variant for TV apps with a navigation drawer)
 * - **Card** (`isCard = true`): Inset rounded hero card with a crisp, flicker-free focus border.
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeaturedSpotlightCarousel(
    items: List<SpotlightSlide>,
    isCard: Boolean,
    expressiveFlourishes: Boolean,
    browsingPaused: Boolean,
    allowUnfocusedArtworkUpdates: Boolean,
    onActiveItemChanged: (index: Int) -> Unit,
    onPrimaryAction: (index: Int, requester: FocusRequester) -> Unit,
    onDetailsAction: (index: Int, requester: FocusRequester) -> Unit,
    drawerFocusRequester: FocusRequester? = null,
    entryFocusRequester: FocusRequester? = null,
    onContentFocused: (FocusRequester) -> Unit = {},
) {
    if (items.isEmpty()) return

    val carouselState = rememberCarouselState()
    val carouselFocusRequester = entryFocusRequester ?: remember { FocusRequester() }
    val buttonRequesters = remember(items.map { it.id }) { List(items.size) { FocusRequester() } }
    var focused by remember { mutableStateOf(false) }
    // debounce focus loss briefly so slide-swap focus handoffs inside Carousel
    // never make the Card focus outline fade out and back in
    var visualFocused by remember { mutableStateOf(false) }
    LaunchedEffect(focused) {
        if (focused) {
            visualFocused = true
        } else {
            delay(120)
            visualFocused = false
        }
    }

    val screenMetrics = koinInject<ScreenMetrics>()
    val backdropSpec = remember(screenMetrics) {
        backdropImageSpec(screenMetrics, BackdropImageUsage.HOME)
    }
    val prefetchItems = remember(items) {
        items.map { ArtworkPrefetchItem(it.backdrop, it.logo) }
    }
    PrefetchArtwork(
        items = prefetchItems,
        backdropSpec = backdropSpec,
        activeIndex = carouselState.activeItemIndex,
    )

    var activeSlideReady by remember { mutableStateOf(false) }

    val spotlightFillProgress = rememberSpotlightAutoAdvanceProgress(
        itemCount = items.size,
        activeIndex = carouselState.activeItemIndex,
        paused = browsingPaused || !activeSlideReady,
        onAdvance = {
            // Keep focus anchored on the outer Carousel box before swapping slides so hasFocus
            // stays true continuously (zero border flicker), and never touch focus if unfocused
            if (focused && !usesMouse) {
                runCatching { carouselFocusRequester.requestFocus() }
            }
            carouselState.moveToNextItem(items.size)
        },
    )

    LaunchedEffect(carouselState.activeItemIndex, items, focused, allowUnfocusedArtworkUpdates) {
        val index = carouselState.activeItemIndex
        if (index !in items.indices) return@LaunchedEffect
        if (focused) {
            onActiveItemChanged(index)
        } else if (allowUnfocusedArtworkUpdates) {
            delay(180)
            if (allowUnfocusedArtworkUpdates && carouselState.activeItemIndex == index) {
                onActiveItemChanged(index)
            }
        }
    }

    val primary = ApertureTheme.colorScheme.primary
    val pageBackground = MaterialTheme.colorScheme.background
    val cardShape = RoundedCornerShape(if (usesMouse) 24.dp else 16.dp)
    val cardBorderColor by animateColorAsState(
        targetValue = if (visualFocused && !usesMouse) primary else ApertureTheme.colorScheme.borderVariant.copy(alpha = 0.34f),
        animationSpec = ApertureTheme.motion.brandFastEffects(),
        label = "spotlightCardBorder",
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val heroHeight = if (isCard) {
            if (usesMouse) (maxWidth * 0.40f).coerceIn(380.dp, 520.dp) else 340.dp
        } else {
            if (usesMouse) (maxWidth * 0.42f).coerceIn(400.dp, 540.dp) else 400.dp
        }

        val carouselBlock: @Composable () -> Unit = {
            Box(Modifier.fillMaxSize()) {
                val crossfadeTransform = remember {
                    fadeIn(tween(420)) togetherWith fadeOut(tween(320))
                }
                Carousel(
                    itemCount = items.size,
                    carouselState = carouselState,
                    autoScrollDurationMillis = Long.MAX_VALUE,
                    contentTransformStartToEnd = crossfadeTransform,
                    contentTransformEndToStart = crossfadeTransform,
                    carouselIndicator = {
                        if (items.size > 1) {
                            SpotlightProgressDots(
                                count = items.size,
                                activeIndex = carouselState.activeItemIndex,
                                activeProgress = spotlightFillProgress,
                                activeColor = primary,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(
                                        end = if (isCard) 28.dp else if (usesMouse) 36.dp else 48.dp,
                                        bottom = if (isCard) 24.dp else 32.dp,
                                    )
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (drawerFocusRequester != null && carouselState.activeItemIndex == 0) {
                                Modifier.focusProperties { left = drawerFocusRequester }
                            } else Modifier
                        )
                        .focusRequester(carouselFocusRequester)
                        .onFocusChanged { focusState ->
                            focused = focusState.hasFocus
                        }
                ) { index ->
                    val item = items[index]
                    val buttonRequester = buttonRequesters[index]
                    val platformContext = LocalPlatformContext.current
                    var backdropResolved by remember(item.id, item.backdrop) {
                        mutableStateOf(item.backdrop.isNullOrBlank())
                    }
                    var logoResolved by remember(item.id, item.logo) {
                        mutableStateOf(item.logo.isNullOrBlank())
                    }
                    var loadTimedOut by remember(item.id) { mutableStateOf(false) }
                    LaunchedEffect(item.id) {
                        delay(2_200)
                        loadTimedOut = true
                    }
                    val slideReady = (backdropResolved && logoResolved) || loadTimedOut
                    LaunchedEffect(slideReady, index, carouselState.activeItemIndex) {
                        if (index == carouselState.activeItemIndex) {
                            activeSlideReady = slideReady
                        }
                    }
                    val contentAlpha by animateFloatAsState(
                        targetValue = if (slideReady) 1f else 0f,
                        animationSpec = tween(260),
                        label = "spotlightSlideAlpha",
                    )

                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha }) {
                            if (item.backdrop.isNullOrBlank()) {
                                ArtworkFallback(
                                    title = item.title,
                                    isFocused = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val resolvedUrl = remember(item.backdrop, backdropSpec) {
                                    if (item.backdrop.startsWith("http://") ||
                                        item.backdrop.startsWith("https://") ||
                                        item.backdrop.startsWith("content://")
                                    ) {
                                        item.backdrop
                                    } else {
                                        backdropImageUrl(item.backdrop, backdropSpec)
                                    }
                                }
                                val backdropRequest = remember(resolvedUrl, backdropSpec, platformContext) {
                                    ImageRequest.Builder(platformContext)
                                        .data(resolvedUrl)
                                        .size(backdropSpec.widthPx, backdropSpec.heightPx)
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = backdropRequest,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    onSuccess = { backdropResolved = true },
                                    onError = { backdropResolved = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // cinematic scrim tailored to Immersive vs Card guidelines
                            if (isCard) {
                                CardCarouselScrim()
                            } else {
                                ImmersiveCarouselScrim(backgroundColor = pageBackground)
                            }

                            if (expressiveFlourishes) {
                                ExpressiveWatermarkShape(
                                    shape = MaterialShapes.SoftBurst.toShape(),
                                    tint = primary.copy(alpha = 0.09f),
                                    size = 210.dp,
                                    rotationDegrees = 16f,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .graphicsLayer { translationX = 52f; translationY = -52f }
                                )
                            }

                            // content block: Overline -> Title/Logo -> Description -> Progress -> CTA
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(
                                        start = if (isCard) 32.dp else if (usesMouse) 36.dp else 48.dp,
                                        end = if (isCard) 32.dp else 48.dp,
                                        bottom = if (isCard) 28.dp else 32.dp,
                                    )
                                    .fillMaxWidth(if (usesMouse) 0.54f else 0.58f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!item.overline.isNullOrBlank()) {
                                    Text(
                                        text = item.overline,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.80f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                TitleLogo(
                                    logoPathOrUrl = item.logo,
                                    title = item.title,
                                    maxHeight = if (usesMouse) 96.dp else if (isCard) 76.dp else 88.dp,
                                    maxWidth = if (usesMouse) 400.dp else 360.dp,
                                    alignment = Alignment.BottomStart,
                                    onResolved = { logoResolved = true },
                                    fallback = {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.displayMedium.copy(
                                                fontFamily = ApertureBrandFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                )

                            if (!item.overview.isNullOrBlank()) {
                                Text(
                                    text = item.overview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.82f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (item.progress > 0.01f && item.progress < 0.98f) {
                                LinearWavyProgressIndicator(
                                    progress = { item.progress.coerceIn(0f, 1f) },
                                    waveSpeed = 0.dp,
                                    color = primary,
                                    trackColor = Color.White.copy(alpha = 0.24f),
                                    modifier = Modifier.width(220.dp),
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            val primaryInteraction = remember { MutableInteractionSource() }
                            val primaryPressed by primaryInteraction.collectIsPressedAsState()
                            val primaryHovered by primaryInteraction.collectIsHoveredAsState()
                            val detailsInteraction = remember { MutableInteractionSource() }
                            val detailsPressed by detailsInteraction.collectIsPressedAsState()
                            val detailsHovered by detailsInteraction.collectIsHoveredAsState()

                            // on TV, corner rounding follows the debounced outer Spotlight focus state
                            // (`visualFocused`) so it morphs once when entering/leaving Spotlight rather
                            // than bouncing on every slide transition. On desktop, rounding changes only
                            // on select/press — never on hover
                            val primaryOuterCorner by animateDpAsState(
                                targetValue = when {
                                    primaryPressed -> 10.dp
                                    !usesMouse && visualFocused -> 14.dp
                                    else -> 22.dp
                                },
                                animationSpec = ApertureTheme.motion.brandFastSpatial(),
                                label = "spotlightPrimaryOuter",
                            )
                            val primaryInnerCorner by animateDpAsState(
                                targetValue = when {
                                    usesMouse && primaryPressed -> 10.dp
                                    usesMouse -> 6.dp
                                    primaryPressed -> 10.dp
                                    visualFocused -> 14.dp
                                    else -> 22.dp
                                },
                                animationSpec = ApertureTheme.motion.brandFastSpatial(),
                                label = "spotlightPrimaryInner",
                            )
                            val detailsOuterCorner by animateDpAsState(
                                targetValue = if (detailsPressed) 10.dp else 22.dp,
                                animationSpec = ApertureTheme.motion.brandFastSpatial(),
                                label = "spotlightDetailsOuter",
                            )
                            val detailsInnerCorner by animateDpAsState(
                                targetValue = if (detailsPressed) 10.dp else 6.dp,
                                animationSpec = ApertureTheme.motion.brandFastSpatial(),
                                label = "spotlightDetailsInner",
                            )

                            val primaryShape = RoundedCornerShape(
                                topStart = primaryOuterCorner,
                                bottomStart = primaryOuterCorner,
                                topEnd = primaryInnerCorner,
                                bottomEnd = primaryInnerCorner,
                            )
                            val detailsShape = RoundedCornerShape(
                                topStart = detailsInnerCorner,
                                bottomStart = detailsInnerCorner,
                                topEnd = detailsOuterCorner,
                                bottomEnd = detailsOuterCorner,
                            )

                            val primaryHoverFill = expressiveFocusedPrimary()
                            val primaryPressFill = lerp(primary, Color.Black, 0.08f)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (usesMouse) 2.dp else 12.dp),
                            ) {
                                Button(
                                    onClick = {
                                        if (usesMouse && item.showDirectPlayOnDesktop) {
                                            onPrimaryAction(index, buttonRequester)
                                        } else {
                                            onDetailsAction(index, buttonRequester)
                                        }
                                    },
                                    interactionSource = primaryInteraction,
                                    shape = ButtonDefaults.shape(primaryShape),
                                    scale = ButtonDefaults.scale(focusedScale = 1f, pressedScale = 0.96f),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .height(44.dp)
                                        .then(
                                            if (drawerFocusRequester != null && index == 0) {
                                                Modifier.focusProperties { left = drawerFocusRequester }
                                            } else Modifier
                                        )
                                        .focusRequester(buttonRequester)
                                        .onFocusChanged { if (it.isFocused) onContentFocused(buttonRequester) }
                                        .then(if (usesMouse) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
                                    colors = if (ApertureTheme.isMaterialTv) {
                                        ButtonDefaults.colors()
                                    } else {
                                        ButtonDefaults.colors(
                                            containerColor = if (primaryHovered) primaryHoverFill else primary,
                                            contentColor = ApertureTheme.colorScheme.onPrimary,
                                            focusedContainerColor = primaryHoverFill,
                                            focusedContentColor = ApertureTheme.colorScheme.onPrimary,
                                            pressedContainerColor = primaryPressFill,
                                            pressedContentColor = ApertureTheme.colorScheme.onPrimary,
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = item.actionLabel,
                                        fontFamily = ApertureBrandFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                if (usesMouse) {
                                    val detailsBg by animateColorAsState(
                                        targetValue = when {
                                            detailsPressed -> ApertureTheme.colorScheme.primary
                                            detailsHovered -> ApertureTheme.colorScheme.surfaceBright
                                            else -> ApertureTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
                                        },
                                        animationSpec = ApertureTheme.motion.brandFastEffects(),
                                        label = "spotlightDetailsBg",
                                    )
                                    val detailsFg by animateColorAsState(
                                        targetValue = if (detailsPressed) {
                                            ApertureTheme.colorScheme.onPrimary
                                        } else {
                                            ApertureTheme.colorScheme.onSurface
                                        },
                                        animationSpec = ApertureTheme.motion.brandFastEffects(),
                                        label = "spotlightDetailsFg",
                                    )
                                    M3Surface(
                                        onClick = { onDetailsAction(index, buttonRequester) },
                                        interactionSource = detailsInteraction,
                                        shape = detailsShape,
                                        color = detailsBg,
                                        contentColor = detailsFg,
                                        modifier = Modifier
                                            .height(44.dp)
                                            .graphicsLayer {
                                                val s = if (detailsPressed) 0.96f else 1f
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .pointerHoverIcon(PointerIcon.Hand),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .padding(horizontal = 20.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "Details",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = ApertureBrandFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = detailsFg,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }

                        if (!slideReady) {
                            SpotlightSkeletonLoadingOverlay(
                                isCard = isCard,
                                backgroundColor = pageBackground,
                                primaryColor = primary,
                            )
                        }
                    }
                }

                // desktop pointer slide controls
                if (usesMouse && items.size > 1) {
                    M3Surface(
                        onClick = { carouselState.moveToPreviousItem(items.size) },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        contentColor = Color.White,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 16.dp)
                            .size(40.dp)
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous featured")
                        }
                    }
                    M3Surface(
                        onClick = { carouselState.moveToNextItem(items.size) },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        contentColor = Color.White,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                            .size(40.dp)
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next featured")
                        }
                    }
                }
            }
        }

        if (isCard) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (usesMouse) 24.dp else 48.dp,
                        end = if (usesMouse) 24.dp else 48.dp,
                        top = if (usesMouse) 10.dp else 20.dp,
                        bottom = 8.dp,
                    )
                    .height(heroHeight),
                shape = cardShape,
                colors = SurfaceDefaults.colors(containerColor = ApertureTheme.colorScheme.surfaceContainerLow),
                border = Border(
                    border = BorderStroke(
                        width = if (visualFocused && !usesMouse) 2.dp else 1.dp,
                        color = cardBorderColor,
                    ),
                    shape = cardShape,
                ),
                glow = Glow.None,
            ) {
                carouselBlock()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .clip(RoundedCornerShape(0.dp))
                    .background(pageBackground)
            ) {
                carouselBlock()
            }
        }
    }
}

/**
 * Immersive featured carousel scrim: melts seamlessly into [backgroundColor] at the bottom
 * and fades gently along the left edge so the navigation rail and content block stay legible
 */
@Composable
private fun ImmersiveCarouselScrim(backgroundColor: Color) {
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.42f to backgroundColor.copy(alpha = 0.14f),
                            0.74f to backgroundColor.copy(alpha = 0.68f),
                            1.0f to backgroundColor,
                        )
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to backgroundColor.copy(alpha = 0.86f),
                            0.36f to backgroundColor.copy(alpha = 0.44f),
                            0.68f to Color.Transparent,
                            1.0f to Color.Transparent,
                        )
                    )
                )
        )
    }
}

/** card featured carousel scrim: dark cinematic bottom + left vignette inside rounded bounds */
@Composable
private fun CardCarouselScrim() {
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.36f to Color.Black.copy(alpha = 0.14f),
                            0.68f to Color.Black.copy(alpha = 0.52f),
                            1.0f to Color.Black.copy(alpha = 0.84f),
                        )
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.66f),
                            0.42f to Color.Black.copy(alpha = 0.28f),
                            0.75f to Color.Transparent,
                            1.0f to Color.Transparent,
                        )
                    )
                )
        )
    }
}

/**
 * subtle M3 Expressive skeleton + centered ContainedLoadingIndicator shown inside Spotlight
 * until the slide's backdrop and clearlogo resolve (or fail)
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SpotlightSkeletonLoadingOverlay(
    isCard: Boolean,
    backgroundColor: Color,
    primaryColor: Color,
) {
    val pulse = rememberInfiniteTransition(label = "spotlightSkeletonPulse")
    val shimmerAlpha by pulse.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "spotlightSkeletonAlpha",
    )
    val baseColor = if (isCard) ApertureTheme.colorScheme.surfaceContainerLow else backgroundColor
    val barColor = ApertureTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        // subtle skeleton placeholders matching the bottom-left content block
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = if (isCard) 32.dp else if (usesMouse) 36.dp else 48.dp,
                    bottom = if (isCard) 28.dp else 32.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .width(140.dp)
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
            Box(
                Modifier
                    .width(280.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(barColor)
            )
            Box(
                Modifier
                    .width(340.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(barColor.copy(alpha = shimmerAlpha * 0.75f))
            )
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .width(148.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = shimmerAlpha + 0.08f))
            )
        }

        // centered M3 Expressive ContainedLoadingIndicator
        ContainedLoadingIndicator(
            containerColor = ApertureTheme.colorScheme.primaryContainer,
            indicatorColor = ApertureTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp),
        )
    }
}
