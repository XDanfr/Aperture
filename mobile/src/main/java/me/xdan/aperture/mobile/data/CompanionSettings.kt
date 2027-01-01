package me.xdan.aperture.mobile.data

import android.content.Context
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.companion.protocol.DeviceKind
import me.xdan.aperture.ui.theme.SeasonalSchedule
import java.util.UUID

@Serializable
data class PairedTv(
    val tvId: String,
    val name: String,
    val host: String,
    val port: Int,
    val token: String,
    /** A [me.xdan.aperture.companion.protocol.DeviceKind] */
    val deviceKind: String = DeviceKind.TV,
    /** A [me.xdan.aperture.companion.protocol.DeviceOs]; blank until a newer server says */
    val deviceOs: String = "",
    /** fingerprint of this device's active Jellyfin server, used to detect shared libraries */
    val jellyfinServerId: String? = null,
    val jellyfinServerName: String? = null
) {
    /** stable key even for older servers that didn't send a tvId */
    val stableKey: String get() = tvId.ifBlank { "$host:$port" }

    /** "TV", "Mac", "PC" or "computer", for text about this device */
    val noun: String get() = DeviceKind.noun(deviceKind, deviceOs)

    val baseUrl: String get() = "http://${if (':' in host) "[$host]" else host}:$port"
}

/** phone-side active playback/browse target */
object MobileMode {
    const val THIS_DEVICE = "this_device"
    const val PAIRED_TV = "paired_tv"
}

/** phone-side theme choice. TV sync and Material You are phone-only options. */
object ThemeChoice {
    const val SYNC_TV = "sync_tv"
    const val MATERIAL_YOU = "material_you"
}

/** small key-value store; the pairing file is excluded from backups */
class CompanionSettings(context: Context) {
    private val pairing = context.getSharedPreferences("companion_pairing", Context.MODE_PRIVATE)
    private val prefs = context.getSharedPreferences("companion_settings", Context.MODE_PRIVATE)
    private val json = CompanionProtocol.json

    val deviceId: String = pairing.getString(KEY_DEVICE_ID, null) ?: UUID.randomUUID().toString().also {
        pairing.edit().putString(KEY_DEVICE_ID, it).apply()
    }

    val deviceName: String = Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
        ?.takeIf { it.isNotBlank() } ?: Build.MODEL

    private val _pairedDevices = MutableStateFlow(loadDevices())
    val pairedDevices: StateFlow<List<PairedTv>> = _pairedDevices.asStateFlow()

    private val _pairedTv = MutableStateFlow(resolveActive(_pairedDevices.value))
    val pairedTv: StateFlow<PairedTv?> = _pairedTv.asStateFlow()

    private val _selectedProfileMap = MutableStateFlow(loadProfileMap())
    private val _selectedProfileId = MutableStateFlow(
        _pairedTv.value?.let { _selectedProfileMap.value[it.stableKey] }
    )
    /** profile chosen independently on this phone for the active device; null = follow TV */
    val selectedProfileId: StateFlow<Long?> = _selectedProfileId.asStateFlow()

    private val _themeChoice = MutableStateFlow(prefs.getString(KEY_THEME, ThemeChoice.SYNC_TV) ?: ThemeChoice.SYNC_TV)
    val themeChoice: StateFlow<String> = _themeChoice.asStateFlow()

    /** last theme the TV reported, so Sync with TV starts in the right colours offline */
    private val _lastTvTheme = MutableStateFlow(prefs.getString(KEY_TV_THEME, null))
    val lastTvTheme: StateFlow<String?> = _lastTvTheme.asStateFlow()

