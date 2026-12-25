package me.xdan.aperture.mobile.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import me.xdan.aperture.companion.protocol.CollectionKind
import me.xdan.aperture.mobile.ui.components.CollectionIcons

enum class NavBarStyle(val id: String, val label: String) {
    FLOATING("floating", "Floating"),
    DOCKED("docked", "Classic");

    companion object {
        fun fromId(id: String?): NavBarStyle = entries.firstOrNull { it.id == id } ?: FLOATING
    }
}

object NavTabIds {
    const val HOME = "tab:home"
    const val DISCOVER = "tab:discover"
    const val LIBRARY = "tab:library"
    const val SETTINGS = "tab:settings"
    const val MY_LIST = "tab:my_list"
    const val MAX_TABS = 5
    const val MIN_TABS = 2
}

object LibraryPageIds {
    const val MY_LIST = "page:my_list"
    const val DISCOVER = "page:discover"
}

data class ResolvedTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val collectionKey: String? = null,
    val removable: Boolean = true
)

data class LibraryCategory(
    val id: String,
    val name: String,
    val iconId: String,
    val isMyList: Boolean = false,
    val isDiscover: Boolean = false
)

fun defaultTabIds(library: Library?): List<String> = buildList {
    add(NavTabIds.HOME)
    if (library?.hasDiscover == true) add(NavTabIds.DISCOVER)
    add(NavTabIds.LIBRARY)
    add(NavTabIds.SETTINGS)
}

fun resolveTab(id: String, library: Library?): ResolvedTab? = when (id) {
    NavTabIds.HOME -> ResolvedTab(
        id = NavTabIds.HOME,
        label = "Home",
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Rounded.Home,
        removable = false
    )
    NavTabIds.DISCOVER -> {
        if (library?.hasDiscover == false) null
        else ResolvedTab(
            id = NavTabIds.DISCOVER,
            label = "Discover",
            icon = Icons.Outlined.Explore,
            selectedIcon = Icons.Rounded.Explore,
            removable = true
        )
    }
    NavTabIds.LIBRARY -> ResolvedTab(
        id = NavTabIds.LIBRARY,
        label = "Library",
        icon = Icons.Outlined.VideoLibrary,
        selectedIcon = Icons.Rounded.VideoLibrary,
        removable = true
    )
    NavTabIds.MY_LIST -> ResolvedTab(
        id = NavTabIds.MY_LIST,
        label = "My List",
        icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
        selectedIcon = Icons.AutoMirrored.Rounded.PlaylistAdd,
        removable = true
    )
    NavTabIds.SETTINGS -> ResolvedTab(
        id = NavTabIds.SETTINGS,
        label = "Settings",
        icon = Icons.Outlined.Settings,
        selectedIcon = Icons.Rounded.Settings,
        removable = false
    )
    else -> {
        val col = library?.collections?.firstOrNull { it.key == id && it.kind != CollectionKind.DISCOVER }
            ?: return null
        val icon = CollectionIcons.forId(col.icon)
        ResolvedTab(
            id = col.key,
            label = col.name,
            icon = icon,
            selectedIcon = icon,
            collectionKey = col.key,
            removable = true
        )
    }
}

fun resolveTabs(savedIds: List<String>?, library: Library?): List<ResolvedTab> {
    if (savedIds == null) {
        return defaultTabIds(library).mapNotNull { resolveTab(it, library) }
    }
    val cleaned = savedIds.distinct()
    val resolved = mutableListOf<ResolvedTab>()
    for (id in cleaned) {
        if (id == NavTabIds.DISCOVER && library?.hasDiscover == false) continue
        val tab = resolveTab(id, library) ?: continue
        resolved.add(tab)
    }
    // Never leave the user without Settings or Home.
    if (resolved.none { it.id == NavTabIds.HOME }) {
        while (resolved.size >= NavTabIds.MAX_TABS) {
            val dropIndex = resolved.indexOfLast { it.removable }
            if (dropIndex >= 0) resolved.removeAt(dropIndex) else break
        }
        resolveTab(NavTabIds.HOME, library)?.let { resolved.add(0, it) }
    }
    if (resolved.none { it.id == NavTabIds.SETTINGS }) {
        while (resolved.size >= NavTabIds.MAX_TABS) {
            val dropIndex = resolved.indexOfLast { it.removable }
            if (dropIndex >= 0) resolved.removeAt(dropIndex) else break
        }
        resolveTab(NavTabIds.SETTINGS, library)?.let { resolved.add(it) }
    }
    return resolved.take(NavTabIds.MAX_TABS)
}

fun availableTabOptions(library: Library?): List<ResolvedTab> = buildList {
    resolveTab(NavTabIds.HOME, library)?.let(::add)
    resolveTab(NavTabIds.LIBRARY, library)?.let(::add)
    resolveTab(NavTabIds.MY_LIST, library)?.let(::add)
    if (library?.hasDiscover == true) {
        resolveTab(NavTabIds.DISCOVER, library)?.let(::add)
    }
    library?.collections
        ?.filter { it.kind != CollectionKind.DISCOVER }
        ?.forEach { col ->
            resolveTab(col.key, library)?.let(::add)
        }
    resolveTab(NavTabIds.SETTINGS, library)?.let(::add)
}

fun resolveLibraryCategories(savedOrder: List<String>?, library: Library): List<LibraryCategory> {
    val candidates = buildList {
        library.collections
            .filter { it.kind != CollectionKind.DISCOVER }
            .forEach { col ->
                add(LibraryCategory(id = col.key, name = col.name, iconId = col.icon))
            }
        add(LibraryCategory(id = LibraryPageIds.MY_LIST, name = "My List", iconId = "list", isMyList = true))
        if (library.hasDiscover) {
            add(LibraryCategory(id = LibraryPageIds.DISCOVER, name = "Discover", iconId = "explore", isDiscover = true))
        }
    }
    if (savedOrder.isNullOrEmpty()) return candidates
    val byId = candidates.associateBy { it.id }
    val ordered = mutableListOf<LibraryCategory>()
    for (id in savedOrder.distinct()) {
        byId[id]?.let(ordered::add)
    }
    val seen = ordered.mapTo(mutableSetOf()) { it.id }
    for (cat in candidates) {
        if (cat.id !in seen) ordered.add(cat)
    }
    return ordered
}
