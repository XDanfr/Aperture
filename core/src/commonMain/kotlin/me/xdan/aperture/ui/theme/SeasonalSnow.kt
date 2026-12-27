package me.xdan.aperture.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * calendar schedule for Seasonal Touches across TV, Desktop, and Mobile
 *
 * - Defaults ON during December (`month1Based == 12`) and OFF from January 1 through November.
 * - A manual toggle in Settings applies for the active period (`"${year}-dec"` or `"${year}-off"`)
 *   and automatically resets at the next boundary (Jan 1 auto-disable, Dec 1 auto-re-enable)
 * - Legacy stored values without a recorded period fall back to the seasonal default so users
 *   upgrading or entering January automatically transition off
 */
object SeasonalSchedule {
    fun currentYearMonth(): Pair<Int, Int> {
        val today = LocalDate.now()
        return today.year to today.monthValue
    }

    fun isSeasonalSeason(year: Int, month1Based: Int): Boolean = month1Based == 12

    fun isSeasonalSeason(): Boolean {
        val (year, month) = currentYearMonth()
        return isSeasonalSeason(year, month)
    }

    fun seasonPeriod(year: Int, month1Based: Int): String =
        if (isSeasonalSeason(year, month1Based)) "$year-dec" else "$year-off"

    fun currentPeriod(): String {
        val (year, month) = currentYearMonth()
        return seasonPeriod(year, month)
    }

    fun resolveSeasonalTouches(
        storedEnabled: Boolean?,
        storedPeriod: String?,
        year: Int,
        month1Based: Int,
    ): Boolean {
        val current = seasonPeriod(year, month1Based)
        return if (storedPeriod == current && storedEnabled != null) {
            storedEnabled
        } else {
            isSeasonalSeason(year, month1Based)
        }
    }

    fun resolveSeasonalTouches(
        storedEnabled: Boolean?,
        storedPeriod: String?,
    ): Boolean {
        val (year, month) = currentYearMonth()
        return resolveSeasonalTouches(storedEnabled, storedPeriod, year, month)
    }
}

/**
 * pure Material 3 color-role palette for Seasonal Touches snowfall and dynamic snow buildup
 * Works uniformly across Android TV (`androidx.tv.material3`), Desktop, and Mobile (`androidx.compose.material3`).
 */
@Stable
data class SeasonalSnowPalette(
    val flakes: List<Color>,
    val capFill: Color,
    val capHighlight: Color,
    val capShade: Color,
) {
    companion object {
        val Empty = SeasonalSnowPalette(
            flakes = listOf(Color.Transparent, Color.Transparent, Color.Transparent, Color.Transparent),
            capFill = Color.Transparent,
            capHighlight = Color.Transparent,
            capShade = Color.Transparent,
        )
    }
}

fun seasonalSnowPalette(
    primary: Color,
    secondary: Color,
    tertiary: Color,
    primaryContainer: Color,
    onSurface: Color,
    background: Color,
    surfaceContainerLowest: Color = background,
): SeasonalSnowPalette {
    val dark = background.luminance() < 0.5f
    return if (dark) {
        SeasonalSnowPalette(
            flakes = listOf(
                lerp(primary, onSurface, 0.60f),
                lerp(secondary, onSurface, 0.56f),
                lerp(tertiary, onSurface, 0.58f),
                lerp(primaryContainer, onSurface, 0.72f),
            ),
            capFill = lerp(primaryContainer, onSurface, 0.70f),
            capHighlight = lerp(primary, onSurface, 0.90f),
            capShade = primary.copy(alpha = 0.30f),
        )
    } else {
        SeasonalSnowPalette(
            flakes = listOf(
                lerp(primary, surfaceContainerLowest, 0.24f),
                lerp(secondary, surfaceContainerLowest, 0.20f),
                lerp(tertiary, surfaceContainerLowest, 0.24f),
                lerp(primaryContainer, primary, 0.35f),
            ),
            capFill = lerp(primaryContainer, surfaceContainerLowest, 0.64f),
            capHighlight = surfaceContainerLowest,
            capShade = primary.copy(alpha = 0.25f),
        )
    }
}

private const val SURFACE_BINS = 20
private const val MAX_SHED_PARTICLES = 140
private const val MAX_SINK_PUFFS = 56

