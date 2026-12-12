package me.xdan.aperture.ui.screen.player

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

private class AndroidSpriteSheet(private val bitmap: Bitmap) : SpriteSheet {
    override fun crop(x: Int, y: Int, width: Int, height: Int): ImageBitmap? {
        if (bitmap.isRecycled) return null
        val safeX = x.coerceIn(0, (bitmap.width - 1).coerceAtLeast(0))
        val safeY = y.coerceIn(0, (bitmap.height - 1).coerceAtLeast(0))
        val safeW = width.coerceAtMost(bitmap.width - safeX)
        val safeH = height.coerceAtMost(bitmap.height - safeY)
        if (safeW <= 0 || safeH <= 0) return null
        return Bitmap.createBitmap(bitmap, safeX, safeY, safeW, safeH).asImageBitmap()
    }

    override fun close() {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}

actual fun decodeSpriteSheet(bytes: ByteArray): SpriteSheet? {
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    return AndroidSpriteSheet(bitmap)
}
