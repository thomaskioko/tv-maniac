package com.thomaskioko.tvmaniac.app.profile

import android.content.Context
import com.thomaskioko.trakt.service.implementation.TraktPlatformBindingContainer
import com.thomaskioko.tvmaniac.core.base.ApplicationContext
import com.thomaskioko.tvmaniac.core.base.SimklApi
import com.thomaskioko.tvmaniac.core.base.TmdbApi
import com.thomaskioko.tvmaniac.core.base.TraktApi
import com.thomaskioko.tvmaniac.simkl.implementation.SimklPlatformBindingContainer
import com.thomaskioko.tvmaniac.tmdb.implementation.TmdbPlatformBindingContainer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

@BindingContainer
@ContributesTo(
    AppScope::class,
    replaces = [TraktPlatformBindingContainer::class, TmdbPlatformBindingContainer::class, SimklPlatformBindingContainer::class],
)
public object ProfileNetworkBindings {
    @Provides
    @SingleIn(AppScope::class)
    public fun catalogEngine(): MockEngine {
        val catalog = profileCatalog()
        return MockEngine { request -> catalog.handle(this, request) }
    }

    @Provides
    @TraktApi
    public fun trakt(engine: MockEngine): HttpClientEngine = engine

    @Provides
    @TmdbApi
    public fun tmdb(engine: MockEngine): HttpClientEngine = engine

    @Provides
    @SimklApi
    public fun simkl(engine: MockEngine): HttpClientEngine = engine

    @Provides
    @IntoSet
    public fun artwork(@ApplicationContext context: Context): Interceptor {
        val jpeg by lazy { context.assets.open("profile-artwork.jpg").use { it.readBytes() } }
        return Interceptor { chain ->
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .header("Content-Type", "image/jpeg")
                .body(jpeg.toResponseBody("image/jpeg".toMediaType()))
                .build()
        }
    }
}
