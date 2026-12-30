package me.xdan.aperture.ui.screen.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.xdan.aperture.data.jellyfin.JellyfinAccounts
import me.xdan.aperture.data.local.entity.ProfileEntity
import me.xdan.aperture.domain.model.LibraryMode
import me.xdan.aperture.domain.repository.ProfileRepository
import me.xdan.aperture.domain.repository.UserPreferencesRepository

class ProfilesViewModel(
    private val repository: ProfileRepository,
    private val preferences: UserPreferencesRepository,
    private val jellyfinAccounts: JellyfinAccounts
) : ViewModel() {
    val profiles: StateFlow<List<ProfileEntity>> = repository.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeProfileId: StateFlow<Long> = repository.activeProfileId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileEntity.DEFAULT_ID)

    val profileMode: StateFlow<String> = preferences.profileMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "local")

    private val _jellyfinUsers = MutableStateFlow<List<JellyfinAccounts.JellyfinServerUser>>(emptyList())
    val jellyfinUsers: StateFlow<List<JellyfinAccounts.JellyfinServerUser>> = _jellyfinUsers.asStateFlow()

    private val _jellyfinAuthError = MutableStateFlow<String?>(null)
    val jellyfinAuthError: StateFlow<String?> = _jellyfinAuthError.asStateFlow()

    private val _jellyfinSigningIn = MutableStateFlow(false)
    val jellyfinSigningIn: StateFlow<Boolean> = _jellyfinSigningIn.asStateFlow()

    fun refreshJellyfinUsers() {
        viewModelScope.launch {
            val activeId = preferences.activeProfileId.first()
            _jellyfinUsers.value = jellyfinAccounts.listKnownJellyfinUsers(activeId)
        }
    }

    fun selectJellyfinUser(user: JellyfinAccounts.JellyfinServerUser) {
        val account = user.signedInAccount ?: return
        viewModelScope.launch {
            repository.selectProfile(account.profileId)
        }
    }

    fun signInJellyfinUser(
        user: JellyfinAccounts.JellyfinServerUser,
        password: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _jellyfinSigningIn.value = true
            _jellyfinAuthError.value = null
            runCatching {
                val color = nextProfileColor(profiles.value)
                val targetProfileId = user.signedInAccount?.profileId
                    ?: repository.createProfile(user.name, color)
                jellyfinAccounts.signInWithPassword(targetProfileId, user.baseUrl, user.name, password)
                repository.setLibraryMode(targetProfileId, LibraryMode.JELLYFIN)
                repository.selectProfile(targetProfileId)
                refreshJellyfinUsers()
            }.onSuccess {
                _jellyfinSigningIn.value = false
                onSuccess()
            }.onFailure { err ->
                _jellyfinSigningIn.value = false
                _jellyfinAuthError.value = err.message ?: "Sign-in failed"
            }
        }
    }

    fun clearJellyfinAuthError() {
        _jellyfinAuthError.value = null
    }

    fun select(profileId: Long) {
        viewModelScope.launch { repository.selectProfile(profileId) }
    }

    fun create(name: String, colorId: String, switchTo: Boolean = false) {
        viewModelScope.launch {
            val id = repository.createProfile(name, colorId)
            if (switchTo) repository.selectProfile(id)
        }
    }

    fun update(profileId: Long, name: String, colorId: String) {
        viewModelScope.launch { repository.updateProfile(profileId, name, colorId) }
    }

    fun delete(profileId: Long) {
        viewModelScope.launch { repository.deleteProfile(profileId) }
    }
}
