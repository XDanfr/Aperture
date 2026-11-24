package me.xdan.aperture.mobile.data

import me.xdan.aperture.companion.protocol.CollectionKind
import me.xdan.aperture.companion.protocol.CompanionCollection
import me.xdan.aperture.companion.protocol.CompanionMedia
import me.xdan.aperture.companion.protocol.CompanionMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationConfigTest {
    private val collections = listOf(
        CompanionCollection("library:films", "Films", CollectionKind.MOVIES, "movie"),
        CompanionCollection("library:tv", "Shows", CollectionKind.SHOWS, "tv"),
        CompanionCollection("library:home", "Home videos", CollectionKind.HOME_VIDEOS, "videocam"),
        CompanionCollection("library:discover", "Discover", CollectionKind.DISCOVER, "explore")
    )

    private val libraryWithDiscover = Library(
        listOf(
            CompanionMedia(id = -1, type = CompanionMediaType.MOVIE, title = "Heat", collection = "library:films"),
            CompanionMedia(id = -5, type = CompanionMediaType.MOVIE, title = "Dune 3", collection = "library:discover")
        ),
        collections
    )

    private val libraryWithoutDiscover = Library(
        listOf(CompanionMedia(id = 1, type = CompanionMediaType.MOVIE, title = "Alien")),
        emptyList()
    )

    @Test
    fun `default tabs include Discover only when available`() {
        assertEquals(
            listOf(NavTabIds.HOME, NavTabIds.DISCOVER, NavTabIds.LIBRARY, NavTabIds.SETTINGS),
            resolveTabs(null, libraryWithDiscover).map { it.id }
        )
        assertEquals(
            listOf(NavTabIds.HOME, NavTabIds.LIBRARY, NavTabIds.SETTINGS),
            resolveTabs(null, libraryWithoutDiscover).map { it.id }
        )
    }

    @Test
    fun `custom tabs support up to 5 and allow replacing Discover`() {
        val custom = listOf(
            NavTabIds.HOME,
            "library:films",
            "library:tv",
            NavTabIds.MY_LIST,
            NavTabIds.SETTINGS,
            NavTabIds.LIBRARY // over the 5-tab cap
        )
        val resolved = resolveTabs(custom, libraryWithDiscover)
        assertEquals(5, resolved.size)
        assertEquals(
            listOf(NavTabIds.HOME, "library:films", "library:tv", NavTabIds.MY_LIST, NavTabIds.SETTINGS),
            resolved.map { it.id }
        )
    }

    @Test
    fun `Settings and Home are always preserved even if omitted from saved list`() {
        val custom = listOf("library:films", "library:tv", "library:home", NavTabIds.MY_LIST, NavTabIds.LIBRARY)
        val resolved = resolveTabs(custom, libraryWithDiscover)
        assertTrue(resolved.any { it.id == NavTabIds.HOME })
        assertTrue(resolved.any { it.id == NavTabIds.SETTINGS })
        assertEquals(5, resolved.size)
    }

    @Test
    fun `Discover tab is skipped when server has no Discover collection`() {
        val custom = listOf(NavTabIds.HOME, NavTabIds.DISCOVER, NavTabIds.SETTINGS)
        val resolved = resolveTabs(custom, libraryWithoutDiscover)
        assertFalse(resolved.any { it.id == NavTabIds.DISCOVER })
        assertEquals(listOf(NavTabIds.HOME, NavTabIds.SETTINGS), resolved.map { it.id })
    }

    @Test
    fun `library categories respect custom order and append new server collections`() {
        val savedOrder = listOf(LibraryPageIds.MY_LIST, "library:home")
        val resolved = resolveLibraryCategories(savedOrder, libraryWithDiscover)
        assertEquals(
            listOf(LibraryPageIds.MY_LIST, "library:home", "library:films", "library:tv", LibraryPageIds.DISCOVER),
            resolved.map { it.id }
        )
    }
}
