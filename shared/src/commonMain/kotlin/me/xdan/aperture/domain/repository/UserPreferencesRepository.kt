package me.xdan.aperture.domain.repository

import kotlinx.coroutines.flow.Flow
import me.xdan.aperture.domain.model.AmbientBrandPlacement
import me.xdan.aperture.domain.model.AmbientModeType

/**
 * app settings. Taste settings (theme, subtitles, Spotlight, show layout, player controls) belong
 * to the active profile; device settings (playback engine, ambient mode, onboarding) are shared
 */
interface UserPreferencesRepository {
    val activeProfileId: Flow<Long>
    suspend fun setActiveProfileId(profileId: Long)
    fun themeIdFor(profileId: Long): Flow<String>
    suspend fun setThemeIdFor(profileId: Long, themeId: String)
    /** forget a deleted profile's settings */
    suspend fun clearProfilePreferences(profileId: Long)

    val isOnboardingCompleted: Flow<Boolean>
    val hideFinishedFromSpotlight: Flow<Boolean>
    val finishedSpotlightExclusionDays: Flow<Int>
    val roundedSpotlight: Flow<Boolean>
    val seasonalTouches: Flow<Boolean>
    val motionFeel: Flow<String>
    /** optional decorative Material 3 Expressive flourishes (e.g. spotlight watermark shape). */
    val expressiveFlourishes: Flow<Boolean>
    /** whether Jellyfin Discover libraries are included in Library › All Titles (A–Z) */
    val includeDiscoverInAllAz: Flow<Boolean>
    val themeId: Flow<String>
    val isTutorialRequired: Flow<Boolean>
    val showPresentationMode: Flow<String>
    val subtitleTextScale: Flow<Float>
    val subtitleColour: Flow<String>
    val subtitleBackgroundOpacity: Flow<Float>
    val ambientMode: Flow<AmbientModeType>
    val ambientWallBrandPlacement: Flow<AmbientBrandPlacement>
    val ambientShowClock: Flow<Boolean>
    val classicPlayerControls: Flow<Boolean>
    /** skip Jellyfin intros, recaps and previews without asking (a Skip button shows otherwise) */
    val autoSkipSegments: Flow<Boolean>
    val shouldShowCompatibilityWarning: Flow<Boolean>
    val tunnelingEnabled: Flow<Boolean>
    /** send DTS and Dolby TrueHD to the TV or receiver undecoded. Off: decoded on this device. */
    val losslessPassthrough: Flow<Boolean>
    val softwareVideoDecoding: Flow<Boolean>
    val playbackEngine: Flow<String>
    /** "local" (Aperture local profiles) or "jellyfin" (server user directory) */
    val profileMode: Flow<String>
    /** sync Aperture-only visual/layout prefs over LAN with discovered peers */
    val lanPrefSyncEnabled: Flow<Boolean>
    val prefsUpdatedAtMs: Flow<Long>

    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setHideFinishedFromSpotlight(enabled: Boolean)
    suspend fun setFinishedSpotlightExclusionDays(days: Int)
    suspend fun setRoundedSpotlight(enabled: Boolean)
    suspend fun setSeasonalTouches(enabled: Boolean)
    suspend fun setMotionFeel(feel: String)
    suspend fun setExpressiveFlourishes(enabled: Boolean)
    suspend fun setIncludeDiscoverInAllAz(enabled: Boolean)
    suspend fun setThemeId(themeId: String)
    suspend fun setTutorialRequired(required: Boolean)
    suspend fun setShowPresentationMode(mode: String)
    suspend fun setSubtitleTextScale(scale: Float)
    suspend fun setSubtitleColour(colour: String)
    suspend fun setSubtitleBackgroundOpacity(opacity: Float)
    suspend fun setAmbientMode(mode: AmbientModeType)
    suspend fun setAmbientWallBrandPlacement(placement: AmbientBrandPlacement)
    suspend fun setAmbientShowClock(enabled: Boolean)
    suspend fun setClassicPlayerControls(enabled: Boolean)
    suspend fun setAutoSkipSegments(enabled: Boolean)
    suspend fun setShouldShowCompatibilityWarning(enabled: Boolean)
    suspend fun setTunnelingEnabled(enabled: Boolean)
    suspend fun setLosslessPassthrough(enabled: Boolean)
    suspend fun setSoftwareVideoDecoding(enabled: Boolean)
    suspend fun setPlaybackEngine(engine: String)
    suspend fun setProfileMode(mode: String)
    suspend fun setLanPrefSyncEnabled(enabled: Boolean)
    suspend fun touchPrefsUpdatedAt(timestampMs: Long = System.currentTimeMillis())
    /** applies incoming LAN prefs when newer, or when [forceOverwriteOlder] is explicitly confirmed */
    suspend fun applySyncedPreferences(
        payload: me.xdan.aperture.companion.protocol.ApertureSyncPrefs,
        forceOverwriteOlder: Boolean = false
    ): Boolean
}
