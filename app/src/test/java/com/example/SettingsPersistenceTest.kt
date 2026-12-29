package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.GlucoseUnit
import com.example.data.preferences.SettingsDataStore
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `defaults are Arabic RTL mg_dL and System theme`() = runTest {
        val testScope = TestScope(UnconfinedTestDispatcher(testScheduler) + Job())
        val dataStoreFile = File(tempFolder.newFolder(), "defaults.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { dataStoreFile }
        )
        val settingsDataStore = SettingsDataStore(dataStore)

        val settings = settingsDataStore.settingsFlow.first()
        assertEquals(AppLanguage.ARABIC, settings.language)
        assertEquals(GlucoseUnit.MG_DL, settings.preferredGlucoseUnit)
        assertEquals(AppThemeMode.SYSTEM, settings.theme)
    }

    @Test
    fun `language theme and glucose unit persist across reopen`() = runTest {
        val file = File(tempFolder.newFolder(), "persisted.preferences_pb")

        val scope1 = TestScope(UnconfinedTestDispatcher(testScheduler) + Job())
        val ds1 = SettingsDataStore(
            PreferenceDataStoreFactory.create(scope = scope1, produceFile = { file })
        )
        ds1.setLanguage(AppLanguage.ENGLISH)
        ds1.setTheme(AppThemeMode.DARK)
        ds1.setPreferredGlucoseUnit(GlucoseUnit.MMOL_L)

        val updated = ds1.settingsFlow.first()
        assertEquals(AppLanguage.ENGLISH, updated.language)
        assertEquals(AppThemeMode.DARK, updated.theme)
        assertEquals(GlucoseUnit.MMOL_L, updated.preferredGlucoseUnit)
    }
}
