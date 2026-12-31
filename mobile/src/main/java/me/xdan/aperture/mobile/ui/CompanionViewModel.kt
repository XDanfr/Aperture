package me.xdan.aperture.mobile.ui

import androidx.compose.ui.graphics.asImageBitmap
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.xdan.aperture.companion.protocol.CompanionCommand
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.companion.protocol.PairingInvite
import me.xdan.aperture.mobile.CompanionApplication
import me.xdan.aperture.mobile.data.DiscoveredTv
import me.xdan.aperture.mobile.data.Library
import me.xdan.aperture.mobile.data.NavBarStyle
import me.xdan.aperture.mobile.data.PairingResult
import me.xdan.aperture.mobile.ui.theme.resolvePaletteId

/** transient feedback displayed in the floating M3E pill snackbar above the bottom bar */
data class CompanionFeedback(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val isError: Boolean = false,
)

class CompanionViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CompanionApplication
    private val settings = app.settings
    val deviceId: String get() = settings.deviceId
    private val repository = app.repository
    val jellyfinRepository = app.jellyfinRepository
    val jellyfinSession = jellyfinRepository.session
    val jellyfinLibrary = jellyfinRepository.library

    private val _localPlaybackItem = MutableStateFlow<me.xdan.aperture.mobile.data.MobilePlaybackItem?>(null)
    val localPlaybackItem: StateFlow<me.xdan.aperture.mobile.data.MobilePlaybackItem?> = _localPlaybackItem.asStateFlow()

    val connection = repository.connection
    val nowPlaying = repository.nowPlaying
    val tvState = repository.tvState
    val pairedTv = settings.pairedTv
    val pairedDevices = settings.pairedDevices
    val selectedProfileId = settings.selectedProfileId
    val themeChoice = settings.themeChoice
    val onboardingDone = settings.onboardingDone
    val navBarStyle = settings.navBarStyle
    val navTabs = settings.navTabs
    val libraryOrder = settings.libraryOrder
    val seasonalTouches = settings.seasonalTouches

    val library: StateFlow<Library?> = combine(repository.library, jellyfinRepository.library) { tvSnap, jfSnap ->
        val snap = tvSnap ?: jfSnap
        snap?.let { Library(it.items, it.collections) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun signInJellyfin(serverUrl: String, username: String, password: String) {
        viewModelScope.launch {
            jellyfinRepository.signIn(serverUrl, username, password)
                .onSuccess { session -> showFeedback("Signed in to ${session.serverName}") }
                .onFailure { err -> showFeedback(err.message ?: "Jellyfin sign-in failed", isError = true) }
        }
    }

    fun signOutJellyfin() {
        jellyfinRepository.signOut()
        showFeedback("Signed out of Jellyfin")
    }

    fun refreshJellyfin() {
        viewModelScope.launch {
            jellyfinRepository.refreshLibrary()
                .onFailure { err -> showFeedback(err.message ?: "Couldn't refresh Jellyfin", isError = true) }
        }
    }

    fun playOnThisDevice(media: me.xdan.aperture.companion.protocol.CompanionMedia, fromStart: Boolean = false) {
        val item = jellyfinRepository.resolvePlaybackItem(media, fromStart)
        if (item == null) {
            showFeedback("Sign in to Jellyfin directly to play on this device", isError = true)
            return
        }
        _localPlaybackItem.value = item
    }

    fun closeLocalPlayer() {
        _localPlaybackItem.value = null
    }

    fun rescanPairedTv() {
        val tv = settings.pairedTv.value ?: return
        viewModelScope.launch {
            runCatching { app.tvClient.rescanLibrary(tv) }
                .onSuccess { showFeedback("Started library rescan on ${tv.name}") }
                .onFailure { showFeedback("Couldn't trigger rescan", isError = true) }
        }
    }

    /** palette id after resolving Sync with TV (Artwork Dynamic → Aperture Purple) */
    val paletteId: StateFlow<String> = combine(settings.themeChoice, settings.lastTvTheme) { choice, tvTheme ->
        resolvePaletteId(choice, tvTheme)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, resolvePaletteId(settings.themeChoice.value, settings.lastTvTheme.value))

    fun discoverTvs() = app.discovery.discover()

    fun parseInvite(raw: String): PairingInvite? = CompanionProtocol.parsePairingUri(raw)

    suspend fun pairWithInvite(invite: PairingInvite): PairingResult = repository.pairWithInvite(invite)
    suspend fun requestPairing(tv: DiscoveredTv): PairingResult = repository.requestPairing(tv)
    suspend fun pairWithCode(host: String, port: Int, code: String, tvId: String = "", tvName: String = ""): PairingResult =
        repository.pair(host, port, code, tvId, tvName)

    /** A chapter thumbnail from the TV, decoded; null when it can't give one */
    suspend fun chapterFrame(positionMs: Long): androidx.compose.ui.graphics.ImageBitmap? {
        val bytes = repository.frame(positionMs) ?: return null
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }
    }

    private val _feedback = MutableStateFlow<CompanionFeedback?>(null)
    val feedback: StateFlow<CompanionFeedback?> = _feedback.asStateFlow()
    private var feedbackJob: Job? = null

    init {
        viewModelScope.launch {
            var previous: me.xdan.aperture.mobile.data.ConnectionState? = null
            repository.connection.collect { current ->
                val name = settings.pairedTv.value?.name ?: "device"
                when {
                    previous is me.xdan.aperture.mobile.data.ConnectionState.Offline &&
                        current is me.xdan.aperture.mobile.data.ConnectionState.Connected -> {
                        showFeedback("Reconnected to $name")
                    }
                    previous != null &&
                        previous !is me.xdan.aperture.mobile.data.ConnectionState.Revoked &&
                        current is me.xdan.aperture.mobile.data.ConnectionState.Revoked -> {
                        showFeedback("Unpaired by $name", isError = true)
                    }
                }
                previous = current
            }
        }
    }

    fun showFeedback(
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        isError: Boolean = false,
    ) {
        feedbackJob?.cancel()
        _feedback.value = CompanionFeedback(message, actionLabel, onAction, isError)
        feedbackJob = viewModelScope.launch {
            delay(3_500L)
            _feedback.value = null
        }
    }

    fun dismissFeedback() {
        feedbackJob?.cancel()
        _feedback.value = null
    }

    fun send(command: CompanionCommand) {
        viewModelScope.launch {
            runCatching { repository.send(command) }
                .onFailure { showFeedback("Couldn't reach your TV", isError = true) }
        }
    }

    fun playOnTv(mediaId: Long, fromStart: Boolean = false) {
        viewModelScope.launch {
            val title = library.value?.items?.firstOrNull { it.id == mediaId }?.title
            runCatching { repository.send(CompanionCommand.PlayMedia(mediaId, fromStart)) }
                .onSuccess {
                    showFeedback(
                        if (title != null) "Playing $title" else "Starting playback on TV"
                    )
                }
                .onFailure { showFeedback("Couldn't start playback", isError = true) }
        }
    }

    fun setFavourite(mediaId: Long, favourite: Boolean) {
        viewModelScope.launch {
            val title = library.value?.items?.firstOrNull { it.id == mediaId }?.title
            runCatching { repository.send(CompanionCommand.SetFavorite(mediaId, favourite)) }
                .onSuccess {
                    val label = if (favourite) {
                        if (title != null) "Added $title to My List" else "Added to My List"
                    } else {
                        if (title != null) "Removed $title from My List" else "Removed from My List"
                    }
                    showFeedback(
                        message = label,
                        actionLabel = "Undo",
                        onAction = { setFavourite(mediaId, !favourite) },
                    )
                }
                .onFailure { showFeedback("Couldn't update My List", isError = true) }
        }
    }

    fun setThemeChoice(choice: String) = settings.setThemeChoice(choice)

    fun setNavBarStyle(style: NavBarStyle) = settings.setNavBarStyle(style)

    fun setNavTabs(ids: List<String>?) = settings.setNavTabs(ids)

    fun resetNavTabs() = settings.setNavTabs(null)

    fun setLibraryOrder(ids: List<String>?) = settings.setLibraryOrder(ids)

    fun resetLibraryOrder() = settings.setLibraryOrder(null)

    fun setSeasonalTouches(enabled: Boolean) = settings.setSeasonalTouches(enabled)

    fun completeOnboarding() = settings.setOnboardingDone(true)

    fun reconnect() = repository.reconnectNow()

    fun refreshLibrary() = repository.refreshNow()

    fun switchDevice(stableKey: String) {
        val target = pairedDevices.value.firstOrNull { it.stableKey == stableKey }
        repository.switchDevice(stableKey)
        if (target != null) showFeedback("Switched to ${target.name}")
    }

    fun selectProfile(profileId: Long?) {
        repository.selectProfile(profileId)
        val label = if (profileId == null) {
            "Following ${pairedTv.value?.noun ?: "TV"} profile"
        } else {
            val name = tvState.value?.profiles?.firstOrNull { it.id == profileId }?.name
            if (name != null) "Browsing as $name" else "Profile updated"
        }
        showFeedback(label)
    }

    fun forgetTv() {
        viewModelScope.launch {
            repository.forgetTv()
            showFeedback("Unpaired device")
        }
    }

    fun forgetDevice(stableKey: String) {
        viewModelScope.launch {
            val name = pairedDevices.value.firstOrNull { it.stableKey == stableKey }?.name
            repository.forgetDevice(stableKey)
            showFeedback(if (name != null) "Removed $name" else "Unpaired device")
        }
    }

    fun onForeground() {
        settings.refreshSeasonalTouches()
        repository.onForeground()
    }
    fun onBackground() = repository.onBackground()
}
