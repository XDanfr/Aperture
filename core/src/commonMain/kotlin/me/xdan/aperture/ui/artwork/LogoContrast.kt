package me.xdan.aperture.ui.artwork

/**
 * returns true when a logo image's visible pixels are overwhelmingly dark, so UI placed over dark
 * hero gradients can tint it light instead of letting it vanish into the scrim
 */
fun isVeryDarkLogoPixels(argbPixels: IntArray): Boolean {
    var opaqueCount = 0
    var luminanceSum = 0.0
    var brightCount = 0
    for (pixel in argbPixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 160) continue
        val r = ((pixel shr 16) and 0xFF) / 255.0
        val g = ((pixel shr 8) and 0xFF) / 255.0
        val b = (pixel and 0xFF) / 255.0
        val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
        opaqueCount++
        luminanceSum += lum
        if (lum > 0.62) brightCount++
    }
    if (opaqueCount == 0) return false
    val avgLuminance = luminanceSum / opaqueCount
    val brightFraction = brightCount.toDouble() / opaqueCount
    return avgLuminance < 0.22 && brightFraction < 0.10
}

/**
 * returns true when a logo image's visible pixels are overwhelmingly light, so UI placed over a
 * light surface (e.g. Material You light theme) can tint it dark for legibility.
 */
fun isVeryLightLogoPixels(argbPixels: IntArray): Boolean {
    var opaqueCount = 0
    var luminanceSum = 0.0
    var darkCount = 0
    for (pixel in argbPixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 160) continue
        val r = ((pixel shr 16) and 0xFF) / 255.0
        val g = ((pixel shr 8) and 0xFF) / 255.0
        val b = (pixel and 0xFF) / 255.0
        val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
        opaqueCount++
        luminanceSum += lum
        if (lum < 0.38) darkCount++
    }
    if (opaqueCount == 0) return false
    val avgLuminance = luminanceSum / opaqueCount
    val darkFraction = darkCount.toDouble() / opaqueCount
    return avgLuminance > 0.78 && darkFraction < 0.10
}

const val LOGO_CONTRAST_SAMPLE_SIZE = 48
