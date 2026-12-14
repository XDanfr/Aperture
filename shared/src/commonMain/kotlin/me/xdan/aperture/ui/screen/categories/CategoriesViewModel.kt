package me.xdan.aperture.ui.screen.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import me.xdan.aperture.data.jellyfin.JellyfinCatalog
import me.xdan.aperture.data.jellyfin.isDiscover
import me.xdan.aperture.data.local.dao.JellyfinDao
import me.xdan.aperture.domain.catalog.BrowseEntry
import me.xdan.aperture.domain.catalog.JellyfinImages
import me.xdan.aperture.domain.hybrid.HybridIndexSource
import me.xdan.aperture.domain.repository.MediaRepository
import me.xdan.aperture.domain.repository.ProfileRepository

data class CategoryBucket(
    val name: String,
    val entries: List<BrowseEntry>,
    val backdropPath: String?,
)

/**
 * Genre/category index spanning local media, Jellyfin libraries, or both (hybrid),
 * respecting the active profile's library mode and excluding Discover request placeholders
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModel(
    repository: MediaRepository,
    catalog: JellyfinCatalog,
    jellyfinDao: JellyfinDao,
    profiles: ProfileRepository,
    hybrid: HybridIndexSource,
) : ViewModel() {

    private val remoteEntries = catalog.activeAccount.flatMapLatest { account ->
        if (account == null) {
            flowOf(emptyList())
        } else {
            val images = JellyfinImages(account.baseUrl)
            combine(
                jellyfinDao.libraries(account.id),
                jellyfinDao.itemsOfType(account.id, "MOVIE"),
                jellyfinDao.itemsOfType(account.id, "SERIES"),
            ) { libs, movies, series ->
                val discoverIds = libs.filter { it.isDiscover }.map { it.id }.toSet()
                (movies + series)
                    .filterNot { it.libraryId != null && it.libraryId in discoverIds }
                    .map { BrowseEntry.Remote(images.item(it)) }
            }
        }
    }

    private val localEntries = repository.getAllMedia().map { all ->
        val visible = all.filterNot { it.isHidden || it.missingSince != null }
        val movies = visible.filter { it.type == "MOVIE" }
        val shows = visible
            .filter { it.type == "EPISODE" }
            .groupBy { it.title }
            .values
            .map { eps -> eps.minByOrNull { (it.seasonNumber ?: 999) * 1000 + (it.episodeNumber ?: 999) } ?: eps.first() }
        (movies + shows).map { BrowseEntry.Local(it) }
    }

    val categories: StateFlow<List<CategoryBucket>> = profiles.activeLibraryMode.flatMapLatest { mode ->
        combine(
            if (mode.usesLocal) localEntries else flowOf(emptyList()),
            if (mode.usesJellyfin) remoteEntries else flowOf(emptyList()),
            hybrid.index,
        ) { local, remote, index ->
            val duplicateRemoteIds = if (mode.usesLocal) index.duplicateRemoteItemIds else emptySet()
            val combined = local + remote.filterNot { entry ->
                (entry.item.key as? me.xdan.aperture.domain.model.MediaKey.Jellyfin)?.itemId in duplicateRemoteIds
            }
            val byGenre = linkedMapOf<String, MutableList<BrowseEntry>>()
            combined.forEach { entry ->
                val genres = when (entry) {
                    is BrowseEntry.Local -> entry.media.genres
                        ?.split(",", "|", "/")
                        ?.map { it.trim() }
                        ?.filter { it.isNotEmpty() }
                        .orEmpty()
                    is BrowseEntry.Remote -> entry.item.genres
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                }
                genres.distinct().forEach { genre ->
                    byGenre.getOrPut(genre) { mutableListOf() }.add(entry)
                }
            }
            byGenre.entries
                .map { (name, list) ->
                    val sorted = list.sortedBy { entry ->
                        when (entry) {
                            is BrowseEntry.Local -> entry.media.title.lowercase()
                            is BrowseEntry.Remote -> entry.item.title.lowercase()
                        }
                    }
                    val backdrop = sorted.firstNotNullOfOrNull { entry ->
                        when (entry) {
                            is BrowseEntry.Local -> entry.media.backdropPath ?: entry.media.posterPath
                            is BrowseEntry.Remote -> entry.item.backdrop ?: entry.item.poster
                        }
                    }
                    CategoryBucket(name = name, entries = sorted, backdropPath = backdrop)
                }
                .sortedWith(compareByDescending<CategoryBucket> { it.entries.size }.thenBy { it.name.lowercase() })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