internal class SnowSurface(
    val id: Int,
    var insetPx: Float,
    var maxDepthPx: Float,
    var catchChance: Float,
    val seed: Int,
    var topOffsetPx: Float = 0f,
    var alpha: Float = 1f,
) {
    var leftPx: Float = 0f
    var topPx: Float = 0f
    var rightPx: Float = 0f
    var bottomPx: Float = 0f
    var clipLeftPx: Float = 0f
    var clipRightPx: Float = 0f
    var rootWidthPx: Float = 0f
    var rootHeightPx: Float = 0f
    var visible: Boolean = false
    var positionedOnce: Boolean = false
    @Volatile var boundsDirty: Boolean = true
    @Volatile var coords: LayoutCoordinates? = null
    val bins = FloatArray(SURFACE_BINS)
    val targetBins = FloatArray(SURFACE_BINS)
    var totalMass: Float = 0f

    val usableLeft: Float get() = leftPx + min(insetPx, (rightPx - leftPx) * 0.20f)
    val usableRight: Float get() = rightPx - min(insetPx, (rightPx - leftPx) * 0.20f)
    val usableWidth: Float get() = usableRight - usableLeft

    fun recalcMass() {
        var sum = 0f
        for (i in 0 until SURFACE_BINS) sum += max(bins[i], targetBins[i])
        totalMass = sum
    }

    fun seedStaticMounds() {
        val rng = Random(seed * 97 + 13)
        for (i in 0 until SURFACE_BINS) {
            val edgeTaper = sin(((i + 0.5f) / SURFACE_BINS) * PI).toFloat()
            val bump = 0.35f + 0.65f * sin(i * 0.9f + seed).let { it * it }
            val v = maxDepthPx * 0.52f * edgeTaper * bump * (0.75f + rng.nextFloat() * 0.35f)
            bins[i] = v
            targetBins[i] = v
        }
        recalcMass()
    }
}

/**
 * shared physics coordinator for dynamic M3 Expressive snow across TV, Desktop, and Mobile:
 * - Real flake-to-surface collision & per-column bumpy heightfield accumulation (starts empty!)
 * - Flake sinking animation on impact
 * - Dynamic overflow/avalanche when drifts grow too heavy
 * - Scroll-induced snow shedding when surfaces move rapidly
 * - Tap-to-shake snow bursts off interactive buttons, logos, and settings boxes
 */
