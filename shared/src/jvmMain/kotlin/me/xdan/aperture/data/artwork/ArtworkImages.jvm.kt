package me.xdan.aperture.data.artwork

import coil3.BitmapImage
import coil3.Image
import coil3.request.ImageRequest
import coil3.toBitmap
import me.xdan.aperture.ui.artwork.LOGO_CONTRAST_SAMPLE_SIZE
import me.xdan.aperture.ui.artwork.extractArtworkAccent
import me.xdan.aperture.ui.artwork.isVeryDarkLogoPixels
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect

internal actual fun Image.decodedArtworkAccent(): Int? = (this as? BitmapImage)?.bitmap?.let(::extractArtworkAccent)

internal actual fun Image.sampledArtworkAccent(): Int? = extractArtworkAccent(toBitmap())

// skia bitmaps are always CPU-readable
internal actual fun ImageRequest.Builder.readablePixels(): ImageRequest.Builder = this

internal actual fun Image.isVeryDarkLogo(): Boolean {
    val source = (this as? BitmapImage)?.bitmap ?: return false
    val size = LOGO_CONTRAST_SAMPLE_SIZE
    val info = ImageInfo(size, size, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL)
    val scaled = Bitmap().apply { allocPixels(info) }
    return try {
        SkiaImage.makeFromBitmap(source).use { image ->
            Canvas(scaled).use { canvas ->
                canvas.drawImageRect(
                    image,
                    Rect.makeWH(source.width.toFloat(), source.height.toFloat()),
                    Rect.makeWH(size.toFloat(), size.toFloat()),
                    FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE),
                    Paint(),
                    true
                )
            }
        }
        val bytes = scaled.readPixels(info, size * 4, 0, 0) ?: return false
        val pixels = IntArray(size * size) { i ->
            val o = i * 4
            ((bytes[o + 3].toInt() and 0xFF) shl 24) or
                ((bytes[o + 2].toInt() and 0xFF) shl 16) or
                ((bytes[o + 1].toInt() and 0xFF) shl 8) or
                (bytes[o].toInt() and 0xFF)
        }
        isVeryDarkLogoPixels(pixels)
    } catch (_: Exception) {
        false
    } finally {
        scaled.close()
    }
}
