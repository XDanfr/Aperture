package me.xdan.aperture.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import coil3.ImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.xdan.aperture.data.artwork.readablePixels
import me.xdan.aperture.util.BackdropImageSpec
import me.xdan.aperture.util.backdropImageUrl

/**
 * warms Coil's disk and memory caches for upcoming Spotlight/Ambient artwork
 * (backdrops + clearlogos) in the background so slide transitions and entry
 * into Ambient mode don't stall on first-time network/decode
 */
@Composable
fun PrefetchArtwork(
    items: List<ArtworkPrefetchItem>,
    backdropSpec: BackdropImageSpec? = null,
    activeIndex: Int = 0,
    lookahead: Int = 3,
) {
    val context = LocalPlatformContext.current
    val imageLoader = remember(context) { coil3.SingletonImageLoader.get(context) }

    val targets = remember(items, backdropSpec, activeIndex, lookahead) {
        if (items.isEmpty()) return@remember emptyList()
        val ordered = buildList {
            for (offset in 0..lookahead) {
                items.getOrNull((activeIndex + offset) % items.size)?.let(::add)
            }
            items.forEach(::add)
        }.distinctBy { it.backdrop ?: it.logo }

        buildList {
            ordered.forEach { entry ->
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
                            )
                        )
                    }
                }
                entry.logo?.takeIf { it.isNotBlank() }?.let { raw ->
                    artworkUrl(raw, "w500")?.let { url ->
                        add(PrefetchTarget(url = url, widthPx = -1, heightPx = -1, isLogo = true))
                    }
                }
            }
        }
    }

    LaunchedEffect(targets, imageLoader) {
        if (targets.isEmpty()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            targets.forEach { target ->
                val builder = ImageRequest.Builder(context)
                    .data(target.url)
                if (target.widthPx > 0 && target.heightPx > 0) {
                    builder.size(target.widthPx, target.heightPx)
                }
                if (target.isLogo) {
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
)

private fun enqueuePrefetch(imageLoader: ImageLoader, request: ImageRequest) {
    runCatching { imageLoader.enqueue(request) }
}