@Stable
class SeasonalSnowState(
    val enabled: Boolean,
    val reducedMotion: Boolean,
    initialPalette: SeasonalSnowPalette,
) {
    private val lock = Any()
    private val surfaceList = mutableListOf<SnowSurface>()
    private var nextSurfaceId = 1

    @Volatile internal var overlayOriginX: Float = 0f
    @Volatile internal var overlayOriginY: Float = 0f

    var palette: SeasonalSnowPalette by mutableStateOf(initialPalette)
        internal set

    internal val shedActive = BooleanArray(MAX_SHED_PARTICLES)
    internal val shedX = FloatArray(MAX_SHED_PARTICLES)
    internal val shedY = FloatArray(MAX_SHED_PARTICLES)
    internal val shedVx = FloatArray(MAX_SHED_PARTICLES)
    internal val shedVy = FloatArray(MAX_SHED_PARTICLES)
    internal val shedRadius = FloatArray(MAX_SHED_PARTICLES)
    internal val shedAlpha = FloatArray(MAX_SHED_PARTICLES)
    internal val shedColorSlot = IntArray(MAX_SHED_PARTICLES)
    internal val shedIgnoreSurfaceId = IntArray(MAX_SHED_PARTICLES)
    private var shedCursor = 0

    internal val sinkActive = BooleanArray(MAX_SINK_PUFFS)
    internal val sinkSurface = arrayOfNulls<SnowSurface>(MAX_SINK_PUFFS)
    internal val sinkRelX = FloatArray(MAX_SINK_PUFFS)
    internal val sinkStartOffsetY = FloatArray(MAX_SINK_PUFFS)
    internal val sinkRadius = FloatArray(MAX_SINK_PUFFS)
    internal val sinkAge = FloatArray(MAX_SINK_PUFFS)
    internal val sinkColorSlot = IntArray(MAX_SINK_PUFFS)
    private var sinkCursor = 0

    private val rng = Random(20261225)
    private var relaxCounter = 0

    internal fun registerSurface(
        insetPx: Float,
        maxDepthPx: Float,
        catchChance: Float,
        seed: Int,
        topOffsetPx: Float = 0f,
        alpha: Float = 1f,
    ): SnowSurface {
        val surface = SnowSurface(nextSurfaceId++, insetPx, maxDepthPx, catchChance, seed, topOffsetPx, alpha)
        if (reducedMotion) surface.seedStaticMounds()
        synchronized(lock) { surfaceList.add(surface) }
        return surface
    }

    internal fun unregisterSurface(surface: SnowSurface) {
        surface.coords = null
        synchronized(lock) { surfaceList.remove(surface) }
    }

    private val refreshSnapshotBuf = ArrayList<SnowSurface>(48)

    /** refreshes live bounds from attached LayoutCoordinates so graphicsLayer scales, translations & scrolls never misalign snow. */
    internal fun refreshLiveBounds(density: Float, triggerScrollShed: Boolean = true) {
        val ox = overlayOriginX
        val oy = overlayOriginY
        snapshotSurfaces(refreshSnapshotBuf)
        for (i in 0 until refreshSnapshotBuf.size) {
            val s = refreshSnapshotBuf[i]
            if (!s.boundsDirty) continue
            s.boundsDirty = false
            val c = s.coords ?: continue
            if (!c.isAttached || s.alpha <= 0.02f) {
                updateBounds(s, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, visible = false, density = density, triggerScrollShed = false)
                continue
            }
            runCatching {
                val visibleRect = c.boundsInRoot()
                val size = c.size
                val tl = c.localToRoot(Offset.Zero)
                val br = c.localToRoot(Offset(size.width.toFloat(), size.height.toFloat()))
                val rawLeft = min(tl.x, br.x)
                val rawRight = max(tl.x, br.x)
                val rawTop = min(tl.y, br.y)
                val rawBottom = max(tl.y, br.y)
                val root = c.findRootCoordinates()
                val localTop = rawTop - oy + s.topOffsetPx
                val topExposed = visibleRect.width >= 20f * density &&
                    visibleRect.height >= 12f * density &&
                    rawTop >= visibleRect.top - 4f * density &&
                    localTop >= 4f * density
                updateBounds(
                    surface = s,
                    left = rawLeft - ox,
                    top = localTop,
                    right = rawRight - ox,
                    bottom = rawBottom - oy,
                    clipLeft = visibleRect.left - ox,
                    clipRight = visibleRect.right - ox,
                    rootW = root.size.width.toFloat(),
                    rootH = root.size.height.toFloat(),
                    visible = topExposed,
                    density = density,
                    triggerScrollShed = triggerScrollShed,
                )
            }.onFailure {
                updateBounds(s, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, visible = false, density = density, triggerScrollShed = false)
            }
        }
    }

    internal fun updateBounds(
        surface: SnowSurface,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        clipLeft: Float,
        clipRight: Float,
        rootW: Float,
        rootH: Float,
        visible: Boolean,
        density: Float,
        triggerScrollShed: Boolean = true,
    ) {
        synchronized(lock) {
            val wasPositioned = surface.positionedOnce
            val prevLeft = surface.leftPx
            val prevTop = surface.topPx
            val prevW = surface.rightPx - surface.leftPx
            val prevH = surface.bottomPx - surface.topPx
            surface.leftPx = left
            surface.topPx = top
            surface.rightPx = right
            surface.bottomPx = bottom
            surface.clipLeftPx = clipLeft
            surface.clipRightPx = clipRight
            surface.rootWidthPx = rootW
            surface.rootHeightPx = rootH
            surface.visible = visible
            surface.positionedOnce = true

            val sizeChanged = abs((right - left) - prevW) > 1.5f * density || abs((bottom - top) - prevH) > 1.5f * density
            if (triggerScrollShed && wasPositioned && visible && !reducedMotion && !sizeChanged && surface.totalMass > 4f * density) {
                val dx = left - prevLeft
                val dy = top - prevTop
                val moveDist = hypot(dx, dy)
                val threshold = 8.5f * density
                if (moveDist > threshold && moveDist < 420f * density) {
                    val strength = ((moveDist - threshold) / (68f * density)).coerceIn(0.04f, 0.28f)
                    shedFromSurfaceLocked(
                        surface = surface,
                        strength = strength,
                        density = density,
                        baseVx = (dx * 1.8f).coerceIn(-75f * density, 75f * density),
                        baseVy = (dy * 1.2f - 14f * density).coerceIn(-90f * density, 100f * density),
                        maxParticles = 3,
                    )
                }
            }
        }
    }

    internal fun shakeSurface(surface: SnowSurface, density: Float, strength: Float = 0.48f) {
        if (!enabled || reducedMotion) return
        synchronized(lock) {
            if (surface.totalMass <= 1.2f * density) return
            shedFromSurfaceLocked(
                surface = surface,
                strength = strength,
                density = density,
                baseVx = 0f,
                baseVy = -58f * density,
                maxParticles = 8,
            )
        }
    }

    internal fun snapshotSurfaces(out: MutableList<SnowSurface>) {
        out.clear()
        synchronized(lock) {
            for (i in surfaceList.indices) out.add(surfaceList[i])
        }
    }

    internal fun tryLandFlake(
        cx: Float,
        prevY: Float,
        curY: Float,
        radiusPx: Float,
        colorSlot: Int,
        canvasW: Float,
        canvasH: Float,
        density: Float,
    ): Boolean {
        synchronized(lock) {
            val count = surfaceList.size
            for (i in 0 until count) {
                val s = surfaceList[i]
                if (!s.visible) continue
                val uLeft = s.usableLeft
                val uRight = s.usableRight
                if (cx < uLeft || cx > uRight || uRight - uLeft < 18f * density) continue

                val frac = ((cx - uLeft) / (uRight - uLeft)).coerceIn(0f, 0.999f)
                val bin = (frac * SURFACE_BINS).toInt().coerceIn(0, SURFACE_BINS - 1)
                val moundTopY = s.topPx - s.bins[bin]

                if (prevY <= moundTopY + 5f * density && curY >= moundTopY - 1.5f * density) {
                    if (rng.nextFloat() > s.catchChance) continue
                    depositLocked(s, bin, radiusPx * 0.36f, density)
                    spawnSinkPuffLocked(s, cx - s.leftPx, moundTopY - s.topPx, radiusPx, colorSlot)
                    return true
                }
            }
            return false
        }
    }

    internal fun stepPhysics(dtSec: Float, canvasW: Float, canvasH: Float, density: Float) {
        synchronized(lock) {
            for (i in 0 until MAX_SINK_PUFFS) {
                if (!sinkActive[i]) continue
                sinkAge[i] += dtSec
                if (sinkAge[i] >= 0.24f) {
                    sinkActive[i] = false
                    sinkSurface[i] = null
                }
            }

            val riseAlpha = (dtSec * 3.4f).coerceIn(0f, 1f)
            val fallAlpha = (dtSec * 9.5f).coerceIn(0f, 1f)
            for (si in surfaceList.indices) {
                val s = surfaceList[si]
                if (s.totalMass <= 0.01f) continue
                val bins = s.bins
                val targets = s.targetBins
                for (b in 0 until SURFACE_BINS) {
                    val diff = targets[b] - bins[b]
                    if (abs(diff) > 0.01f) {
                        bins[b] += diff * (if (diff > 0f) riseAlpha else fallAlpha)
                    } else {
                        bins[b] = targets[b]
                    }
                }
            }

            val gravity = 310f * density
            for (i in 0 until MAX_SHED_PARTICLES) {
                if (!shedActive[i]) continue
                val prevY = shedY[i]
                shedVy[i] += gravity * dtSec
                shedVx[i] *= (1f - 1.3f * dtSec).coerceAtLeast(0.75f)
                shedX[i] += shedVx[i] * dtSec
                shedY[i] += shedVy[i] * dtSec
                shedAlpha[i] -= 0.22f * dtSec

                if (shedY[i] > canvasH + 24f || shedX[i] < -24f || shedX[i] > canvasW + 24f || shedAlpha[i] <= 0.04f) {
                    shedActive[i] = false
                    continue
                }

                if (shedVy[i] > 0f) {
                    val ignoreId = shedIgnoreSurfaceId[i]
                    for (si in surfaceList.indices) {
                        val s = surfaceList[si]
                        if (!s.visible || s.id == ignoreId) continue
                        val uLeft = s.usableLeft
                        val uRight = s.usableRight
                        if (shedX[i] < uLeft || shedX[i] > uRight) continue
                        val frac = ((shedX[i] - uLeft) / (uRight - uLeft)).coerceIn(0f, 0.999f)
                        val bin = (frac * SURFACE_BINS).toInt().coerceIn(0, SURFACE_BINS - 1)
                        val moundTopY = s.topPx - s.bins[bin]
                        if (prevY <= moundTopY + 6f * density && shedY[i] >= moundTopY) {
                            depositLocked(s, bin, shedRadius[i] * 0.42f, density)
                            shedActive[i] = false
                            break
                        }
                    }
                }
            }

            relaxCounter++
            if (relaxCounter >= 3) {
                relaxCounter = 0
                val maxSlope = 1.9f * density
                for (si in surfaceList.indices) {
                    val s = surfaceList[si]
                    if (!s.visible || s.totalMass <= 0.5f) continue
                    val bins = s.targetBins
                    var changed = false

                    for (b in 0 until SURFACE_BINS - 1) {
                        val diff = bins[b] - bins[b + 1]
                        if (diff > maxSlope) {
                            val transfer = (diff - maxSlope) * 0.22f
                            bins[b] -= transfer
                            bins[b + 1] += transfer
                            changed = true
                        } else if (diff < -maxSlope) {
                            val transfer = (-diff - maxSlope) * 0.22f
                            bins[b + 1] -= transfer
                            bins[b] += transfer
                            changed = true
                        }
                    }

                    val uLeft = s.usableLeft
                    val uWidth = s.usableWidth
                    if (uWidth > 16f * density) {
                        for (b in 0 until SURFACE_BINS) {
                            val isEdge = b == 0 || b == SURFACE_BINS - 1
                            val cap = if (isEdge) s.maxDepthPx * 0.72f else s.maxDepthPx
                            if (bins[b] > cap) {
                                val drop = bins[b] * (0.36f + rng.nextFloat() * 0.14f)
                                bins[b] = max(0f, bins[b] - drop)
                                if (b > 0) bins[b - 1] *= 0.88f
                                if (b < SURFACE_BINS - 1) bins[b + 1] *= 0.88f
                                changed = true
                                val px = uLeft + ((b + 0.5f) / SURFACE_BINS) * uWidth
                                val py = s.topPx - s.bins[b]
                                val dirOut = when {
                                    b == 0 -> -1f
                                    b == SURFACE_BINS - 1 -> 1f
                                    else -> if (rng.nextBoolean()) 1f else -1f
                                }
                                val clumps = 1 + rng.nextInt(2)
                                repeat(clumps) {
                                    spawnShedParticleLocked(
                                        x = px + (rng.nextFloat() - 0.5f) * 5f * density,
                                        y = py,
                                        vx = dirOut * (14f + rng.nextFloat() * 26f) * density,
                                        vy = (-10f + rng.nextFloat() * 18f) * density,
                                        radius = (1.2f + rng.nextFloat() * 1.2f) * density,
                                        ignoreSurfaceId = s.id,
                                    )
                                }
                            }
                        }
                    }

                    if (changed) s.recalcMass()
                }
            }
        }
    }

    private fun depositLocked(s: SnowSurface, bin: Int, massPx: Float, density: Float) {
        val bins = s.targetBins
        bins[bin] += massPx * 0.58f
        if (bin > 0) bins[bin - 1] += massPx * 0.24f
        if (bin < SURFACE_BINS - 1) bins[bin + 1] += massPx * 0.24f
        if (bin > 1) bins[bin - 2] += massPx * 0.08f
        if (bin < SURFACE_BINS - 2) bins[bin + 2] += massPx * 0.08f
        val hardCap = s.maxDepthPx * 1.22f + 0.8f * density
        for (k in max(0, bin - 2)..min(SURFACE_BINS - 1, bin + 2)) {
            if (bins[k] > hardCap) bins[k] = hardCap
        }
        s.recalcMass()
    }

    private fun shedFromSurfaceLocked(
        surface: SnowSurface,
        strength: Float,
        density: Float,
        baseVx: Float,
        baseVy: Float,
        maxParticles: Int,
    ) {
        val uLeft = surface.usableLeft
        val uWidth = surface.usableWidth
        if (uWidth <= 12f * density) return
        var spawned = 0
        for (b in 0 until SURFACE_BINS) {
            val h = surface.targetBins[b]
            if (h < 0.6f * density) continue
            val localFactor = (strength * (0.65f + rng.nextFloat() * 0.7f)).coerceIn(0.08f, 0.78f)
            val removed = h * localFactor
            surface.targetBins[b] = max(0f, h - removed)
            if (spawned < maxParticles && removed > 0.45f * density && (rng.nextFloat() < 0.60f || spawned < 2)) {
                val px = uLeft + ((b + 0.5f) / SURFACE_BINS) * uWidth
                val py = surface.topPx - surface.bins[b]
                spawnShedParticleLocked(
                    x = px + (rng.nextFloat() - 0.5f) * 4f * density,
                    y = py - 0.8f * density,
                    vx = baseVx + (rng.nextFloat() - 0.5f) * 85f * density,
                    vy = baseVy + (rng.nextFloat() - 0.5f) * 40f * density,
                    radius = (1.1f + min(1.4f, removed / density * 0.55f)) * density,
                    ignoreSurfaceId = surface.id,
                )
                spawned++
            }
        }
        surface.recalcMass()
    }

    private fun spawnShedParticleLocked(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        radius: Float,
        ignoreSurfaceId: Int,
    ) {
        val idx = shedCursor
        shedCursor = (shedCursor + 1) % MAX_SHED_PARTICLES
        shedActive[idx] = true
        shedX[idx] = x
        shedY[idx] = y
        shedVx[idx] = vx
        shedVy[idx] = vy
        shedRadius[idx] = radius
        shedAlpha[idx] = 0.92f
        shedColorSlot[idx] = idx % 4
        shedIgnoreSurfaceId[idx] = ignoreSurfaceId
    }

    private fun spawnSinkPuffLocked(
        surface: SnowSurface,
        relX: Float,
        offsetY: Float,
        radius: Float,
        colorSlot: Int,
    ) {
        val idx = sinkCursor
        sinkCursor = (sinkCursor + 1) % MAX_SINK_PUFFS
        sinkActive[idx] = true
        sinkSurface[idx] = surface
        sinkRelX[idx] = relX
        sinkStartOffsetY[idx] = offsetY
        sinkRadius[idx] = radius
        sinkAge[idx] = 0f
        sinkColorSlot[idx] = colorSlot
    }

    companion object {
        val Disabled = SeasonalSnowState(
            enabled = false,
            reducedMotion = false,
            initialPalette = SeasonalSnowPalette.Empty,
        )
    }
}

