package com.thomaskioko.tvmaniac.compose.components

import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import coil.Coil
import coil.ImageLoader
import coil.intercept.Interceptor
import coil.request.CachePolicy
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.size.Dimension
import coil.size.Size
import com.thomaskioko.tvmaniac.compose.theme.AmberTvManiacColorScheme
import com.thomaskioko.tvmaniac.compose.theme.LocalBackgroundTheme
import com.thomaskioko.tvmaniac.compose.theme.TvManiacColorScheme
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.PageTint
import com.thomaskioko.tvmaniac.core.theme.api.PageTintPicker
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
internal class TintedPageTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var appTheme by mutableStateOf(Theme.DARK_THEME)
    private var imageUrl by mutableStateOf<String?>(newImageUrl())
    private var isOpen by mutableStateOf(true)

    private lateinit var themeColors: ColorScheme
    private lateinit var pageColors: ColorScheme
    private lateinit var appColors: TvManiacColorScheme
    private var surfaceOfTheApp = Color.Unspecified
    private val drawnBackgrounds = mutableListOf<Color>()

    @After
    fun tearDown() {
        Coil.reset()
    }

    @Test
    fun `should tint the background and the surfaces given an image`() {
        showImage(composeTestRule.activity, Color.Blue)
        appTheme = Theme.AMBER_THEME

        setPage()

        val tint = tintOf(Color.Blue, isDark = true)
        waitForTint(tint)
        val surface = Color(tint.surface)
        pageColors.surface shouldBe surface
        pageColors.surfaceVariant shouldBe Color(tint.surfaceVariant)
        pageColors.surfaceContainer shouldBe surface
        pageColors.surfaceContainerHigh shouldBe surface
        pageColors.surfaceContainerHighest shouldBe surface
        pageColors.surfaceContainerLow shouldBe surface
        pageColors.surfaceContainerLowest shouldBe Color(tint.background)
        pageColors.surfaceDim shouldBe Color(tint.background)
        pageColors.surfaceBright shouldBe surface
        appColors.material shouldBe pageColors
        surfaceOfTheApp shouldBe surface
    }

    @Test
    fun `should keep the accent and text colors of the theme given a tint`() {
        showImage(composeTestRule.activity, Color.Blue)
        appTheme = Theme.AMBER_THEME

        setPage()
        waitForTint(tintOf(Color.Blue, isDark = true))

        pageColors.primary shouldBe themeColors.primary
        pageColors.secondary shouldBe themeColors.secondary
        pageColors.onPrimary shouldBe themeColors.onPrimary
        pageColors.onSecondary shouldBe themeColors.onSecondary
        pageColors.onBackground shouldBe themeColors.onBackground
        pageColors.onSurface shouldBe themeColors.onSurface
        pageColors.onSurfaceVariant shouldBe themeColors.onSurfaceVariant
        pageColors.outline shouldBe themeColors.outline
        pageColors.surfaceTint shouldBe themeColors.surfaceTint
        appColors.accent shouldBe AmberTvManiacColorScheme.accent
    }

    @Test
    fun `should pick the tint away from the main thread given an image`() {
        showImage(composeTestRule.activity, Color.Blue)
        val pickedOnMain = AtomicReference<Boolean?>(null)

        setPage { pixels, isDark ->
            pickedOnMain.set(Looper.getMainLooper().isCurrentThread)
            PageTintPicker.pick(pixels, isDark)
        }

        composeTestRule.waitUntil(TIMEOUT) { pickedOnMain.get() != null }
        pickedOnMain.get() shouldBe false
    }

    @Test
    fun `should ask for a small image with readable pixels outside the memory cache given an image`() {
        val asked = AtomicReference<Pair<ImageRequest, Size>?>(null)
        Coil.setImageLoader(
            ImageLoader.Builder(composeTestRule.activity)
                .components {
                    add(
                        Interceptor { chain ->
                            asked.set(chain.request to chain.size)
                            ErrorResult(null, chain.request, IllegalStateException("No image"))
                        },
                    )
                }
                .build(),
        )

        setPage()

        composeTestRule.waitUntil(TIMEOUT) { asked.get() != null }
        val (request, size) = asked.get()!!
        request.allowHardware shouldBe false
        request.memoryCachePolicy shouldBe CachePolicy.DISABLED
        size shouldBe Size(Dimension(48), Dimension(72))
    }

    @Test
    fun `should keep the background of the theme given the image fails to load`() {
        showImage(composeTestRule.activity, Color.Blue, fails = true)

        setPage()

        pageColors.background shouldBe themeColors.background
        pageColors.surface shouldBe themeColors.surface
        pageColors.surfaceContainer shouldBe themeColors.surfaceContainer
    }

    @Test
    fun `should keep the background of the theme given no image`() {
        showImage(composeTestRule.activity, Color.Blue)
        imageUrl = null

        setPage()

        pageColors.background shouldBe themeColors.background
        pageColors.surfaceContainerHigh shouldBe themeColors.surfaceContainerHigh
    }

    @Test
    fun `should go back to the theme given a new image that fails to load`() {
        showImage(composeTestRule.activity, Color.Blue)
        setPage()
        waitForTint(tintOf(Color.Blue, isDark = true))

        showImage(composeTestRule.activity, Color.Blue, fails = true)
        imageUrl = newImageUrl()
        composeTestRule.waitForIdle()

        pageColors.background shouldBe themeColors.background
    }

    @Test
    fun `should fade the tint in given an image that loads`() {
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Blue, loaded = loaded)
        setPage()
        val tinted = Color(tintOf(Color.Blue, isDark = true).background)

        composeTestRule.mainClock.autoAdvance = false
        loaded.complete(Unit)
        advanceUntilTheFadeStarts()
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE)

        pageColors.background shouldNotBe themeColors.background
        pageColors.background shouldNotBe tinted
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE * 2)
        pageColors.background shouldBe tinted
    }

    @Test
    fun `should show the tint at once given reduced motion`() {
        Settings.Global.putFloat(composeTestRule.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Blue, loaded = loaded)
        setPage()

        composeTestRule.mainClock.autoAdvance = false
        loaded.complete(Unit)
        advanceUntilTheFadeStarts()

        pageColors.background shouldBe Color(tintOf(Color.Blue, isDark = true).background)
    }

    @Test
    fun `should show a saved tint at once given the page opens again`() {
        showImage(composeTestRule.activity, Color.Blue)
        setPage()
        val tint = tintOf(Color.Blue, isDark = true)
        waitForTint(tint)
        isOpen = false
        composeTestRule.waitForIdle()

        showImage(composeTestRule.activity, Color.Blue, loaded = CompletableDeferred())
        drawnBackgrounds.clear()
        isOpen = true
        composeTestRule.waitForIdle()

        drawnBackgrounds.toSet() shouldBe setOf(Color(tint.background))
    }

    @Test
    fun `should move to the tint of the other mode given the theme changes`() {
        showImage(composeTestRule.activity, Color.Blue)
        setPage()
        waitForTint(tintOf(Color.Blue, isDark = true))

        appTheme = Theme.LIGHT_THEME

        waitForTint(tintOf(Color.Blue, isDark = false))
        pageColors.onBackground shouldBe themeColors.onBackground
    }

    @Test
    fun `should show the light theme at once given an open dark page changes to light`() {
        checkThemeChange(from = Theme.DARK_THEME, to = Theme.LIGHT_THEME)
    }

    @Test
    fun `should show the dark theme at once given an open light page changes to dark`() {
        checkThemeChange(from = Theme.LIGHT_THEME, to = Theme.DARK_THEME)
    }

    @Test
    fun `should show the saved tint at once given the theme changes back`() {
        showImage(composeTestRule.activity, Color.Blue)
        setPage()
        val tint = tintOf(Color.Blue, isDark = true)
        waitForTint(tint)
        appTheme = Theme.LIGHT_THEME
        waitForTint(tintOf(Color.Blue, isDark = false))
        drawnBackgrounds.clear()

        appTheme = Theme.DARK_THEME
        composeTestRule.waitForIdle()

        drawnBackgrounds.toSet() shouldBe setOf(Color(tint.background))
    }

    @Test
    fun `should keep the present tint without a redraw until it loads given a new image`() {
        showImage(composeTestRule.activity, Color.Blue)
        setPage()
        val tint = tintOf(Color.Blue, isDark = true)
        waitForTint(tint)
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Red, loaded = loaded)
        drawnBackgrounds.clear()

        imageUrl = newImageUrl()
        composeTestRule.waitForIdle()

        pageColors.background shouldBe Color(tint.background)
        drawnBackgrounds shouldBe emptyList()
        loaded.complete(Unit)
        waitForTint(tintOf(Color.Red, isDark = true))
    }

    @Test
    fun `should stop redrawing the page given the fade ends`() {
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Blue, loaded = loaded)
        setPage()
        composeTestRule.mainClock.autoAdvance = false
        loaded.complete(Unit)
        advanceUntilTheFadeStarts()
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE * 3)
        pageColors.background shouldBe Color(tintOf(Color.Blue, isDark = true).background)
        val redraws = drawnBackgrounds.size

        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE * 10)

        drawnBackgrounds.size shouldBe redraws
    }

    @Test
    fun `should give the pills the colors of the tint given an image`() {
        showImage(composeTestRule.activity, Color.Blue)

        setPage()

        val tint = tintOf(Color.Blue, isDark = true)
        waitForTint(tint)
        appColors.pill shouldBe Color(tint.pill)
        appColors.onPill shouldBe Color(tint.onPill)
    }

    @Test
    fun `should give the pills no colors given an image that still loads`() {
        showImage(composeTestRule.activity, Color.Blue, loaded = CompletableDeferred())

        setPage()

        appColors.pill shouldBe null
        appColors.onPill shouldBe null
    }

    @Test
    fun `should fade the pill colors in from a light color given an image that loads`() {
        appTheme = Theme.LIGHT_THEME
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Blue, loaded = loaded)
        setPage()
        val tint = tintOf(Color.Blue, isDark = false)

        composeTestRule.mainClock.autoAdvance = false
        loaded.complete(Unit)
        advanceUntilTheFadeStarts()
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE)

        val pill = appColors.pill!!
        pill shouldNotBe Color(tint.pill)
        pill.alpha shouldBe 1f
        pill.luminance() shouldBeGreaterThan Color(tint.pill).luminance()
        pill.luminance() shouldBeLessThan themeColors.background.luminance()
        appColors.onPill shouldNotBe Color(tint.onPill)
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE * 2)
        appColors.pill shouldBe Color(tint.pill)
        appColors.onPill shouldBe Color(tint.onPill)
    }

    private fun setPage(pickTint: (IntArray, Boolean) -> PageTint? = PageTintPicker::pick) {
        composeTestRule.setContent {
            TvManiacTheme(appTheme = appTheme) {
                themeColors = MaterialTheme.colorScheme
                if (isOpen) {
                    TintedPage(imageUrl = imageUrl, pickTint = pickTint) { Page() }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    @Composable
    private fun Page() {
        pageColors = MaterialTheme.colorScheme
        appColors = TvManiacTheme.colorScheme
        surfaceOfTheApp = LocalBackgroundTheme.current.color
        drawnBackgrounds += MaterialTheme.colorScheme.background
    }

    private fun checkThemeChange(from: Theme, to: Theme) {
        appTheme = from
        showImage(composeTestRule.activity, Color.Blue)
        setPage()
        waitForTint(tintOf(Color.Blue, isDark = from.isDark))
        val loaded = CompletableDeferred<Unit>()
        showImage(composeTestRule.activity, Color.Blue, loaded = loaded)
        drawnBackgrounds.clear()

        appTheme = to
        composeTestRule.waitForIdle()

        drawnBackgrounds.toSet() shouldBe setOf(themeColors.background)
        composeTestRule.mainClock.autoAdvance = false
        loaded.complete(Unit)
        advanceUntilTheFadeStarts()
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE)
        val tinted = Color(tintOf(Color.Blue, isDark = to.isDark).background)
        pageColors.background shouldNotBe themeColors.background
        pageColors.background shouldNotBe tinted
        composeTestRule.mainClock.advanceTimeBy(HALF_OF_THE_FADE * 2)
        pageColors.background shouldBe tinted
    }

    private fun waitForTint(tint: PageTint) {
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(TIMEOUT) { pageColors.background == Color(tint.background) }
        composeTestRule.waitForIdle()
    }

    private fun advanceUntilTheFadeStarts() {
        composeTestRule.waitUntil(TIMEOUT) {
            composeTestRule.mainClock.advanceTimeByFrame()
            pageColors.background != themeColors.background
        }
    }

    private fun tintOf(color: Color, isDark: Boolean): PageTint = PageTintPicker.pick(intArrayOf(color.toArgb()), isDark)!!

    private fun newImageUrl(): String = "https://image.test/${UUID.randomUUID()}.jpg"

    private companion object {
        private const val TIMEOUT = 5_000L
        private const val HALF_OF_THE_FADE = 150L
    }
}
