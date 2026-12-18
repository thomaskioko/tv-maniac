package com.thomaskioko.tvmaniac.presenter.settings

import com.thomaskioko.tvmaniac.accountmanager.api.AuthProviderOption
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.settings.presenter.displayName
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsAuthProvider
import com.thomaskioko.tvmaniac.settings.presenter.model.SettingsSyncProvider
import com.thomaskioko.tvmaniac.settings.presenter.toSettingsAuthProvider
import com.thomaskioko.tvmaniac.settings.presenter.toSettingsSyncProvider
import com.thomaskioko.tvmaniac.settings.presenter.toSyncProviderSource
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class SettingsProviderMapperTest {

    @Test
    fun `should keep each signed-in provider given Trakt or Simkl is active`() {
        SyncProviderSource.entries.map { it.toSettingsSyncProvider() } shouldBe
            listOf(SettingsSyncProvider.TRAKT, SettingsSyncProvider.SIMKL)
    }

    @Test
    fun `should keep the sign-in provider given Trakt or Simkl is picked`() {
        SettingsSyncProvider.entries.map { it.toSyncProviderSource() } shouldBe
            listOf(SyncProviderSource.TRAKT, SyncProviderSource.SIMKL)
    }

    @Test
    fun `should keep the sign-in label given the Trakt and Simkl options`() {
        listOf(
            AuthProviderOption(provider = SyncProviderSource.TRAKT, label = "Continue with Trakt"),
            AuthProviderOption(provider = SyncProviderSource.SIMKL, label = "Continue with Simkl"),
        ).map { it.toSettingsAuthProvider() } shouldBe listOf(
            SettingsAuthProvider(provider = SettingsSyncProvider.TRAKT, label = "Continue with Trakt"),
            SettingsAuthProvider(provider = SettingsSyncProvider.SIMKL, label = "Continue with Simkl"),
        )
    }

    @Test
    fun `should keep the entry name given each signed-in provider`() {
        SyncProviderSource.entries.map { it.toSettingsSyncProvider().name } shouldBe SyncProviderSource.entries.map { it.name }
    }

    @Test
    fun `should show the provider name given Trakt or Simkl is active`() {
        SettingsSyncProvider.entries.map { it.displayName } shouldBe listOf("Trakt", "Simkl")
    }
}
