package com.thomaskioko.tvmaniac.episodedetails.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.intercept.Interceptor
import coil.memory.MemoryCache
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.episodedetails.presenter.EpisodePageModel
import com.thomaskioko.tvmaniac.testtags.episodedetails.EpisodeDetailsTestTags
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlinx.coroutines.Dispatchers
import okio.Buffer
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val IMAGE_URL = "https://image.tmdb.org/t/p/w780/still.jpg"
private const val ROW_KEY = "$IMAGE_URL sized"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EpisodeBackdropLoadingTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var reads = 0

    @After
    fun resetImages() {
        Coil.reset()
    }

    @Test
    fun `should read the image behind the page one time`() {
        useImageCache()

        showBackdrop()

        reads shouldBe 1
    }

    @Test
    fun `should leave the image of the row in the memory cache`() {
        val cache = useImageCache()
        val rowImage = Bitmap.createBitmap(780, 439, Bitmap.Config.ARGB_8888)
        cache[MemoryCache.Key(ROW_KEY)] = MemoryCache.Value(rowImage)

        showBackdrop()

        cache.keys.map { it.key }.shouldContainExactly(ROW_KEY)
        cache[MemoryCache.Key(ROW_KEY)]?.bitmap shouldBeSameInstanceAs rowImage
    }

    private fun showBackdrop() {
        composeTestRule.setContent {
            TvManiacTheme {
                EpisodeBackdrop(page = EpisodePageModel(id = 1, imageUrl = IMAGE_URL))
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag(EpisodeDetailsTestTags.backdrop(1), useUnmergedTree = true).assertExists()
    }

    private fun useImageCache(): MemoryCache {
        val context = composeTestRule.activity
        val cache = MemoryCache.Builder(context).maxSizeBytes(16 * 1024 * 1024).build()
        val image = Buffer().also {
            Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it.outputStream())
        }.readByteString()
        val images = Fetcher.Factory<Uri> { _, options, _ ->
            Fetcher {
                reads++
                SourceResult(ImageSource(Buffer().write(image), options.context), "image/png", DataSource.DISK)
            }
        }
        val keyOfTheSize = Interceptor { chain ->
            chain.proceed(chain.request.newBuilder().memoryCacheKey("${chain.request.data} sized").build())
        }
        Coil.setImageLoader(
            ImageLoader.Builder(context)
                .dispatcher(Dispatchers.Main.immediate)
                .memoryCache(cache)
                .components {
                    add(keyOfTheSize)
                    add(images)
                }
                .build(),
        )

        return cache
    }
}