    private val _onboardingDone = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDED, false))
    val onboardingDone: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    private val _navBarStyle = MutableStateFlow(NavBarStyle.fromId(prefs.getString(KEY_NAV_BAR_STYLE, null)))
    val navBarStyle: StateFlow<NavBarStyle> = _navBarStyle.asStateFlow()

    private val _navTabs = MutableStateFlow(loadList(KEY_NAV_TABS))
    val navTabs: StateFlow<List<String>?> = _navTabs.asStateFlow()

    private val _libraryOrder = MutableStateFlow(loadList(KEY_LIBRARY_ORDER))
    val libraryOrder: StateFlow<List<String>?> = _libraryOrder.asStateFlow()

    private val _seasonalTouches = MutableStateFlow(loadSeasonalTouches())
    val seasonalTouches: StateFlow<Boolean> = _seasonalTouches.asStateFlow()

    private val _activeMode = MutableStateFlow(
        prefs.getString(KEY_ACTIVE_MODE, null)
            ?: if (_pairedTv.value != null) MobileMode.PAIRED_TV else MobileMode.THIS_DEVICE
    )
    val activeMode: StateFlow<String> = _activeMode.asStateFlow()

    private val _subtitleTextScale = MutableStateFlow(prefs.getFloat(KEY_SUB_SCALE, 1f).coerceIn(0.7f, 1.6f))
    val subtitleTextScale: StateFlow<Float> = _subtitleTextScale.asStateFlow()

    private val _subtitleColour = MutableStateFlow(prefs.getString(KEY_SUB_COLOUR, "white") ?: "white")
    val subtitleColour: StateFlow<String> = _subtitleColour.asStateFlow()

    private val _subtitleBackgroundOpacity = MutableStateFlow(prefs.getFloat(KEY_SUB_BG_OPACITY, 0.55f).coerceIn(0f, 0.9f))
    val subtitleBackgroundOpacity: StateFlow<Float> = _subtitleBackgroundOpacity.asStateFlow()

    private val _autoSkipSegments = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SKIP, false))
    val autoSkipSegments: StateFlow<Boolean> = _autoSkipSegments.asStateFlow()

    fun savePairedTv(tv: PairedTv) {
        val updated = _pairedDevices.value
            .filterNot { it.stableKey == tv.stableKey }
            .plus(tv)
        persistDevices(updated, activeKey = tv.stableKey)
    }

    fun selectDevice(stableKey: String): PairedTv? {
        val target = _pairedDevices.value.firstOrNull { it.stableKey == stableKey } ?: return null
        persistDevices(_pairedDevices.value, activeKey = target.stableKey)
        return target
    }

    fun updateAddress(stableKey: String, host: String, port: Int) {
        updateDevice(stableKey) { tv ->
            if (tv.host == host && tv.port == port) tv else tv.copy(host = host, port = port)
        }
    }

    fun updateDeviceKind(stableKey: String, kind: String, os: String) {
        updateDevice(stableKey) { tv ->
            val newOs = os.ifBlank { tv.deviceOs }
            if (tv.deviceKind == kind && tv.deviceOs == newOs) tv else tv.copy(deviceKind = kind, deviceOs = newOs)
        }
    }

    fun updateJellyfinServer(stableKey: String, serverId: String?, serverName: String?) {
        updateDevice(stableKey) { tv ->
            if (tv.jellyfinServerId == serverId && tv.jellyfinServerName == serverName) tv
            else tv.copy(jellyfinServerId = serverId, jellyfinServerName = serverName)
        }
    }

    private fun updateDevice(stableKey: String, transform: (PairedTv) -> PairedTv) {
        val devices = _pairedDevices.value
        val index = devices.indexOfFirst { it.stableKey == stableKey }
        if (index < 0) return
        val current = devices[index]
        val updated = transform(current)
        if (updated == current) return
        val nextDevices = devices.toMutableList().apply { set(index, updated) }
        persistDevices(nextDevices, activeKey = _pairedTv.value?.stableKey)
    }

    fun removeDevice(stableKey: String): PairedTv? {
        val remaining = _pairedDevices.value.filterNot { it.stableKey == stableKey }
        val nextActive = if (_pairedTv.value?.stableKey == stableKey) remaining.firstOrNull()?.stableKey
            else _pairedTv.value?.stableKey
        val nextProfiles = _selectedProfileMap.value - stableKey
        persistProfileMap(nextProfiles)
        persistDevices(remaining, activeKey = nextActive)
        return _pairedTv.value
    }

    fun clearPairedTv() {
        val current = _pairedTv.value ?: return
        removeDevice(current.stableKey)
    }

    /** sets an independent phone-side profile for the active device (null = follow TV's profile) */
    fun setSelectedProfile(profileId: Long?) {
        val key = _pairedTv.value?.stableKey ?: return
        val next = if (profileId == null) _selectedProfileMap.value - key else _selectedProfileMap.value + (key to profileId)
        persistProfileMap(next)
        _selectedProfileId.value = profileId
    }

    fun setActiveMode(mode: String) {
        val normalised = if (mode == MobileMode.THIS_DEVICE) MobileMode.THIS_DEVICE else MobileMode.PAIRED_TV
        prefs.edit().putString(KEY_ACTIVE_MODE, normalised).apply()
        _activeMode.value = normalised
    }

    fun setSubtitleTextScale(scale: Float) {
        val clamped = scale.coerceIn(0.7f, 1.6f)
        prefs.edit().putFloat(KEY_SUB_SCALE, clamped).apply()
        _subtitleTextScale.value = clamped
    }

    fun setSubtitleColour(colour: String) {
        val safe = when (colour) { "yellow", "cyan" -> colour; else -> "white" }
        prefs.edit().putString(KEY_SUB_COLOUR, safe).apply()
        _subtitleColour.value = safe
    }

    fun setSubtitleBackgroundOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0f, 0.9f)
        prefs.edit().putFloat(KEY_SUB_BG_OPACITY, clamped).apply()
        _subtitleBackgroundOpacity.value = clamped
    }

    fun setAutoSkipSegments(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SKIP, enabled).apply()
        _autoSkipSegments.value = enabled
    }

    fun setThemeChoice(choice: String) {
        prefs.edit().putString(KEY_THEME, choice).apply()
        _themeChoice.value = choice
    }

    fun setLastTvTheme(themeId: String) {
        if (_lastTvTheme.value == themeId) return
        prefs.edit().putString(KEY_TV_THEME, themeId).apply()
        _lastTvTheme.value = themeId
    }

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDED, done).apply()
        _onboardingDone.value = done
    }

    fun setNavBarStyle(style: NavBarStyle) {
        prefs.edit().putString(KEY_NAV_BAR_STYLE, style.id).apply()
        _navBarStyle.value = style
    }

    fun setNavTabs(ids: List<String>?) {
        if (ids == null) {
            prefs.edit().remove(KEY_NAV_TABS).apply()
            _navTabs.value = null
        } else {
            val cleaned = ids.distinct().take(NavTabIds.MAX_TABS)
            prefs.edit().putString(KEY_NAV_TABS, cleaned.joinToString("\n")).apply()
            _navTabs.value = cleaned
        }
    }

    fun setLibraryOrder(ids: List<String>?) {
        if (ids == null) {
            prefs.edit().remove(KEY_LIBRARY_ORDER).apply()
            _libraryOrder.value = null
        } else {
            val cleaned = ids.distinct()
            prefs.edit().putString(KEY_LIBRARY_ORDER, cleaned.joinToString("\n")).apply()
            _libraryOrder.value = cleaned
        }
    }

    fun setSeasonalTouches(enabled: Boolean) {
        val (year, month) = SeasonalSchedule.currentYearMonth()
        prefs.edit()
            .putBoolean(KEY_SEASONAL_TOUCHES, enabled)
            .putString(KEY_SEASONAL_TOUCHES_PERIOD, SeasonalSchedule.seasonPeriod(year, month))
            .apply()
        _seasonalTouches.value = enabled
    }

    fun refreshSeasonalTouches() {
        _seasonalTouches.value = loadSeasonalTouches()
    }

    private fun loadSeasonalTouches(): Boolean {
        val storedEnabled = if (prefs.contains(KEY_SEASONAL_TOUCHES)) {
            prefs.getBoolean(KEY_SEASONAL_TOUCHES, false)
        } else {
            null
        }
        val storedPeriod = prefs.getString(KEY_SEASONAL_TOUCHES_PERIOD, null)
        return SeasonalSchedule.resolveSeasonalTouches(
            storedEnabled = storedEnabled,
            storedPeriod = storedPeriod,
        )
    }

    private fun persistDevices(devices: List<PairedTv>, activeKey: String?) {
        val encoded = json.encodeToString(ListSerializer(PairedTv.serializer()), devices)
        val editor = pairing.edit()
            .putString(KEY_DEVICES_JSON, encoded)
            .remove(KEY_TV_ID).remove(KEY_TV_NAME).remove(KEY_TV_HOST)
            .remove(KEY_TV_PORT).remove(KEY_TV_TOKEN).remove(KEY_TV_KIND).remove(KEY_TV_OS)
        if (activeKey != null) editor.putString(KEY_ACTIVE_DEVICE, activeKey) else editor.remove(KEY_ACTIVE_DEVICE)
        editor.apply()
        _pairedDevices.value = devices
        val active = devices.firstOrNull { it.stableKey == activeKey } ?: devices.firstOrNull()
        _pairedTv.value = active
        _selectedProfileId.value = active?.let { _selectedProfileMap.value[it.stableKey] }
    }

    private fun persistProfileMap(map: Map<String, Long>) {
        val encoded = json.encodeToString(MapSerializer(String.serializer(), Long.serializer()), map)
        prefs.edit().putString(KEY_PROFILE_MAP, encoded).apply()
        _selectedProfileMap.value = map
    }

    private fun loadProfileMap(): Map<String, Long> {
        val raw = prefs.getString(KEY_PROFILE_MAP, null) ?: return emptyMap()
        return runCatching {
            json.decodeFromString(MapSerializer(String.serializer(), Long.serializer()), raw)
        }.getOrDefault(emptyMap())
    }

    private fun loadList(key: String): List<String>? =
        prefs.getString(key, null)?.split("\n")?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }

    private fun loadDevices(): List<PairedTv> {
        val raw = pairing.getString(KEY_DEVICES_JSON, null)
        if (raw != null) {
            return runCatching {
                json.decodeFromString(ListSerializer(PairedTv.serializer()), raw)
            }.getOrDefault(emptyList())
        }
        // migrate legacy single paired TV into the multi-device list
        val legacy = loadLegacyTv() ?: return emptyList()
        return listOf(legacy)
    }

    private fun resolveActive(devices: List<PairedTv>): PairedTv? {
        val key = pairing.getString(KEY_ACTIVE_DEVICE, null)
        return devices.firstOrNull { it.stableKey == key } ?: devices.firstOrNull()
    }

    private fun loadLegacyTv(): PairedTv? {
        val token = pairing.getString(KEY_TV_TOKEN, null) ?: return null
        return PairedTv(
            tvId = pairing.getString(KEY_TV_ID, null).orEmpty(),
            name = pairing.getString(KEY_TV_NAME, null) ?: "Aperture",
            host = pairing.getString(KEY_TV_HOST, null) ?: return null,
            port = pairing.getInt(KEY_TV_PORT, 0).takeIf { it > 0 } ?: return null,
            token = token,
            deviceKind = pairing.getString(KEY_TV_KIND, null) ?: DeviceKind.TV,
            deviceOs = pairing.getString(KEY_TV_OS, null).orEmpty()
        )
    }

    private companion object {
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_DEVICES_JSON = "paired_devices_json"
        const val KEY_ACTIVE_DEVICE = "active_device_key"
        const val KEY_PROFILE_MAP = "selected_profile_map"
        const val KEY_TV_ID = "tv_id"
        const val KEY_TV_NAME = "tv_name"
        const val KEY_TV_HOST = "tv_host"
        const val KEY_TV_PORT = "tv_port"
        const val KEY_TV_TOKEN = "tv_token"
        const val KEY_TV_KIND = "tv_kind"
        const val KEY_TV_OS = "tv_os"
        const val KEY_THEME = "theme_choice"
        const val KEY_TV_THEME = "last_tv_theme"
        const val KEY_ONBOARDED = "onboarding_done"
        const val KEY_NAV_BAR_STYLE = "nav_bar_style"
        const val KEY_NAV_TABS = "nav_tabs"
        const val KEY_LIBRARY_ORDER = "library_order"
        const val KEY_SEASONAL_TOUCHES = "seasonal_touches"
        const val KEY_SEASONAL_TOUCHES_PERIOD = "seasonal_touches_period"
        const val KEY_ACTIVE_MODE = "active_mode"
        const val KEY_SUB_SCALE = "subtitle_text_scale"
        const val KEY_SUB_COLOUR = "subtitle_colour"
        const val KEY_SUB_BG_OPACITY = "subtitle_bg_opacity"
        const val KEY_AUTO_SKIP = "auto_skip_segments"
    }
}