val LocalSeasonalSnowState = compositionLocalOf { SeasonalSnowState.Disabled }

@Composable
fun ProvideSeasonalSnow(
    enabled: Boolean,
    palette: SeasonalSnowPalette,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val inspection = LocalInspectionMode.current
    val effectiveReduced = reducedMotion || inspection
    val state = remember(enabled, effectiveReduced) {
        if (!enabled) SeasonalSnowState.Disabled
        else SeasonalSnowState(
            enabled = true,
            reducedMotion = effectiveReduced,
            initialPalette = palette,
        )
    }
    SideEffect {
        if (state.enabled) {
            state.palette = palette
        }
    }
    CompositionLocalProvider(LocalSeasonalSnowState provides state, content = content)
}

private class ApertureFlakeField(val count: Int, seed: Int = 20261225) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val depth = FloatArray(count)
    val radiusDp = FloatArray(count)
    val speedFrac = FloatArray(count)
    val phase = FloatArray(count)
    val swayAmpDp = FloatArray(count)
    val swayFreq = FloatArray(count)
    val rotation = FloatArray(count)
    val rotSpeed = FloatArray(count)
    val alpha = FloatArray(count)
    val colorSlot = IntArray(count)
    val kind = IntArray(count)

    init {
        val rng = Random(seed)
        for (i in 0 until count) {
            val z = rng.nextFloat()
            depth[i] = z
            x[i] = rng.nextFloat()
            y[i] = rng.nextFloat()
            radiusDp[i] = 1.0f + z * 1.85f
            speedFrac[i] = 0.020f + z * 0.036f
            phase[i] = rng.nextFloat() * (2f * PI.toFloat())
            swayAmpDp[i] = 4f + z * 10f
            swayFreq[i] = 0.45f + rng.nextFloat() * 0.70f
            rotation[i] = rng.nextFloat() * (2f * PI.toFloat())
            rotSpeed[i] = (rng.nextFloat() - 0.5f) * (0.6f + z * 0.9f)
            alpha[i] = 0.24f + z * 0.46f
            colorSlot[i] = i % 4
            kind[i] = when {
                z > 0.76f && i % 4 == 0 -> 2
                z > 0.42f && i % 3 == 0 -> 1
                else -> 0
            }
        }
    }

    fun step(
        dtSec: Float,
        timeSec: Float,
        canvasW: Float,
        canvasH: Float,
        density: Float,
        state: SeasonalSnowState,
    ) {
        val gust = sin(timeSec * 0.22f) * 0.009f
        val canCollide = canvasW > 0f && canvasH > 0f
        for (i in 0 until count) {
            val z = depth[i]
            val prevY = y[i] * canvasH
            y[i] += speedFrac[i] * dtSec
            x[i] += gust * (0.35f + z * 0.65f) * dtSec
            rotation[i] += rotSpeed[i] * dtSec

            if (canCollide && z >= 0.24f) {
                val swayPx = sin(timeSec * swayFreq[i] + phase[i]) * swayAmpDp[i] * density
                val cx = x[i] * canvasW + swayPx
                val curY = y[i] * canvasH
                if (state.tryLandFlake(cx, prevY, curY, radiusDp[i] * density, colorSlot[i], canvasW, canvasH, density)) {
                    y[i] = -0.02f - (i % 7) * 0.015f
                    x[i] = (x[i] + 0.371f * (i + 1) + timeSec * 0.07f) % 1f
                    if (x[i] < 0f) x[i] += 1f
                    continue
                }
            }

            if (y[i] > 1.04f) {
                y[i] -= 1.08f
                x[i] = (x[i] + 0.371f * (i + 1)) % 1f
                if (x[i] < 0f) x[i] += 1f
            }
            if (x[i] < -0.04f) x[i] += 1.08f
            else if (x[i] > 1.04f) x[i] -= 1.08f
        }
    }
}

