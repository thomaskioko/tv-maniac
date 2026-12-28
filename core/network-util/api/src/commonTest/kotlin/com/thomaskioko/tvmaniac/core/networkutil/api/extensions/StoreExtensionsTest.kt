package com.thomaskioko.tvmaniac.core.networkutil.api.extensions

import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.AuthenticationException
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.mobilenativefoundation.store.store5.FetcherResult
import kotlin.test.Test

internal class StoreExtensionsTest {

    @Test
    fun `should count as reported given the request needs a sign in`() = runTest {
        val fetcher = apiFetcher<String, String> { ApiResponse.Unauthenticated }

        val result = fetcher("key").first()

        val error = result.shouldBeInstanceOf<FetcherResult.Error.Exception>().error
        error.shouldBeInstanceOf<AuthenticationException>().isReported shouldBe true
    }
}
