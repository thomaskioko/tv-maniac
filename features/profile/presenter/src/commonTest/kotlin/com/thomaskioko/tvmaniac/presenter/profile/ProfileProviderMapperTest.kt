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
    fun `should keep each signed-in provider given Trakt or Simkl is active`() {
        SyncProviderSource.entries.map { it.toProfileSyncProvider() } shouldBe
            listOf(ProfileSyncProvider.Trakt, ProfileSyncProvider.Simkl)
    }

    @Test
    fun `should sign in with the chosen provider given Trakt or Simkl is picked`() {
        ProfileSyncProvider.entries.map { it.toSyncProviderSource() } shouldBe
            listOf(SyncProviderSource.TRAKT, SyncProviderSource.SIMKL)
    }

    @Test
    fun `should keep the sign-in label given the Trakt and Simkl options`() {
        listOf(
            AuthProviderOption(provider = SyncProviderSource.TRAKT, label = "Continue with Trakt"),
            AuthProviderOption(provider = SyncProviderSource.SIMKL, label = "Continue with Simkl"),
        ).map { it.toProfileAuthProvider() } shouldBe listOf(
            ProfileAuthProvider(provider = ProfileSyncProvider.Trakt, label = "Continue with Trakt"),
            ProfileAuthProvider(provider = ProfileSyncProvider.Simkl, label = "Continue with Simkl"),
        )
    }
}
