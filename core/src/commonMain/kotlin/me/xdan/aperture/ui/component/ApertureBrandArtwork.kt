package me.xdan.aperture.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ApertureBrandPose(
    /** 0=circle, 1=soft square, 2=six-sided cookie */
    val seedShape: Float = 0f,
    val assembly: Float = 1f,
    val rotation: Float = 0f,
    val scale: Float = 1f,
    val overlapAlpha: Float = 1f,
    val playScale: Float = 1f,
    val playAlpha: Float = 1f
)

/**
 * Reusable path pool for [ApertureBrandArtwork] so animating blades and intersections
 * never allocate [Path] instances per frame :/
 */
private class BrandArtworkPathCache {
    val settledBlades: Array<Path> = Array(6) { index ->
        Path().also { fillBrandMorphPath(it, 0f, 1f, index * 60f) }
    }
    val settledOverlaps: Array<Path> = Array(6) { index ->
        Path().apply { op(settledBlades[index], settledBlades[(index + 1) % 6], PathOperation.Intersect) }
    }
    val playPath: Path = brandPlayPath()

    // scratch paths reused during animated assembly/seed morphs (zero per-frame Path allocation)
    val seedPath: Path = Path()
    val morphBlades: Array<Path> = Array(6) { Path() }
    val morphOverlaps: Array<Path> = Array(6) { Path() }
}

/**
 * shared by launch, drawer and Ambient; the settled paths match artwork/aperture-logo.svg
 * actual path intersections keep overlap colours attached while the blades morph
 * reading animation state in the draw phase avoids recomposing the surrounding UI
 */
@Composable
fun ApertureBrandArtwork(
    modifier: Modifier = Modifier,
    palette: ApertureBrandPalette,
    pose: () -> ApertureBrandPose = { ApertureBrandPose() }
) {
    val cache = remember { BrandArtworkPathCache() }
    Canvas(modifier) {
        val state = pose()
        val unit = size.minDimension / 100f
        translate((size.width - 100f * unit) / 2f, (size.height - 100f * unit) / 2f) {
            scale(unit, unit, Offset.Zero) {
                scale(state.scale, pivot = BrandCentre) {
                    rotate(state.rotation, BrandCentre) {
                        if (state.assembly == 0f) {
                            fillBrandMorphPath(cache.seedPath, state.seedShape, 0f, 0f)
                            drawPath(cache.seedPath, palette.blade)
                        } else {
                            val blades = if (state.assembly == 1f) {
                                cache.settledBlades
                            } else {
                                for (i in 0 until 6) {
                                    fillBrandMorphPath(cache.morphBlades[i], state.seedShape, state.assembly, i * 60f)
                                }
                                cache.morphBlades
                            }
                            for (i in 0 until 6) {
                                drawPath(blades[i], palette.blade)
                            }
                            val clampedOverlapAlpha = state.overlapAlpha.coerceIn(0f, 1f)
                            if (clampedOverlapAlpha > 0f) {
                                val overlaps = if (state.assembly == 1f) {
                                    cache.settledOverlaps
                                } else {
                                    for (i in 0 until 6) {
                                        val overlap = cache.morphOverlaps[i]
                                        overlap.rewind()
                                        overlap.op(blades[i], blades[(i + 1) % 6], PathOperation.Intersect)
                                    }
                                    cache.morphOverlaps
                                }
                                for (i in 0 until 6) {
                                    drawPath(overlaps[i], palette.overlap, alpha = clampedOverlapAlpha)
                                }
                            }
                        }
                    }
                    if (state.playAlpha > 0f && state.playScale > 0f) {
                        scale(state.playScale, pivot = BrandCentre) {
                            drawPath(cache.playPath, palette.play, alpha = state.playAlpha.coerceIn(0f, 1f))
                        }
                    }
                }
            }
        }
    }
}

private val BrandCentre = Offset(50f, 50f)

// corresponding quadratic segments enable circle → soft square → cookie → blade morphs
// lines use their midpoint as the control point, preserving the approved SVG exactly
private val BladeStart = Offset(54.3f, 19.8f)
private val BladeSegments = listOf(
    Offset(68.85f, 19.8f) to Offset(83.4f, 19.8f),
    Offset(88.7f, 19.8f) to Offset(89.2f, 23.2f),
    Offset(89.6f, 25.3f) to Offset(86.7f, 27.8f),
    Offset(78.1f, 35.3f) to Offset(69.5f, 42.8f),
    Offset(65f, 47.3f) to Offset(60.5f, 42.8f),
    Offset(54.4f, 36.7f) to Offset(48.3f, 30.6f),
    Offset(43.7f, 26f) to Offset(47.1f, 22.1f),
    Offset(49.2f, 19.8f) to BladeStart
)
private val SquareStart = Offset(42f, 32f)
private val SquareCoarseSegments = listOf(
    Offset(50f, 32f) to Offset(58f, 32f),
    Offset(68f, 32f) to Offset(68f, 42f),
    Offset(68f, 50f) to Offset(68f, 58f),
    Offset(68f, 68f) to Offset(58f, 68f),
    Offset(50f, 68f) to Offset(42f, 68f),
    Offset(32f, 68f) to Offset(32f, 58f),
    Offset(32f, 50f) to Offset(32f, 42f),
    Offset(32f, 32f) to SquareStart
)

