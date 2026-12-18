package me.xdan.aperture.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import coil3.ImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.xdan.aperture.data.artwork.readablePixels
import me.xdan.aperture.util.BackdropImageSpec
import me.xdan.aperture.util.backdropImageUrl

/**
 * warms Coil caches for upcoming Spotlight/Ambient artwork (backdrops + clearlogos)
 * Only the first [memoryLookahead] entries near [activeIndex] are decoded into memory;
 * remaining entries up to [diskPrefetchLimit] warm the disk cache only so large lists
 * don't flood GPU/DMA-BUF memory on constrained TV devices
 */
@Composable
fun PrefetchArtwork(
    items: List<ArtworkPrefetchItem>,
    backdropSpec: BackdropImageSpec? = null,
    activeIndex: Int = 0,
    memoryLookahead: Int = 2,
    diskPrefetchLimit: Int = 10,
) {
    val context = LocalPlatformContext.current
    val imageLoader = remember(context) { coil3.SingletonImageLoader.get(context) }
    val diskQueued = remember(imageLoader) { java.util.concurrent.ConcurrentHashMap.newKeySet<String>() }

    val targets = remember(items, backdropSpec, activeIndex, memoryLookahead, diskPrefetchLimit) {
        if (items.isEmpty()) return@remember emptyList()
        val limit = diskPrefetchLimit.coerceAtLeast(memoryLookahead)
        val ordered = buildList {
            for (offset in 0 until items.size) {
                items.getOrNull((activeIndex + offset) % items.size)?.let(::add)
            }
        }.distinctBy { it.backdrop ?: it.logo }
            .take(limit)

        buildList {
            ordered.forEachIndexed { idx, entry ->
                val keepInMemory = idx < memoryLookahead
                entry.backdrop?.takeIf { it.isNotBlank() }?.let { raw ->
                    val url = if (backdropSpec != null && !raw.startsWith("http://") && !raw.startsWith("https://") && !raw.startsWith("content://")) {
                        backdropImageUrl(raw, backdropSpec)
                    } else {
                        artworkUrl(raw, "w1280")
                    }
                    if (url != null) {
                        add(
                            PrefetchTarget(
                                url = url,
                                widthPx = backdropSpec?.widthPx ?: -1,
                                heightPx = backdropSpec?.heightPx ?: -1,
                                isLogo = false,
                                keepInMemory = keepInMemory,
                            )
                        )
                    }
                }
                entry.logo?.takeIf { it.isNotBlank() }?.let { raw ->
                    artworkUrl(raw, "w500")?.let { url ->
                        add(
                            PrefetchTarget(
                                url = url,
                                widthPx = -1,
                                heightPx = -1,
                                isLogo = true,
                                keepInMemory = keepInMemory,
                            )
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(targets, imageLoader) {
        if (targets.isEmpty()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            targets.forEach { target ->
                if (!target.keepInMemory && !diskQueued.add(target.url)) return@forEach
                val builder = ImageRequest.Builder(context)
                    .data(target.url)
                    .memoryCachePolicy(if (target.keepInMemory) CachePolicy.ENABLED else CachePolicy.DISABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .networkCachePolicy(CachePolicy.ENABLED)
                if (target.widthPx > 0 && target.heightPx > 0) {
                    builder.size(target.widthPx, target.heightPx)
                }
                if (target.isLogo && target.keepInMemory) {
                    builder.readablePixels()
                }
                enqueuePrefetch(imageLoader, builder.build())
            }
        }
    }
}

data class ArtworkPrefetchItem(
    val backdrop: String?,
    val logo: String? = null,
)

private data class PrefetchTarget(
    val url: String,
    val widthPx: Int,
    val heightPx: Int,
    val isLogo: Boolean,
    val keepInMemory: Boolean,
)

private fun enqueuePrefetch(imageLoader: ImageLoader, request: ImageRequest) {
    runCatching { imageLoader.enqueue(request) }
}
