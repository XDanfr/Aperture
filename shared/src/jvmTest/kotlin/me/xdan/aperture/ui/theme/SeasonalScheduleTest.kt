package me.xdan.aperture.ui.theme

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.xdan.aperture.data.repository.UserPreferencesRepositoryImpl
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SeasonalScheduleTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun `schedule identifies December season and period strings`() {
        assertTrue(SeasonalSchedule.isSeasonalSeason(2026, 12))
        assertEquals("2026-dec", SeasonalSchedule.seasonPeriod(2026, 12))

        for (month in 1..11) {
            assertFalse("Month $month should be off-season", SeasonalSchedule.isSeasonalSeason(2027, month))
            assertEquals("2027-off", SeasonalSchedule.seasonPeriod(2027, month))
        }
    }

    @Test
    fun `resolveSeasonalTouches handles defaults, Jan 1 auto-disable, legacy true, manual overrides, and Dec re-enable`() {
        // december default ON (nothing stored yet)
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(null, null, 2026, 12))

        // jan 1 auto-disable: fresh install
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(null, null, 2027, 1))
        // jan 1 auto-disable: previously enabled during December
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(true, "2026-dec", 2027, 1))
        // jan 1 auto-disable: legacy stored true with null period
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(true, null, 2027, 1))

        // Off-season manual ON in Settings persists across Jan..Nov of that year
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(true, "2027-off", 2027, 1))
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(true, "2027-off", 2027, 7))
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(true, "2027-off", 2027, 11))

        // december manual OFF in Settings stays OFF during that December
        assertFalse(SeasonalSchedule.resolveSeasonalTouches(false, "2026-dec", 2026, 12))

        // next December auto-re-enables even if turned OFF in prior December or during off-season
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(false, "2026-dec", 2027, 12))
        assertTrue(SeasonalSchedule.resolveSeasonalTouches(false, "2027-off", 2027, 12))
    }

    @Test
    fun `repository persists period and auto-transitions across December, Jan 1, and next December`() = runBlocking {
        var now = 2026 to 12
        val dataStore = PreferenceDataStoreFactory.createWithPath {
            File(temp.root, "seasonal_prefs.preferences_pb").toOkioPath()
        }
        val repo = UserPreferencesRepositoryImpl(dataStore) { now }

        // default ON in December 2026
        assertTrue(repo.seasonalTouches.first())

        // manual OFF in December 2026
        repo.setSeasonalTouches(false)
        assertFalse(repo.seasonalTouches.first())

        // manual back ON in December 2026
        repo.setSeasonalTouches(true)
        assertTrue(repo.seasonalTouches.first())

        // jan 1, 2027 -> auto-disabled
        now = 2027 to 1
        assertFalse(repo.seasonalTouches.first())

        // Off-season manual ON in Settings -> stays ON in January and June 2027
        repo.setSeasonalTouches(true)
        assertTrue(repo.seasonalTouches.first())
        now = 2027 to 6
        assertTrue(repo.seasonalTouches.first())

        // Off-season manual OFF in Settings
        repo.setSeasonalTouches(false)
        assertFalse(repo.seasonalTouches.first())

        // next December 2027 -> auto-re-enabled
        now = 2027 to 12
        assertTrue(repo.seasonalTouches.first())
    }

    @Test
    fun `repository auto-disables legacy stored true with null period on Jan 1`() = runBlocking {
        var now = 2027 to 1
        val dataStore = PreferenceDataStoreFactory.createWithPath {
            File(temp.root, "legacy_seasonal_prefs.preferences_pb").toOkioPath()
        }
        // simulate legacy user who had seasonal_touches = true stored before period tracking existed
        dataStore.edit { it[booleanPreferencesKey("seasonal_touches")] = true }

        val repo = UserPreferencesRepositoryImpl(dataStore) { now }
        assertFalse(repo.seasonalTouches.first())

        // in December it is ON by default as well
        now = 2027 to 12
        assertTrue(repo.seasonalTouches.first())
    }

    @Test
    fun `repository tracks seasonal overrides per profile and clears them with profile`() = runBlocking {
        val dataStore = PreferenceDataStoreFactory.createWithPath {
            File(temp.root, "profile_seasonal_prefs.preferences_pb").toOkioPath()
        }
        val repo = UserPreferencesRepositoryImpl(dataStore) { 2027 to 1 }

        // profile 1 turns it ON manually in January
        repo.setSeasonalTouches(true)
        assertTrue(repo.seasonalTouches.first())

        // profile 2 defaults to OFF in January
        repo.setActiveProfileId(2L)
        assertFalse(repo.seasonalTouches.first())

        // profile 2 turns it ON, then clearing profile 2 resets it back to OFF
        repo.setSeasonalTouches(true)
        assertTrue(repo.seasonalTouches.first())
        repo.clearProfilePreferences(2L)
        assertFalse(repo.seasonalTouches.first())
    }
}