private fun radialPoint(degrees: Float, radius: Float): Offset {
    val angle = degrees * PI / 180.0
    return BrandCentre + Offset(cos(angle).toFloat() * radius, sin(angle).toFloat() * radius)
}

private val CircleStart = radialPoint(-112.5f, 16f)
private val CircleCoarseSegments = List(8) { index ->
    val startAngle = -112.5f + 45f * index
    radialPoint(startAngle + 22.5f, 16f / cos(PI / 8).toFloat()) to radialPoint(startAngle + 45f, 16f)
}

/** split each existing quadratic into three exact sub-curves for shape correspondence */
private fun subdivideQuadratics(start: Offset, segments: List<Pair<Offset, Offset>>): List<Pair<Offset, Offset>> {
    var segmentStart = start
    return buildList(segments.size * 3) {
        segments.forEach { (control, end) ->
            fun pointAt(t: Float): Offset {
                val inverse = 1f - t
                return segmentStart * (inverse * inverse) + control * (2f * inverse * t) + end * (t * t)
            }
            var from = 0f
            repeat(3) {
                val to = (it + 1) / 3f
                val fromPoint = pointAt(from)
                val toPoint = pointAt(to)
                val halfDerivative = (control - segmentStart) * (1f - from) + (end - control) * from
                val subControl = fromPoint + halfDerivative * (to - from)
                add(subControl to toPoint)
                from = to
            }
            segmentStart = end
        }
    }
}

private val SquareSegments = subdivideQuadratics(SquareStart, SquareCoarseSegments)
private val CircleSegments = subdivideQuadratics(CircleStart, CircleCoarseSegments)
private val BladeMorphSegments = subdivideQuadratics(BladeStart, BladeSegments)

/** material 3 Expressive's six-point cookie: alternating outer and inner radii, softly rounded */
private val CookiePoints = List(12) { index ->
    val angle = -90.0 + 30.0 * index
    val radius = if (index % 2 == 0) 18f else 13.5f
    radialPoint(angle.toFloat(), radius)
}
private val CookieIncoming = CookiePoints.indices.map { index ->
    val point = CookiePoints[index]
    val previous = CookiePoints[(index + CookiePoints.size - 1) % CookiePoints.size]
    interpolate(point, previous, 0.34f)
}
private val CookieOutgoing = CookiePoints.indices.map { index ->
    val point = CookiePoints[index]
    val next = CookiePoints[(index + 1) % CookiePoints.size]
    interpolate(point, next, 0.34f)
}
private val CookieStart = CookieIncoming.first()
private val CookieSegments = buildList(24) {
    CookiePoints.indices.forEach { index ->
        add(CookiePoints[index] to CookieOutgoing[index])
        val next = (index + 1) % CookiePoints.size
        add(interpolate(CookieOutgoing[index], CookieIncoming[next], 0.5f) to CookieIncoming[next])
    }
}

private val CircleMorphStart = CircleStart
private val SquareMorphStart = SquareStart
private val BladeMorphStart = BladeStart

private fun interpolate(a: Offset, b: Offset, progress: Float) = a + (b - a) * progress

private fun seedPoint(circle: Offset, square: Offset, cookie: Offset, phase: Float): Offset =
    if (phase <= 1f) interpolate(circle, square, phase.coerceIn(0f, 1f))
    else interpolate(square, cookie, (phase - 1f).coerceIn(0f, 1f))

private fun rotated(point: Offset, cosR: Float, sinR: Float): Offset {
    val x = point.x - 50f
    val y = point.y - 50f
    return Offset(
        50f + x * cosR - y * sinR,
        50f + x * sinR + y * cosR
    )
}

@Suppress("DEPRECATION")
private fun fillBrandMorphPath(target: Path, seedShape: Float, assembly: Float, rotation: Float) {
    target.rewind()
    val radians = rotation * PI / 180.0
    val cosR = cos(radians).toFloat()
    val sinR = sin(radians).toFloat()
    fun point(circle: Offset, square: Offset, cookie: Offset, blade: Offset): Offset = rotated(
        interpolate(seedPoint(circle, square, cookie, seedShape), blade, assembly),
        cosR,
        sinR
    )
    val start = point(CircleMorphStart, SquareMorphStart, CookieStart, BladeMorphStart)
    target.moveTo(start.x, start.y)
    for (index in 0 until CookieSegments.size) {
        val control = point(
            CircleSegments[index].first,
            SquareSegments[index].first,
            CookieSegments[index].first,
            BladeMorphSegments[index].first
        )
        val end = point(
            CircleSegments[index].second,
            SquareSegments[index].second,
            CookieSegments[index].second,
            BladeMorphSegments[index].second
        )
        target.quadraticBezierTo(control.x, control.y, end.x, end.y)
    }
    target.close()
}

@Suppress("DEPRECATION")
private fun brandPlayPath() = Path().apply {
    moveTo(45.2f, 38.5f)
    lineTo(62.1f, 47.7f)
    quadraticBezierTo(66.2f, 50f, 62.1f, 52.3f)
    lineTo(45.2f, 61.5f)
    quadraticBezierTo(42f, 63.2f, 41.2f, 59.8f)
    quadraticBezierTo(41f, 59.1f, 41f, 57.6f)
    lineTo(41f, 42.4f)
    quadraticBezierTo(41f, 40.9f, 41.2f, 40.2f)
    quadraticBezierTo(42f, 36.8f, 45.2f, 38.5f)
    close()
}
