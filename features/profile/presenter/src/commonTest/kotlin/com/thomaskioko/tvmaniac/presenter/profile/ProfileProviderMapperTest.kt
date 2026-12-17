package com.thomaskioko.tvmaniac.presenter.profile

import com.thomaskioko.tvmaniac.accountmanager.api.AuthProviderOption
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileAuthProvider
import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileSyncProvider
import com.thomaskioko.tvmaniac.profile.presenter.toProfileAuthProvider
import com.thomaskioko.tvmaniac.profile.presenter.toProfileSyncProvider
import com.thomaskioko.tvmaniac.profile.presenter.toSyncProviderSource
import io.kotest.matchers.shouldBe
import kotlin.test.Test

internal class ProfileProviderMapperTest {

    @Test
    fun `should map each sync provider source to its profile provider given every source`() {
        SyncProviderSource.entries.map { it.toProfileSyncProvider() } shouldBe
            listOf(ProfileSyncProvider.TRAKT, ProfileSyncProvider.SIMKL)
    }

    @Test
    fun `should map each profile provider to its sync provider source given every provider`() {
        ProfileSyncProvider.entries.map { it.toSyncProviderSource() } shouldBe
            listOf(SyncProviderSource.TRAKT, SyncProviderSource.SIMKL)
    }

    @Test
    fun `should have one profile provider for each sync provider source given both enums`() {
        ProfileSyncProvider.entries.map { it.name } shouldBe SyncProviderSource.entries.map { it.name }
    }

    @Test
    fun `should keep the provider and the label given an auth provider option`() {
        listOf(
            AuthProviderOption(provider = SyncProviderSource.TRAKT, label = "Continue with Trakt"),
            AuthProviderOption(provider = SyncProviderSource.SIMKL, label = "Continue with Simkl"),
        ).map { it.toProfileAuthProvider() } shouldBe listOf(
            ProfileAuthProvider(provider = ProfileSyncProvider.TRAKT, label = "Continue with Trakt"),
            ProfileAuthProvider(provider = ProfileSyncProvider.SIMKL, label = "Continue with Simkl"),
        )
    }
}
