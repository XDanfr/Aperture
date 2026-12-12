package me.xdan.aperture.ui.screen.player

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Rect

private class DesktopSpriteSheet(private val image: Image) : SpriteSheet {
    override fun crop(x: Int, y: Int, width: Int, height: Int): ImageBitmap? {
        if (image.isClosed) return null
        val safeX = x.coerceIn(0, (image.width - 1).coerceAtLeast(0))
        val safeY = y.coerceIn(0, (image.height - 1).coerceAtLeast(0))
        val safeW = width.coerceAtMost(image.width - safeX)
        val safeH = height.coerceAtMost(image.height - safeY)
        if (safeW <= 0 || safeH <= 0) return null

        val target = Bitmap().apply {
            allocPixels(ImageInfo(safeW, safeH, ColorType.N32, ColorAlphaType.OPAQUE))
        }
        return try {
            Canvas(target).use { canvas ->
                canvas.drawImageRect(
                    image = image,
                    src = Rect.makeXYWH(safeX.toFloat(), safeY.toFloat(), safeW.toFloat(), safeH.toFloat()),
                    dst = Rect.makeWH(safeW.toFloat(), safeH.toFloat()),
                )
            }
            target.setImmutable()
            Image.makeFromBitmap(target).use { it.toComposeImageBitmap() }
        } finally {
            target.close()
        }
    }

    override fun close() {
        if (!image.isClosed) image.close()
    }
}

actual fun decodeSpriteSheet(bytes: ByteArray): SpriteSheet? {
    val image = runCatching { Image.makeFromEncoded(bytes) }.getOrNull() ?: return null
    return DesktopSpriteSheet(image)
}
