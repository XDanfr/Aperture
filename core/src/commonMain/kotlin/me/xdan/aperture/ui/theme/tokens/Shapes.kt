package me.xdan.aperture.ui.theme.tokens

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * full 10-step Material 3 Expressive corner radius scale, shared by TV, Desktop, and Mobile
 */
object ApertureCornerRadius {
    val none: Dp = 0.dp
    val extraSmall: Dp = 4.dp
    val small: Dp = 8.dp
    val medium: Dp = 12.dp
    val large: Dp = 16.dp
    val largeIncreased: Dp = 20.dp
    val extraLarge: Dp = 28.dp
    val extraLargeIncreased: Dp = 32.dp
    val extraExtraLarge: Dp = 48.dp
    val full: CornerBasedShape = CircleShape

    /** default outer radius for M3E segmented stacked cards and connected split buttons */
    val segmentedOuter: Dp = 26.dp

    /** default inner seam radius for M3E segmented stacked cards */
    val segmentedInner: Dp = 6.dp

    /** default inner seam radius for horizontal connected button groups / split buttons */
    val connectedInner: Dp = 4.dp
}

/**
 * Optical corner nesting: `inner = (outer - padding).coerceAtLeast(minRadius)`
 * keeps concentric corners visually balanced when cards or artwork sit inside padded containers
 */
fun nestedRadius(
    outer: Dp,
    padding: Dp,
    minRadius: Dp = ApertureCornerRadius.extraSmall
): Dp = (outer - padding).coerceAtLeast(minRadius)

/** Convenience helper returning a [RoundedCornerShape] with optically nested corners */
fun nestedRoundedShape(
    outer: Dp,
    padding: Dp,
    minRadius: Dp = ApertureCornerRadius.extraSmall
): RoundedCornerShape = RoundedCornerShape(nestedRadius(outer, padding, minRadius))

/**
 * Shape for an item at [index] in a vertically stacked segmented card group of size [count]
 *
 * - Single item: all corners use [outer]
 * - First item: top corners use [outer], bottom corners use [inner]
 * - Last item: top corners use [inner], bottom corners use [outer]
 * - Middle items: all corners use [inner]
 */
fun segmentedItemShape(
    index: Int,
    count: Int,
    outer: Dp = ApertureCornerRadius.segmentedOuter,
    inner: Dp = ApertureCornerRadius.segmentedInner
): RoundedCornerShape {
    require(count > 0) { "Segmented group count must be positive" }
    val clamped = index.coerceIn(0, count - 1)
    if (count == 1) return RoundedCornerShape(outer)
    return when (clamped) {
        0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomEnd = inner, bottomStart = inner)
        count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomEnd = outer, bottomStart = outer)
        else -> RoundedCornerShape(inner)
    }
}

/**
 * Shape for an item at [index] in a horizontal connected button group or split button of size [count].
 *
 * When [selected] is true, the segment morphs to a full pill ([outer] on all four corners)
 * Otherwise, leading/trailing outer edges use [outer] and adjacent inner seams use [inner]
 */
fun connectedSegmentCorners(
    index: Int,
    count: Int,
    outer: Dp = ApertureCornerRadius.segmentedOuter,
    inner: Dp = ApertureCornerRadius.connectedInner,
    selected: Boolean = false
): RoundedCornerShape {
    require(count > 0) { "Connected segment count must be positive" }
    if (selected || count == 1) return RoundedCornerShape(outer)
    val clamped = index.coerceIn(0, count - 1)
    return when (clamped) {
        0 -> RoundedCornerShape(topStart = outer, topEnd = inner, bottomEnd = inner, bottomStart = outer)
        count - 1 -> RoundedCornerShape(topStart = inner, topEnd = outer, bottomEnd = outer, bottomStart = inner)
        else -> RoundedCornerShape(inner)
    }
}

/**
 * semantic shape tokens for Aperture
 *
 * Built on the 10-step [ApertureCornerRadius] scale: softer artwork corners,
 * larger immersive surfaces, segmented containers, and pill-shaped actions
 */
data class ApertureShapes(
    /** artwork and media-card shape (12.dp on TV, 16.dp on mobile) */
    val poster: CornerBasedShape = RoundedCornerShape(ApertureCornerRadius.medium),

    /** compact thumbnail and secondary poster shape */
    val posterSmall: CornerBasedShape = RoundedCornerShape(ApertureCornerRadius.small),

    /** large immersive surfaces such as hero artwork and featured content */
    val hero: CornerBasedShape = RoundedCornerShape(ApertureCornerRadius.extraLargeIncreased),

    /** primary action shape */
    val button: CornerBasedShape = RoundedCornerShape(50),

    /** modal and dialog surface shape */
    val dialog: CornerBasedShape = RoundedCornerShape(ApertureCornerRadius.extraLarge),

    /** sheet artwork and inset panel shape */
    val sheetArtwork: CornerBasedShape = RoundedCornerShape(ApertureCornerRadius.largeIncreased),

    /** menus and contextual surfaces */
    val menu: CornerBasedShape = RoundedCornerShape(24.dp),

    /** grouped card container shape */
    val card: CornerBasedShape = RoundedCornerShape(ApertureCornerRadius.segmentedOuter),

    /** compact tags and metadata controls */
    val chip: CornerBasedShape = RoundedCornerShape(50)
)
