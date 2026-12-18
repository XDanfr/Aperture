package me.xdan.aperture.di

import android.app.ActivityManager
import android.content.Context
import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.memory.MemoryCache

private const val LOW_MEMORY_THRESHOLD_BYTES = 2_500L * 1024L * 1024L
private const val LOW_MEMORY_CACHE_BYTES = 24L * 1024L * 1024L
private const val MIN_MEMORY_CACHE_BYTES = 16L * 1024L * 1024L
private const val MAX_MEMORY_CACHE_BYTES = 96L * 1024L * 1024L

internal actual fun newApertureImageLoader(
    context: PlatformContext,
    diskCacheDirectory: ImageCacheDirectory?,
    components: ComponentRegistry.Builder.() -> Unit
): ImageLoader {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memoryInfo = ActivityManager.MemoryInfo()
    activityManager?.getMemoryInfo(memoryInfo)
    val isLowMemoryDevice = activityManager?.isLowRamDevice == true ||
        (memoryInfo.totalMem in 1L..LOW_MEMORY_THRESHOLD_BYTES)
    val cacheBytes = if (isLowMemoryDevice) {
        LOW_MEMORY_CACHE_BYTES
    } else {
        val heapBytes = (activityManager?.memoryClass?.toLong() ?: 192L) * 1024L * 1024L
        (heapBytes * 15L / 100L).coerceIn(MIN_MEMORY_CACHE_BYTES, MAX_MEMORY_CACHE_BYTES)
    }

    return ImageLoader.Builder(context)
        .memoryCache {
            MemoryCache.Builder()
                .maxSizeBytes(cacheBytes)
                // hardware bitmaps have tiny Java wrappers, so weak references can leave
                // evicted GPU/DMA-BUF allocations alive on constrained TV devices until GC
                .weakReferencesEnabled(!isLowMemoryDevice)
                .build()
        }
        .components(components)
        .build()
}