/**
 * wraps a separate-window popup, Dialog, or ModalBottomSheet with its own local seasonal snow
 * overlay so snow falls and settles inside the popup whenever the parent snow state is enabled
 * automatically becomes a zero-overhead Box when disabled (e.g. during playback or when off).
 */
@Composable
fun SeasonalSnowPopupHost(
    modifier: Modifier = Modifier,
    flakeCount: Int = 24,
    content: @Composable BoxScope.() -> Unit,
) {
    val parent = LocalSeasonalSnowState.current
    if (!parent.enabled) {
        Box(modifier = modifier, content = content)
        return
    }
    ProvideSeasonalSnow(
        enabled = true,
        palette = parent.palette,
        reducedMotion = parent.reducedMotion,
    ) {
        Box(modifier = modifier) {
            content()
            SeasonalSnowOverlay(
                modifier = Modifier.matchParentSize(),
                flakeCount = flakeCount,
            )
        }
    }
}

/**
 * Full-screen, non-focusable, non-interactive Material 3 Expressive snowfall + dynamic snow accumulation overlay.
 *
 * mount only while browsing (never while the video player is active). Removing this composable
 * cancels its frame loop immediately with zero residual CPU/GPU overhead
 */
@Composable
fun SeasonalSnowOverlay(
    modifier: Modifier = Modifier.fillMaxSize(),
    flakeCount: Int = 24,
) {
    val state = LocalSeasonalSnowState.current
    if (!state.enabled) return

    val field = remember(flakeCount) { ApertureFlakeField(flakeCount) }
    val density = LocalDensity.current.density
    var frameTick by remember { mutableLongStateOf(0L) }
    val dims = remember { FloatArray(2) }
    val elapsed = remember { FloatArray(1) }
    val surfaceBuf = remember { ArrayList<SnowSurface>(48) }
    val fillPath = remember { Path() }
    val crestPath = remember { Path() }

    if (!state.reducedMotion) {
        LaunchedEffect(state, field, density) {
            var lastStepNanos = withFrameNanos { it }
            while (true) {
                val nowNanos = withFrameNanos { it }
                val elapsedNanos = nowNanos - lastStepNanos
                if (elapsedNanos < 32_000_000L) continue
                val dt = (elapsedNanos / 1_000_000_000f).coerceIn(0f, 0.06f)
                lastStepNanos = nowNanos
                elapsed[0] += dt
                val w = dims[0]
                val h = dims[1]
                field.step(dt, elapsed[0], w, h, density, state)
                if (w > 0f && h > 0f) {
                    state.stepPhysics(dt, w, h, density)
                }
                frameTick = nowNanos
            }
        }
    }

    val alphaScale = if (state.reducedMotion) 0.58f else 1f

    Canvas(
        modifier
            .focusProperties { canFocus = false }
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    val p = coords.positionInRoot()
                    state.overlayOriginX = p.x
                    state.overlayOriginY = p.y
                }
            },
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick
        val w = size.width
        val h = size.height
        dims[0] = w
        dims[1] = h
        if (w <= 0f || h <= 0f) return@Canvas

        val palette = state.palette
        val t = elapsed[0]

        // refresh live coordinates once per frame in the draw phase (post-layout & post-scroll/graphicsLayer)
        // so snow caps lock to scrolling carousels, parallax headers, and scaled cards with zero 1-frame lag.
        state.refreshLiveBounds(density, triggerScrollShed = true)

        for (i in 0 until field.count) {
            if (field.depth[i] >= 0.45f) continue
            drawFlake(field, i, w, h, t, density, palette, alphaScale)
        }

        state.snapshotSurfaces(surfaceBuf)
        for (si in 0 until surfaceBuf.size) {
            val s = surfaceBuf[si]
            if (!s.visible || s.totalMass <= 0.4f || s.alpha <= 0.02f) continue
            val cLeft = s.clipLeftPx.coerceIn(0f, w)
            val cRight = s.clipRightPx.coerceIn(0f, w)
            if (cRight - cLeft < 8f) continue
            if (cLeft > s.usableLeft + 0.5f || cRight < s.usableRight - 0.5f) {
                clipRect(left = cLeft, top = 0f, right = cRight, bottom = h) {
                    drawBumpySurfaceSnow(s, density, palette, fillPath, crestPath)
                }
            } else {
                drawBumpySurfaceSnow(s, density, palette, fillPath, crestPath)
            }
        }

        for (i in 0 until MAX_SINK_PUFFS) {
            if (!state.sinkActive[i]) continue
            val s = state.sinkSurface[i] ?: continue
            if (!s.visible || s.alpha <= 0.02f) continue
            val p = (state.sinkAge[i] / 0.24f).coerceIn(0f, 1f)
            val cx = s.leftPx + state.sinkRelX[i]
            val cy = s.topPx + state.sinkStartOffsetY[i] + p * 3.2f * density
            val r = state.sinkRadius[i] * (1f - p * 0.52f)
            val color = palette.flakes[state.sinkColorSlot[i]].copy(alpha = (1f - p) * 0.85f * s.alpha)
            drawCircle(color = color, radius = r, center = Offset(cx, cy))
        }

        for (i in 0 until MAX_SHED_PARTICLES) {
            if (!state.shedActive[i]) continue
            val a = state.shedAlpha[i].coerceIn(0f, 1f)
            val color = lerp(palette.capFill, palette.flakes[state.shedColorSlot[i]], 0.35f).copy(alpha = a)
            drawCircle(color = color, radius = state.shedRadius[i], center = Offset(state.shedX[i], state.shedY[i]))
        }

        for (i in 0 until field.count) {
            if (field.depth[i] < 0.45f) continue
            drawFlake(field, i, w, h, t, density, palette, alphaScale)
        }
    }
}

