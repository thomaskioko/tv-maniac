package com.thomaskioko.tvmaniac.testing.di

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.thomaskioko.tvmaniac.data.user.testing.FakeUserRepository
import com.thomaskioko.tvmaniac.lists.testing.FakeListRepository
import com.thomaskioko.tvmaniac.locale.testing.FakeLocaleProvider
import com.thomaskioko.tvmaniac.oauth.testing.FakeOAuthLauncher
import com.thomaskioko.tvmaniac.presenter.root.RootPresenter
import com.thomaskioko.tvmaniac.subscription.api.SubscriptionFeature
import com.thomaskioko.tvmaniac.subscription.implementation.DefaultSubscriptionManager
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeActivitySyncRepository
import com.thomaskioko.tvmaniac.syncactivity.testing.FakeTraktActivityRepository
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test

internal class TestJvmGraphTest {

    @Test
    fun `should provide fake OAuthLauncher`() = runTestWithGraph { graph ->
        graph.oAuthLauncher.shouldBeInstanceOf<FakeOAuthLauncher>()
    }

    @Test
    fun `should provide fake LocaleProvider`() = runTestWithGraph { graph ->
        graph.localeProvider.shouldBeInstanceOf<FakeLocaleProvider>()
    }

    @Test
    fun `should provide fake ListRepository`() = runTestWithGraph { graph ->
        graph.listRepository.shouldBeInstanceOf<FakeListRepository>()
    }

    @Test
    fun `should provide fake ActivitySyncRepository`() = runTestWithGraph { graph ->
        graph.activitySyncRepository.shouldBeInstanceOf<FakeActivitySyncRepository>()
    }

    @Test
    fun `should provide fake TraktActivityRepository`() = runTestWithGraph { graph ->
        graph.traktActivityRepository.shouldBeInstanceOf<FakeTraktActivityRepository>()
    }

    @Test
    fun `should serve the user profile from the test fake given a graph built for tests`() = runTestWithGraph { graph ->
        graph.userRepository.shouldBeInstanceOf<FakeUserRepository>()
    }

    @Test
    fun `should return the same Trakt sign-in fake given both accessors on one test graph`() = runTestWithGraph { graph ->
        graph.oAuthRepository shouldBeSameInstanceAs graph.fakeTraktAuthRepository
    }

    @Test
    fun `should resolve RootPresenter factory`() = runTestWithGraph { graph ->
        val lifecycle = LifecycleRegistry().apply { resume() }
        val componentContext = DefaultComponentContext(lifecycle = lifecycle)
        val presenter = graph.rootPresenterFactory(componentContext)

        presenter.shouldBeInstanceOf<RootPresenter>()

        // Tear down the lifecycle before the test exits so presenter-internal
        // coroutines that were launched on `Dispatchers.Main` complete before
        // `runTestWithGraph`'s `Dispatchers.resetMain()` fires.
        lifecycle.destroy()
        advanceUntilIdle()
    }

    @Test
    fun `should resolve NavDestinations set`() = runTestWithGraph { graph ->
        graph.navDestinations.shouldBeInstanceOf<Set<*>>()
    }

    @Test
    fun `should resolve the production DefaultSubscriptionManager binding`() = runTestWithGraph { graph ->
        graph.subscriptionManager.shouldBeInstanceOf<DefaultSubscriptionManager>()
    }

    @Test
    fun `should grant access to every premium feature given the paywall flag defaults to off`() = runTestWithGraph { graph ->
        SubscriptionFeature.entries.forEach { feature ->
            graph.subscriptionManager.observeAccess(feature).test {
                awaitItem() shouldBe true
            }
        }
    }
}
