package com.thomaskioko.tvmaniac.datastore.implemetation

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import app.cash.turbine.test
import com.thomaskioko.tvmaniac.datastore.api.AppTheme
import com.thomaskioko.tvmaniac.datastore.api.EpisodeCardStyle
import com.thomaskioko.tvmaniac.datastore.api.ListStyle
import com.thomaskioko.tvmaniac.datastore.implementation.DefaultDatastoreRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test

internal class DatastoreRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private var preferencesScope: CoroutineScope = CoroutineScope(testDispatcher + Job())
    private val testFile = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "datastore-test-${Random.nextLong()}.preferences_pb"
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = null,
        migrations = emptyList(),
        scope = preferencesScope,
        produceFile = { testFile },
    )

    private val repository = DefaultDatastoreRepository(
        coroutineScope = preferencesScope,
        dataStore = dataStore,
    )

    @AfterTest
    fun deleteDataStore() {
        preferencesScope.cancel()
        FileSystem.SYSTEM.delete(testFile, mustExist = false)
    }

    @Test
    fun default_theme_is_emitted() = runTest {
        repository.observeTheme().test { awaitItem() shouldBe AppTheme.SYSTEM_THEME }
    }

    @Test
    fun when_theme_is_changed_correct_value_is_set() = runTest {
        repository.observeTheme().test {
            repository.saveTheme(AppTheme.DARK_THEME)
            awaitItem() shouldBe AppTheme.SYSTEM_THEME // Default theme
            awaitItem() shouldBe AppTheme.DARK_THEME
        }
    }

    @Test
    fun `should emit terminal theme when updated`() = runTest {
        repository.observeTheme().test {
            repository.saveTheme(AppTheme.TERMINAL_THEME)
            awaitItem() shouldBe AppTheme.SYSTEM_THEME
            awaitItem() shouldBe AppTheme.TERMINAL_THEME
        }
    }

    @Test
    fun `should emit aqua theme when updated`() = runTest {
        repository.observeTheme().test {
            repository.saveTheme(AppTheme.AQUA_THEME)
            awaitItem() shouldBe AppTheme.SYSTEM_THEME
            awaitItem() shouldBe AppTheme.AQUA_THEME
        }
    }

    @Test
    fun `should save overwrite and clear premium override given round trip`() = runTest {
        repository.observeAccountType().test {
            awaitItem() shouldBe null

            repository.saveAccountType("Premium")
            awaitItem() shouldBe "Premium"

            repository.saveAccountType("Free")
            awaitItem() shouldBe "Free"

            repository.saveAccountType(null)
            awaitItem() shouldBe null
        }
    }

    @Test
    fun `should emit disabled quick rate given nothing has been saved`() = runTest {
        repository.observeQuickRateEnabled().test { awaitItem() shouldBe false }
    }

    @Test
    fun `should emit enabled quick rate when updated`() = runTest {
        repository.observeQuickRateEnabled().test {
            repository.saveQuickRateEnabled(true)
            awaitItem() shouldBe false
            awaitItem() shouldBe true
        }
    }

    @Test
    fun `should emit disabled custom watch date given nothing has been saved`() = runTest {
        repository.observeCustomWatchDateEnabled().test { awaitItem() shouldBe false }
    }

    @Test
    fun `should emit enabled custom watch date when updated`() = runTest {
        repository.observeCustomWatchDateEnabled().test {
            repository.saveCustomWatchDateEnabled(true)
            awaitItem() shouldBe false
            awaitItem() shouldBe true
        }
    }

    @Test
    fun `should emit the detailed card style given nothing has been saved`() = runTest {
        repository.observeEpisodeCardStyle().first() shouldBe EpisodeCardStyle.DETAILED
    }

    @Test
    fun `should emit the saved card style given one has been saved`() = runTest {
        repository.saveEpisodeCardStyle(EpisodeCardStyle.POSTER)

        repository.observeEpisodeCardStyle().first() shouldBe EpisodeCardStyle.POSTER
    }

    @Test
    fun `should emit the detailed card style given the saved one is not known`() = runTest {
        dataStore.edit { it[DefaultDatastoreRepository.KEY_EPISODE_CARD_STYLE] = "MOSAIC" }

        repository.observeEpisodeCardStyle().first() shouldBe EpisodeCardStyle.DETAILED
    }

    @Test
    fun `should emit header motion enabled given nothing has been saved`() = runTest {
        repository.observeHeaderMotionEnabled().first() shouldBe true
    }

    @Test
    fun `should emit header motion disabled given it has been saved as off`() = runTest {
        repository.saveHeaderMotionEnabled(false)

        repository.observeHeaderMotionEnabled().first() shouldBe false
    }

    @Test
    fun `should emit grid cast list style given nothing has been saved`() = runTest {
        repository.observeCastListStyle().test { awaitItem() shouldBe ListStyle.GRID }
    }

    @Test
    fun `should keep the library list style given the cast list style is saved`() = runTest {
        repository.saveCastListStyle(ListStyle.LIST)

        repository.observeCastListStyle().first() shouldBe ListStyle.LIST
        repository.observeListStyle().first() shouldBe ListStyle.GRID
    }

    @Test
    fun `should keep the cast list style given the library list style is saved`() = runTest {
        repository.saveListStyle(ListStyle.LIST)

        repository.observeListStyle().first() shouldBe ListStyle.LIST
        repository.observeCastListStyle().first() shouldBe ListStyle.GRID
    }

    @Test
    fun `should emit no widget theme given nothing has been saved`() = runTest {
        repository.observeWidgetTheme().test { awaitItem() shouldBe null }
    }

    @Test
    fun `should clear the widget theme given it is saved as null`() = runTest {
        repository.observeWidgetTheme().test {
            awaitItem() shouldBe null

            repository.saveWidgetTheme(AppTheme.CRIMSON_THEME)
            awaitItem() shouldBe AppTheme.CRIMSON_THEME

            repository.saveWidgetTheme(null)
            awaitItem() shouldBe null
        }
    }

    @Test
    fun `should report onboarding as not completed given nothing has been saved`() = runTest {
        repository.getOnboardingCompleted() shouldBe false
        repository.observeOnboardingCompleted().first() shouldBe false
    }

    @Test
    fun `should emit onboarding as completed given it is saved`() = runTest {
        repository.observeOnboardingCompleted().test {
            awaitItem() shouldBe false

            repository.setOnboardingCompleted(true)
            awaitItem() shouldBe true
        }
        repository.getOnboardingCompleted() shouldBe true
    }

    @Test
    fun `should emit the saved usage sharing choice given the default is off`() = runTest {
        repository.observeUsageSharingEnabled().test {
            awaitItem() shouldBe false

            repository.setUsageSharingEnabled(true)
            awaitItem() shouldBe true
        }
    }

    @Test
    fun `should emit no seen highlights given nothing has been saved`() = runTest {
        repository.observeSeenHighlights().first() shouldBe null
    }

    @Test
    fun `should emit an empty set of seen highlights given an empty set is saved`() = runTest {
        repository.saveSeenHighlights(emptySet())

        repository.observeSeenHighlights().first() shouldBe emptySet()
    }

    @Test
    fun `should emit the saved seen highlights given highlights are saved`() = runTest {
        repository.saveSeenHighlights(setOf("Meet the cast | Tap a person to see their other shows."))

        repository.observeSeenHighlights().first() shouldBe setOf("Meet the cast | Tap a person to see their other shows.")
    }

    @Test
    fun `should emit enabled What's New given nothing has been saved`() = runTest {
        repository.observeWhatsNewEnabled().first() shouldBe true
    }

    @Test
    fun `should emit disabled What's New given false is saved`() = runTest {
        repository.saveWhatsNewEnabled(false)

        repository.observeWhatsNewEnabled().first() shouldBe false
    }
}