private fun DrawScope.drawFlake(
    field: ApertureFlakeField,
    i: Int,
    w: Float,
    h: Float,
    t: Float,
    density: Float,
    palette: SeasonalSnowPalette,
    alphaScale: Float,
) {
    val swayPx = sin(t * field.swayFreq[i] + field.phase[i]) * field.swayAmpDp[i] * density
    val cx = field.x[i] * w + swayPx
    val cy = field.y[i] * h
    val r = field.radiusDp[i] * density
    if (cx < -r * 2f || cx > w + r * 2f || cy < -r * 2f || cy > h + r * 2f) return

    val baseColor = palette.flakes[field.colorSlot[i]]
    val a = (field.alpha[i] * alphaScale).coerceIn(0f, 1f)
    val color = baseColor.copy(alpha = a)
    if (field.depth[i] < 0.45f || field.kind[i] == 0) {
        drawCircle(color = color, radius = r, center = Offset(cx, cy))
    } else if (field.kind[i] == 1) {
        drawCloverFlake(cx, cy, r * 1.15f, field.rotation[i], color)
    } else {
        drawCrystalFlake(cx, cy, r * 1.3f, field.rotation[i], color)
    }
}

private fun DrawScope.drawBumpySurfaceSnow(
    s: SnowSurface,
    density: Float,
    palette: SeasonalSnowPalette,
    fillPath: Path,
    crestPath: Path,
) {
    val uLeft = s.usableLeft
    val uWidth = s.usableWidth
    if (uWidth < 14f * density) return

    val binW = uWidth / SURFACE_BINS
    val bins = s.bins
    val minDraw = 0.35f * density
    val maxDrape = 2.1f * density
    val baseEdgeY = s.topPx + 0.5f * density

    var b = 0
    while (b < SURFACE_BINS) {
        while (b < SURFACE_BINS && bins[b] < minDraw) b++
        if (b >= SURFACE_BINS) break
        val start = b
        while (b < SURFACE_BINS && bins[b] >= minDraw) b++
        val end = b - 1

        val segLeftX = (uLeft + start * binW - binW * 0.25f).coerceAtLeast(uLeft)
        val segRightX = (uLeft + (end + 1) * binW + binW * 0.25f).coerceAtMost(uLeft + uWidth)

        fillPath.reset()
        crestPath.reset()

        fillPath.moveTo(segLeftX, baseEdgeY)
        crestPath.moveTo(segLeftX + binW * 0.15f, baseEdgeY - 0.3f)

        var prevX = segLeftX
        var prevY = baseEdgeY
        var maxSegH = 0f

        for (i in start..end) {
            val h = bins[i]
            if (h > maxSegH) maxSegH = h
            val bump = 0.88f + 0.24f * sin(i * 2.15f + s.seed * 0.7f)
            val px = uLeft + (i + 0.5f) * binW
            val py = s.topPx - h * bump
            val midX = (prevX + px) * 0.5f
            val midY = (prevY + py) * 0.5f
            fillPath.quadraticTo(prevX, prevY, midX, midY)
            if (i == start) {
                crestPath.moveTo(midX, midY)
            } else {
                crestPath.quadraticTo(prevX, prevY, midX, midY)
            }
            prevX = px
            prevY = py
        }
        fillPath.quadraticTo(prevX, prevY, segRightX, baseEdgeY)
        crestPath.quadraticTo(prevX, prevY, (prevX + segRightX) * 0.5f, (prevY + baseEdgeY) * 0.5f)

        var backX = segRightX
        var backY = baseEdgeY
        for (i in end downTo start) {
            val drape = min(maxDrape, bins[i] * 0.44f) * (0.78f + 0.30f * cos(i * 1.9f + s.seed))
            val px = uLeft + (i + 0.5f) * binW
            val py = s.topPx + drape
            val midX = (backX + px) * 0.5f
            val midY = (backY + py) * 0.5f
            fillPath.quadraticTo(backX, backY, midX, midY)
            backX = px
            backY = py
        }
        fillPath.quadraticTo(backX, backY, segLeftX, baseEdgeY)
        fillPath.close()

        val densityAlpha = (maxSegH / (2.4f * density)).coerceIn(0.35f, 1f) * s.alpha.coerceIn(0f, 1f)

        drawPath(fillPath, color = palette.capFill.copy(alpha = 0.94f * densityAlpha))

        drawPath(
            path = crestPath,
            color = palette.capHighlight.copy(alpha = 0.68f * densityAlpha),
            style = Stroke(width = (1.2f * density * densityAlpha).coerceAtLeast(0.75f), cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawCloverFlake(cx: Float, cy: Float, radius: Float, angleRad: Float, color: Color) {
    val petalOffset = radius * 0.44f
    val petalRadius = radius * 0.52f
    val c = cos(angleRad)
    val s = sin(angleRad)
    drawCircle(color, petalRadius, Offset(cx + c * petalOffset, cy + s * petalOffset))
    drawCircle(color, petalRadius, Offset(cx - c * petalOffset, cy - s * petalOffset))
    drawCircle(color, petalRadius, Offset(cx - s * petalOffset, cy + c * petalOffset))
    drawCircle(color, petalRadius, Offset(cx + s * petalOffset, cy - c * petalOffset))
}

private fun DrawScope.drawCrystalFlake(cx: Float, cy: Float, radius: Float, angleRad: Float, color: Color) {
    val strokeWidth = (radius * 0.34f).coerceAtLeast(1.4f)
    for (arm in 0 until 3) {
        val a = angleRad + arm * (PI.toFloat() / 3f)
        val dx = cos(a) * radius
        val dy = sin(a) * radius
        drawLine(
            color = color,
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx + dx, cy + dy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(color = color, radius = strokeWidth * 0.72f, center = Offset(cx, cy))
}

/**
 * registers this UI element as a live physical snow-catching surface
 *
 * When [LocalSeasonalSnowState] is disabled (e.g. inside the video player or when "Seasonal Touches"
 * is off), returns immediately with zero modifier, layout, or draw overhead
 */
@Composable
fun Modifier.seasonalSnowCap(
    cornerInset: Dp = 14.dp,
    maxHeight: Dp = 4.2.dp,
    shedVersion: Int = 0,
    seedBias: Int = 0,
    catchChance: Float = 0.52f,
    topOffset: Dp = 0.dp,
    alpha: Float = 1f,
): Modifier {
    val state = LocalSeasonalSnowState.current
    if (!state.enabled) return this

    val density = LocalDensity.current.density
    val insetPx = cornerInset.value * density
    val maxDepthPx = maxHeight.value * density
    val topOffsetPx = topOffset.value * density
    val surface = remember(state, seedBias) {
        state.registerSurface(insetPx, maxDepthPx, catchChance, seedBias, topOffsetPx, alpha)
    }

    SideEffect {
        surface.alpha = alpha
    }

    DisposableEffect(state, surface) {
        onDispose { state.unregisterSurface(surface) }
    }

    var lastHandledShed by remember(state, surface) { mutableIntStateOf(shedVersion) }
    LaunchedEffect(state, surface, shedVersion) {
        if (shedVersion != lastHandledShed) {
            lastHandledShed = shedVersion
            state.shakeSurface(surface, density, strength = 0.55f)
        }
    }

    return this.onGloballyPositioned { coords ->
        surface.coords = if (coords.isAttached) coords else null
        surface.insetPx = insetPx
        surface.maxDepthPx = maxDepthPx
        surface.catchChance = catchChance
        surface.topOffsetPx = topOffsetPx
        surface.alpha = alpha
        surface.boundsDirty = true
        if (!coords.isAttached || alpha <= 0.02f) {
            state.updateBounds(surface, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, visible = false, density = density, triggerScrollShed = false)
        }
    }
}
