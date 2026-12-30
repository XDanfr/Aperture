package me.xdan.aperture.companion

import me.xdan.aperture.companion.protocol.CompanionCommand
import me.xdan.aperture.companion.protocol.CompanionProtocol
import me.xdan.aperture.companion.protocol.RemoteSettingsSnapshot
import me.xdan.aperture.companion.protocol.SyncedPreferencesPayload
import me.xdan.aperture.data.jellyfin.JellyfinAccounts
import me.xdan.aperture.data.local.entity.JellyfinAccountEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchJAndProtocolTest {

    @Test
    fun prefsSyncMergeUsesLastWriteWinsAndIgnoresSelf() {
        val localId = "device-a"
        val older = SyncedPreferencesPayload(sourceDeviceId = "device-b", updatedAtMs = 1000L, themeId = "emerald")
        val sameTs = SyncedPreferencesPayload(sourceDeviceId = "device-b", updatedAtMs = 2000L, themeId = "red")
        val newer = SyncedPreferencesPayload(sourceDeviceId = "device-b", updatedAtMs = 2500L, themeId = "teal")
        val self = SyncedPreferencesPayload(sourceDeviceId = localId, updatedAtMs = 9999L, themeId = "pink")

        assertFalse(PrefsSyncMerge.shouldApply(localId, 2000L, older))
        assertFalse(PrefsSyncMerge.shouldApply(localId, 2000L, sameTs))
        assertTrue(PrefsSyncMerge.shouldApply(localId, 2000L, newer))
        assertFalse(PrefsSyncMerge.shouldApply(localId, 2000L, self))
    }

    @Test
    fun jellyfinMergePrefersSignedInAccountAndDeduplicates() {
        val cached = JellyfinAccountEntity(
            id = 7,
            profileId = 2,
            serverId = "srv1",
            serverName = "Home",
            baseUrl = "http://192.168.1.20:8096",
            serverVersion = "12.0.0",
            userId = "ABC-123",
            userName = "Dan",
            isAdministrator = true
        )
        val publicUsers = listOf(
            JellyfinAccounts.JellyfinServerUser("abc-123", "Dan", "Home", cached.baseUrl, true, false, null),
            JellyfinAccounts.JellyfinServerUser("def-456", "Andi", "Home", cached.baseUrl, true, false, null)
        )

        val merged = JellyfinAccounts.mergeServerUsers(publicUsers, listOf(cached))
        assertEquals(2, merged.size)
        val andi = merged[0]
        val dan = merged[1]
        assertEquals("Andi", andi.name)
        assertFalse(andi.isSignedIn)
        assertEquals("Dan", dan.name)
        assertTrue(dan.isSignedIn)
        assertTrue(dan.isAdministrator)
        assertEquals(2L, dan.signedInAccount?.profileId)
    }

    @Test
    fun companionProtocolEncodesNewCommandsAndSettings() {
        val json = CompanionProtocol.json
        val rescan = json.encodeToString(CompanionCommand.serializer(), CompanionCommand.RescanLibrary)
        assertTrue(rescan.contains("rescan_library"))
        val decodedRescan = json.decodeFromString(CompanionCommand.serializer(), rescan)
        assertEquals(CompanionCommand.RescanLibrary, decodedRescan)

        val update = CompanionCommand.UpdateSetting("themeId", "emerald")
        val updateJson = json.encodeToString(CompanionCommand.serializer(), update)
        assertEquals(update, json.decodeFromString(CompanionCommand.serializer(), updateJson))

        val settings = RemoteSettingsSnapshot(
            themeId = "emerald",
            roundedSpotlight = true,
            hideFinishedFromSpotlight = false,
            finishedSpotlightExclusionDays = 14,
            expressiveFlourishes = true,
            motionFeel = "expressive",
            seasonalTouches = true,
            autoSkipSegments = false,
            showPresentationMode = "grouped",
            ambientMode = "cinematic",
            ambientShowClock = true,
            profileMode = "jellyfin",
            lanPrefSyncEnabled = true
        )
        val decodedSettings = json.decodeFromString(
            RemoteSettingsSnapshot.serializer(),
            json.encodeToString(RemoteSettingsSnapshot.serializer(), settings)
        )
        assertEquals(settings, decodedSettings)
    }
}
