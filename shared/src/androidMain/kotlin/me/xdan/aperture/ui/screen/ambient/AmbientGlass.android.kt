package me.xdan.aperture.ui.screen.ambient

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private const val LOW_MEMORY_THRESHOLD_BYTES = 2_500L * 1024L * 1024L

/** avoid full-screen GraphicsLayer recording on pre-API 31 and low-memory TV devices */
@Composable
internal actual fun rememberAmbientGlassBlurEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            false
        } else {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am == null || am.isLowRamDevice) {
                false
            } else {
                val info = ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                info.totalMem > LOW_MEMORY_THRESHOLD_BYTES
            }
        }
    }
}
