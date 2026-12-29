package me.xdan.aperture.mobile.data

import me.xdan.aperture.companion.protocol.CollectionKind
import me.xdan.aperture.companion.protocol.CompanionCollection
import me.xdan.aperture.companion.protocol.CompanionMedia
import me.xdan.aperture.companion.protocol.CompanionMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTest {
    private val collections = listOf(
        CompanionCollection("library:films", "Films", CollectionKind.MOVIES, "movie"),
        CompanionCollection("library:tv", "Shows", CollectionKind.SHOWS, "tv"),
        CompanionCollection("library:home", "Home videos", CollectionKind.HOME_VIDEOS, "videocam"),
        CompanionCollection("library:discover", "Discover", CollectionKind.DISCOVER, "explore")
    )

    private fun media(id: Long, title: String, collection: String, type: CompanionMediaType = CompanionMediaType.MOVIE, favourite: Boolean = false, added: Long = id) =
        CompanionMedia(id = id, type = type, title = title, collection = collection, isFavorite = favourite, dateAdded = added)

    private val library = Library(
        listOf(
            media(-1, "Heat", "library:films", favourite = true),
            media(-2, "Birthday 2019", "library:home"),
            media(-3, "Show", "library:tv", CompanionMediaType.EPISODE),
            media(-4, "Show", "library:tv", CompanionMediaType.EPISODE),
            media(-5, "Dune Part Three", "library:discover", favourite = true, added = 100)
        ),
        collections
    )

    @Test
    fun `each collection lists its own titles, episodes grouped into shows`() {
        assertEquals(listOf("Heat"), library.entriesIn("library:films").map { it.title })
        assertEquals(listOf("Birthday 2019"), library.entriesIn("library:home").map { it.title })
        assertEquals(1, library.count("library:tv"))
    }

    @Test
    fun `Discover titles stay out of Home and My List`() {
        assertTrue(library.hasDiscover)
        assertEquals(listOf("Dune Part Three"), library.discover.map { it.title })
        assertTrue(library.recentlyAdded.none { it.title == "Dune Part Three" })
        // A requested title is a server favourite, but not something in My List
        assertEquals(listOf("Heat"), library.favourites.map { it.title })
    }

    @Test
    fun `Movies only includes items from Movies collections and excludes home media`() {
        assertEquals(listOf("Heat"), library.movies.map { it.title })
        assertTrue(library.isMovie(media(-1, "Heat", "library:films")))
        assertFalse(library.isMovie(media(-2, "Birthday 2019", "library:home")))
        assertEquals("Home videos", library.collectionName(media(-2, "Birthday 2019", "library:home")))
    }

    @Test
    fun `an older TV without collections gets Movies and TV shows`() {
        val old = Library(listOf(CompanionMedia(id = 1, type = CompanionMediaType.MOVIE, title = "Alien")))
        assertEquals(listOf(FALLBACK_MOVIES, FALLBACK_SHOWS), old.collections.map { it.key })
        assertEquals(listOf("Alien"), old.entriesIn(FALLBACK_MOVIES).map { it.title })
        assertFalse(old.hasDiscover)
    }

    @Test
    fun `Discover deduplicates same id, TV_SHOW plus EPISODE, and duplicate title plus year`() {
        val lib = Library(
            listOf(
                // same id duplicated
                CompanionMedia(id = -10, type = CompanionMediaType.MOVIE, title = "Interstellar Two", year = 2027, collection = "library:discover", dateAdded = 10),
                CompanionMedia(id = -10, type = CompanionMediaType.MOVIE, title = "Interstellar Two", year = 2027, collection = "library:discover", dateAdded = 11),
                // TV_SHOW + EPISODE for same show
                CompanionMedia(id = -20, type = CompanionMediaType.EPISODE, title = "Severance", year = 2025, collection = "library:discover", dateAdded = 50),
                CompanionMedia(id = -21, type = CompanionMediaType.TV_SHOW, title = "Severance", year = 2025, collection = "library:discover", isFavorite = true, dateAdded = 40),
                // duplicate normalized title + year with different ids, prefer favorite
                CompanionMedia(id = -30, type = CompanionMediaType.MOVIE, title = "  Arrival II ", year = 2026, collection = "library:discover", isFavorite = false, dateAdded = 100),
                CompanionMedia(id = -31, type = CompanionMediaType.MOVIE, title = "arrival ii", year = 2026, collection = "library:discover", isFavorite = true, dateAdded = 90)
            ),
            collections
        )

        val discover = lib.discover.filterIsInstance<LibraryEntry.Movie>()
        assertEquals(3, discover.size)
        assertEquals(listOf(-31L, -21L, -10L), discover.map { it.media.id })

        val viaCollection = lib.entriesIn("library:discover").filterIsInstance<LibraryEntry.Movie>()
        assertEquals(listOf(-31L, -21L, -10L), viaCollection.map { it.media.id })

        val viaSearch = lib.search("arrival").filterIsInstance<LibraryEntry.Movie>()
        assertEquals(1, viaSearch.size)
        assertEquals(-31L, viaSearch.first().media.id)
    }
}
