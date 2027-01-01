package me.xdan.aperture.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.distinctUntilChanged
import me.xdan.aperture.data.local.entity.ProfileEntity.Companion.DEFAULT_ID as DEFAULT_PROFILE_ID
import me.xdan.aperture.ui.theme.DefaultThemeId
import me.xdan.aperture.ui.theme.SeasonalSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.xdan.aperture.domain.repository.UserPreferencesRepository
import me.xdan.aperture.domain.model.AmbientBrandPlacement
import me.xdan.aperture.domain.model.AmbientModeType

/** Backed by the `user_prefs` Preferences DataStore each platform creates */
class UserPreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val currentYearMonth: () -> Pair<Int, Int> = SeasonalSchedule::currentYearMonth
) : UserPreferencesRepository {

    private val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    private val HIDE_FINISHED_FROM_SPOTLIGHT = ProfileKey("hide_finished_from_spotlight", ::booleanPreferencesKey)
    private val FINISHED_SPOTLIGHT_EXCLUSION_DAYS = ProfileKey("finished_spotlight_exclusion_days", ::intPreferencesKey)
    private val ROUNDED_SPOTLIGHT = ProfileKey("rounded_spotlight", ::booleanPreferencesKey)
    private val SEASONAL_TOUCHES = ProfileKey("seasonal_touches", ::booleanPreferencesKey)
    private val SEASONAL_TOUCHES_PERIOD = ProfileKey("seasonal_touches_period", ::stringPreferencesKey)
    private val MOTION_FEEL = ProfileKey("motion_feel", ::stringPreferencesKey)
    private val EXPRESSIVE_FLOURISHES = ProfileKey("expressive_flourishes", ::booleanPreferencesKey)
    private val INCLUDE_DISCOVER_IN_ALL_AZ = ProfileKey("include_discover_in_all_az", ::booleanPreferencesKey)
    private val THEME_ID = ProfileKey("theme_id", ::stringPreferencesKey)
    private val TUTORIAL_REQUIRED = booleanPreferencesKey("tutorial_required")
    private val SHOW_PRESENTATION_MODE = ProfileKey("show_presentation_mode", ::stringPreferencesKey)
    private val SUBTITLE_TEXT_SCALE = ProfileKey("subtitle_text_scale", ::floatPreferencesKey)
    private val SUBTITLE_COLOUR = ProfileKey("subtitle_colour", ::stringPreferencesKey)
    private val SUBTITLE_BACKGROUND_OPACITY = ProfileKey("subtitle_background_opacity", ::floatPreferencesKey)
    private val AMBIENT_MODE = stringPreferencesKey("ambient_mode")
    private val AMBIENT_WALL_BRAND_PLACEMENT = stringPreferencesKey("ambient_wall_brand_placement")
    private val AMBIENT_SHOW_CLOCK = booleanPreferencesKey("ambient_show_clock")
    private val CLASSIC_PLAYER_CONTROLS = ProfileKey("classic_player_controls", ::booleanPreferencesKey)
    private val AUTO_SKIP_SEGMENTS = ProfileKey("auto_skip_segments", ::booleanPreferencesKey)
    private val SHOULD_SHOW_COMPATIBILITY_WARNING = booleanPreferencesKey("should_show_compatibility_warning")
    private val TUNNELING_ENABLED = booleanPreferencesKey("tunneling_enabled")
    private val LOSSLESS_PASSTHROUGH = booleanPreferencesKey("lossless_passthrough")
    private val SOFTWARE_VIDEO_DECODING = booleanPreferencesKey("software_video_decoding")
    private val PLAYBACK_ENGINE = stringPreferencesKey("playback_engine")
    private val PROFILE_MODE = stringPreferencesKey("profile_mode")
    private val LAN_PREF_SYNC_ENABLED = booleanPreferencesKey("lan_pref_sync_enabled")
    private val PREFS_UPDATED_AT_MS = longPreferencesKey("prefs_updated_at_ms")
    private val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")

    /**
     * A setting each profile keeps for itself. Profile 1 uses the plain key, so settings from
     * before profiles existed carry straight over; other profiles add a `.p<id>` suffix
     */
    private class ProfileKey<T>(val name: String, val make: (String) -> Preferences.Key<T>) {
        fun of(profileId: Long): Preferences.Key<T> =
            make(if (profileId == DEFAULT_PROFILE_ID) name else "$name.p$profileId")
    }

    private fun Preferences.activeProfile(): Long = this[ACTIVE_PROFILE_ID] ?: DEFAULT_PROFILE_ID

    private fun <T> Preferences.profileKey(key: ProfileKey<T>): Preferences.Key<T> = key.of(activeProfile())

    private val profileKeys = listOf(
        HIDE_FINISHED_FROM_SPOTLIGHT, FINISHED_SPOTLIGHT_EXCLUSION_DAYS, ROUNDED_SPOTLIGHT,
        SEASONAL_TOUCHES, SEASONAL_TOUCHES_PERIOD, MOTION_FEEL, EXPRESSIVE_FLOURISHES, INCLUDE_DISCOVER_IN_ALL_AZ, THEME_ID,
        SHOW_PRESENTATION_MODE, SUBTITLE_TEXT_SCALE, SUBTITLE_COLOUR, SUBTITLE_BACKGROUND_OPACITY,
        CLASSIC_PLAYER_CONTROLS, AUTO_SKIP_SEGMENTS
    )

    override val activeProfileId: Flow<Long> = dataStore.data
        .map { it.activeProfile() }
        .distinctUntilChanged()

    override suspend fun setActiveProfileId(profileId: Long) {
        dataStore.edit { it[ACTIVE_PROFILE_ID] = profileId }
    }

    override fun themeIdFor(profileId: Long): Flow<String> = dataStore.data
        .map { it[THEME_ID.of(profileId)] ?: DefaultThemeId }

    override suspend fun setThemeIdFor(profileId: Long, themeId: String) {
        dataStore.edit { it[THEME_ID.of(profileId)] = themeId }
    }

    override suspend fun clearProfilePreferences(profileId: Long) {
        if (profileId == DEFAULT_PROFILE_ID) return
        dataStore.edit { preferences ->
            profileKeys.forEach { preferences.remove(it.of(profileId)) }
        }
    }

    override val isOnboardingCompleted: Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[ONBOARDING_COMPLETED] ?: false
        }

    override val hideFinishedFromSpotlight: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(HIDE_FINISHED_FROM_SPOTLIGHT)] ?: true }

    override val seasonalTouches: Flow<Boolean> = dataStore.data
        .map { preferences ->
            val (year, month) = currentYearMonth()
            SeasonalSchedule.resolveSeasonalTouches(
                storedEnabled = preferences[preferences.profileKey(SEASONAL_TOUCHES)],
                storedPeriod = preferences[preferences.profileKey(SEASONAL_TOUCHES_PERIOD)],
                year = year,
                month1Based = month,
            )
        }

    override val motionFeel: Flow<String> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(MOTION_FEEL)] ?: me.xdan.aperture.ui.theme.tokens.MotionFeel.EXPRESSIVE.id }

    override val expressiveFlourishes: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(EXPRESSIVE_FLOURISHES)] ?: false }

    override val includeDiscoverInAllAz: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(INCLUDE_DISCOVER_IN_ALL_AZ)] ?: false }

    override val finishedSpotlightExclusionDays: Flow<Int> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(FINISHED_SPOTLIGHT_EXCLUSION_DAYS)] ?: 14 }

    override val roundedSpotlight: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(ROUNDED_SPOTLIGHT)] ?: false }

    override val themeId: Flow<String> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(THEME_ID)] ?: "purple" }

    override val isTutorialRequired: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[TUTORIAL_REQUIRED] ?: false }

    override val showPresentationMode: Flow<String> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(SHOW_PRESENTATION_MODE)] ?: "grouped" }

    override val subtitleTextScale: Flow<Float> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(SUBTITLE_TEXT_SCALE)] ?: 1f }

    override val subtitleColour: Flow<String> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(SUBTITLE_COLOUR)] ?: "white" }

    override val subtitleBackgroundOpacity: Flow<Float> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(SUBTITLE_BACKGROUND_OPACITY)] ?: 0.55f }

    override val ambientMode: Flow<AmbientModeType> = dataStore.data
        .map { preferences -> AmbientModeType.fromPreference(preferences[AMBIENT_MODE]) }

    override val ambientWallBrandPlacement: Flow<AmbientBrandPlacement> = dataStore.data
        .map { preferences ->
            AmbientBrandPlacement.fromPreference(preferences[AMBIENT_WALL_BRAND_PLACEMENT])
        }

    override val ambientShowClock: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[AMBIENT_SHOW_CLOCK] ?: false }

    override val classicPlayerControls: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(CLASSIC_PLAYER_CONTROLS)] ?: false }

    override val autoSkipSegments: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[preferences.profileKey(AUTO_SKIP_SEGMENTS)] ?: false }

    override val shouldShowCompatibilityWarning: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[SHOULD_SHOW_COMPATIBILITY_WARNING] ?: true }

    override val losslessPassthrough: Flow<Boolean> = dataStore.data
        .map { it[LOSSLESS_PASSTHROUGH] ?: false }

    override val tunnelingEnabled: Flow<Boolean> = dataStore.data
        .map { it[TUNNELING_ENABLED] ?: true }

    override val softwareVideoDecoding: Flow<Boolean> = dataStore.data
        .map { it[SOFTWARE_VIDEO_DECODING] ?: true }

    override val playbackEngine: Flow<String> = dataStore.data
        .map { it[PLAYBACK_ENGINE] ?: "auto" }

    override val profileMode: Flow<String> = dataStore.data
        .map { it[PROFILE_MODE] ?: "local" }
        .distinctUntilChanged()

    override val lanPrefSyncEnabled: Flow<Boolean> = dataStore.data
        .map { it[LAN_PREF_SYNC_ENABLED] ?: true }
        .distinctUntilChanged()

    override val prefsUpdatedAtMs: Flow<Long> = dataStore.data
        .map { it[PREFS_UPDATED_AT_MS] ?: 0L }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED] = completed
        }
    }

    override suspend fun setHideFinishedFromSpotlight(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(HIDE_FINISHED_FROM_SPOTLIGHT)] = enabled
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setFinishedSpotlightExclusionDays(days: Int) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(FINISHED_SPOTLIGHT_EXCLUSION_DAYS)] = days.coerceIn(1, 365)
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setRoundedSpotlight(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(ROUNDED_SPOTLIGHT)] = enabled
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setThemeId(themeId: String) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(THEME_ID)] = themeId
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setTutorialRequired(required: Boolean) {
        dataStore.edit { preferences -> preferences[TUTORIAL_REQUIRED] = required }
    }

    override suspend fun setShowPresentationMode(mode: String) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(SHOW_PRESENTATION_MODE)] = if (mode == "episodes") "episodes" else "grouped"
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setSubtitleTextScale(scale: Float) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(SUBTITLE_TEXT_SCALE)] = scale.coerceIn(0.7f, 1.6f)
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setSubtitleColour(colour: String) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(SUBTITLE_COLOUR)] = colour
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setSubtitleBackgroundOpacity(opacity: Float) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(SUBTITLE_BACKGROUND_OPACITY)] = opacity.coerceIn(0f, 0.9f)
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setAmbientMode(mode: AmbientModeType) {
        dataStore.edit { preferences -> preferences[AMBIENT_MODE] = mode.preferenceValue }
    }

    override suspend fun setAmbientWallBrandPlacement(placement: AmbientBrandPlacement) {
        dataStore.edit { preferences ->
            preferences[AMBIENT_WALL_BRAND_PLACEMENT] = placement.preferenceValue
        }
    }

    override suspend fun setAmbientShowClock(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[AMBIENT_SHOW_CLOCK] = enabled }
    }

    override suspend fun setClassicPlayerControls(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[preferences.profileKey(CLASSIC_PLAYER_CONTROLS)] = enabled }
    }

    override suspend fun setAutoSkipSegments(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[preferences.profileKey(AUTO_SKIP_SEGMENTS)] = enabled }
    }

    override suspend fun setShouldShowCompatibilityWarning(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[SHOULD_SHOW_COMPATIBILITY_WARNING] = enabled }
    }

    override suspend fun setLosslessPassthrough(enabled: Boolean) {
        dataStore.edit { it[LOSSLESS_PASSTHROUGH] = enabled }
    }

    override suspend fun setTunnelingEnabled(enabled: Boolean) {
        dataStore.edit { it[TUNNELING_ENABLED] = enabled }
    }

    override suspend fun setSoftwareVideoDecoding(enabled: Boolean) {
        dataStore.edit { it[SOFTWARE_VIDEO_DECODING] = enabled }
    }

    override suspend fun setPlaybackEngine(engine: String) {
        dataStore.edit { it[PLAYBACK_ENGINE] = engine }
    }

    override suspend fun setSeasonalTouches(enabled: Boolean) {
        val (year, month) = currentYearMonth()
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(SEASONAL_TOUCHES)] = enabled
            preferences[preferences.profileKey(SEASONAL_TOUCHES_PERIOD)] =
                SeasonalSchedule.seasonPeriod(year, month)
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setMotionFeel(feel: String) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(MOTION_FEEL)] = me.xdan.aperture.ui.theme.tokens.MotionFeel.fromId(feel).id
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setExpressiveFlourishes(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[preferences.profileKey(EXPRESSIVE_FLOURISHES)] = enabled
            preferences[PREFS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    override suspend fun setIncludeDiscoverInAllAz(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[preferences.profileKey(INCLUDE_DISCOVER_IN_ALL_AZ)] = enabled }
    }

    override suspend fun setProfileMode(mode: String) {
        dataStore.edit { preferences ->
            preferences[PROFILE_MODE] = if (mode == "jellyfin") "jellyfin" else "local"
        }
    }

    override suspend fun setLanPrefSyncEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[LAN_PREF_SYNC_ENABLED] = enabled
        }
    }

    override suspend fun touchPrefsUpdatedAt(timestampMs: Long) {
        dataStore.edit { preferences ->
            preferences[PREFS_UPDATED_AT_MS] = timestampMs
        }
    }

    override suspend fun applySyncedPreferences(
        payload: me.xdan.aperture.companion.protocol.ApertureSyncPrefs,
        forceOverwriteOlder: Boolean
    ): Boolean {
        var applied = false
        val (year, month) = currentYearMonth()
        dataStore.edit { preferences ->
            val currentTs = preferences[PREFS_UPDATED_AT_MS] ?: 0L
            if (!forceOverwriteOlder && payload.updatedAt <= currentTs) return@edit
            payload.themeId?.let { preferences[preferences.profileKey(THEME_ID)] = it }
            payload.roundedSpotlight?.let { preferences[preferences.profileKey(ROUNDED_SPOTLIGHT)] = it }
            payload.hideFinishedFromSpotlight?.let { preferences[preferences.profileKey(HIDE_FINISHED_FROM_SPOTLIGHT)] = it }
            payload.finishedSpotlightExclusionDays?.let {
                preferences[preferences.profileKey(FINISHED_SPOTLIGHT_EXCLUSION_DAYS)] = it.coerceIn(1, 365)
            }
            payload.expressiveFlourishes?.let { preferences[preferences.profileKey(EXPRESSIVE_FLOURISHES)] = it }
            payload.motionFeel?.let {
                preferences[preferences.profileKey(MOTION_FEEL)] = me.xdan.aperture.ui.theme.tokens.MotionFeel.fromId(it).id
            }
            payload.seasonalTouches?.let {
                preferences[preferences.profileKey(SEASONAL_TOUCHES)] = it
                preferences[preferences.profileKey(SEASONAL_TOUCHES_PERIOD)] = SeasonalSchedule.seasonPeriod(year, month)
            }
            payload.showPresentationMode?.let {
                preferences[preferences.profileKey(SHOW_PRESENTATION_MODE)] = if (it == "episodes") "episodes" else "grouped"
            }
            payload.subtitleTextScale?.let {
                preferences[preferences.profileKey(SUBTITLE_TEXT_SCALE)] = it.coerceIn(0.7f, 1.6f)
            }
            payload.subtitleColour?.let {
                preferences[preferences.profileKey(SUBTITLE_COLOUR)] = it
            }
            payload.subtitleBackgroundOpacity?.let {
                preferences[preferences.profileKey(SUBTITLE_BACKGROUND_OPACITY)] = it.coerceIn(0f, 0.9f)
            }
            preferences[PREFS_UPDATED_AT_MS] = payload.updatedAt
            applied = true
        }
        return applied
    }
}
