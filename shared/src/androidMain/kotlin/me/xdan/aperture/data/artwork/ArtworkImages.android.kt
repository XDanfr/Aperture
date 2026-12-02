package me.xdan.aperture.data.artwork

import android.graphics.Bitmap
import coil3.BitmapImage
import coil3.Image
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import me.xdan.aperture.ui.artwork.ArtworkSampleSize
import me.xdan.aperture.ui.artwork.LOGO_CONTRAST_SAMPLE_SIZE
import me.xdan.aperture.ui.artwork.extractArtworkAccent
import me.xdan.aperture.ui.artwork.isVeryDarkLogoPixels

internal actual fun Image.decodedArtworkAccent(): Int? = (this as? BitmapImage)?.bitmap?.let(::extractArtworkAccent)

internal actual fun Image.sampledArtworkAccent(): Int? =
    extractArtworkAccent(toBitmap(ArtworkSampleSize, ArtworkSampleSize))

internal actual fun ImageRequest.Builder.readablePixels(): ImageRequest.Builder = allowHardware(false)

internal actual fun Image.isVeryDarkLogo(): Boolean {
    val source = (this as? BitmapImage)?.bitmap ?: return false
    val scaled = Bitmap.createScaledBitmap(source, LOGO_CONTRAST_SAMPLE_SIZE, LOGO_CONTRAST_SAMPLE_SIZE, true)
    val readable = if (scaled.config == Bitmap.Config.HARDWARE) {
        scaled.copy(Bitmap.Config.ARGB_8888, false) ?: return false
    } else scaled
    return try {
        val pixels = IntArray(readable.width * readable.height)
        readable.getPixels(pixels, 0, readable.width, 0, 0, readable.width, readable.height)
        isVeryDarkLogoPixels(pixels)
    } finally {
        if (readable !== scaled && readable !== source) readable.recycle()
        if (scaled !== source) scaled.recycle()
    }
}
