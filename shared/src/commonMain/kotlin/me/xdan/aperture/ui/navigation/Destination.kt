package me.xdan.aperture.ui.navigation

import kotlinx.serialization.Serializable
import androidx.navigation3.runtime.NavKey

@Serializable
sealed interface Destination : NavKey {
    @Serializable
    data object Home : Destination

    @Serializable
    data object Search : Destination

    @Serializable
    data object Movies : Destination

    @Serializable
    data object Shows : Destination

    @Serializable
    data object MyList : Destination

    @Serializable
    data object Categories : Destination

    /** Titles belonging to a single genre/category, opened from [Categories] */
    @Serializable
    data class Category(val name: String) : Destination

    @Serializable
    data object Settings : Destination

    /** A Jellyfin library for the active profile's account */
    @Serializable
    data class Library(val libraryId: String) : Destination

    /** hub for unselected/hidden sidebar sections and A-Z views */
    @Serializable
    data object LibraryHub : Destination

    /** Unified A-Z catalog view opened from [LibraryHub] ("all", "movies", or "shows") */
    @Serializable
    data class AllTitles(val filter: String = "all") : Destination

    /** titles belonging to a Jellyfin Collection (BoxSet) */
    @Serializable
    data class Collection(val collectionId: String, val title: String) : Destination

    @Serializable
    data class Player(
        val media: me.xdan.aperture.domain.model.MediaKey,
        val startFromBeginning: Boolean = false
    ) : Destination
}

/** the app's back stack, saved across configuration changes (and, on desktop, by serializer) */
@androidx.compose.runtime.Composable
expect fun rememberDestinationBackStack(): androidx.navigation3.runtime.NavBackStack<Destination>
