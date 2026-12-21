package com.thomaskioko.tvmaniac.oauth.implementation

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.content.pm.Signature
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thomaskioko.tvmaniac.accountmanager.api.AuthClientConfig
import com.thomaskioko.tvmaniac.accountmanager.api.AuthError
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.logger.fixture.FakeLogger
import com.thomaskioko.tvmaniac.oauth.testing.FakeAuthStateHolder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.openid.appauth.AuthorizationException.GeneralErrors
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

@RunWith(AndroidJUnit4::class)
internal class AndroidOAuthLauncherTest {

    private val authStateHolder = FakeAuthStateHolder()
    private val logger = FakeLogger()
    private val authClientConfigs: Map<SyncProviderSource, AuthClientConfig> =
        SyncProviderSource.entries.associateWith { TestAuthClientConfig(it) }

    @Test
    fun `should send a failed sign-in to the provider that was open given the activity is created again`() = runTest {
        installBrowser()
        val (controller, launcher) = newLauncher()
        launcher.register()
        launcher.launch(authClientConfigs.getValue(SyncProviderSource.TRAKT))
        val requestCode = controller.signInRequestCode()

        val (restoredController, restoredLauncher) = newLauncher(saveState(controller))
        restoredLauncher.register()
        restoredController.start()
        restoredController.returnFromSignIn(requestCode, GeneralErrors.NETWORK_ERROR.toIntent())
        runCurrent()

        authStateHolder.authError(SyncProviderSource.TRAKT).first() shouldBe AuthError.OAuthFailed
        authStateHolder.authError(SyncProviderSource.SIMKL).first().shouldBeNull()
    }

    @Test
    fun `should send nothing given the activity is created again after a result was handled`() = runTest {
        installBrowser()
        val (controller, launcher) = newLauncher()
        launcher.register()
        launcher.launch(authClientConfigs.getValue(SyncProviderSource.TRAKT))
        launcher.handleResult(failedResult())
        runCurrent()
        authStateHolder.setAuthError(SyncProviderSource.TRAKT, null)

        restoredLauncher(saveState(controller)).handleResult(failedResult())
        runCurrent()

        authStateHolder.authError(SyncProviderSource.TRAKT).first().shouldBeNull()
        authStateHolder.authError(SyncProviderSource.SIMKL).first().shouldBeNull()
    }

    @Test
    fun `should keep a new sign-in given a result is still being handled`() = runTest {
        installBrowser()
        val (controller, launcher) = newLauncher()
        launcher.register()
        launcher.launch(authClientConfigs.getValue(SyncProviderSource.TRAKT))
        launcher.handleResult(failedResult())
        launcher.launch(authClientConfigs.getValue(SyncProviderSource.SIMKL))
        runCurrent()

        authStateHolder.authError(SyncProviderSource.TRAKT).first() shouldBe AuthError.OAuthFailed
        restoredLauncher(saveState(controller)).handleResult(failedResult())
        runCurrent()

        authStateHolder.authError(SyncProviderSource.SIMKL).first() shouldBe AuthError.OAuthFailed
    }

    @Test
    fun `should report a cancelled sign-in given the result is empty`() = runTest {
        installBrowser()
        val (controller, launcher) = newLauncher()
        launcher.register()
        controller.start()
        launcher.launch(authClientConfigs.getValue(SyncProviderSource.SIMKL))

        controller.returnFromSignIn(controller.signInRequestCode(), data = null)
        runCurrent()

        authStateHolder.authError(SyncProviderSource.SIMKL).first() shouldBe AuthError.OAuthCancelled
    }

    @Test
    fun `should send nothing given the result is empty and no sign-in is open`() = runTest {
        val (_, launcher) = newLauncher()
        launcher.register()

        launcher.handleResult(null)
        runCurrent()

        authStateHolder.authError(SyncProviderSource.TRAKT).first().shouldBeNull()
        authStateHolder.authError(SyncProviderSource.SIMKL).first().shouldBeNull()
    }

    @Test
    fun `should report no browser and keep no sign-in given no browser is installed`() = runTest {
        val (controller, launcher) = newLauncher()
        launcher.register()

        launcher.launch(authClientConfigs.getValue(SyncProviderSource.TRAKT))
        runCurrent()

        authStateHolder.authError(SyncProviderSource.TRAKT).first() shouldBe AuthError.NoBrowserAvailable
        authStateHolder.setAuthError(SyncProviderSource.TRAKT, null)

        restoredLauncher(saveState(controller)).handleResult(failedResult())
        runCurrent()

        authStateHolder.authError(SyncProviderSource.TRAKT).first().shouldBeNull()
    }

    private fun TestScope.newLauncher(
        savedState: Bundle? = null,
    ): Pair<ActivityController<ComponentActivity>, AndroidOAuthLauncher> {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).create(savedState)
        val launcher = AndroidOAuthLauncher(
            activity = controller.get(),
            authStateHolder = authStateHolder,
            authClientConfigs = authClientConfigs,
            logger = logger,
            coroutineScope = backgroundScope,
        )
        return controller to launcher
    }

    private fun TestScope.restoredLauncher(savedState: Bundle): AndroidOAuthLauncher =
        newLauncher(savedState).second.also { it.register() }

    private fun ActivityController<ComponentActivity>.signInRequestCode(): Int =
        shadowOf(get()).nextStartedActivityForResult.requestCode

    private fun ActivityController<ComponentActivity>.returnFromSignIn(requestCode: Int, data: Intent?) {
        get().activityResultRegistry.dispatchResult(requestCode, Activity.RESULT_CANCELED, data) shouldBe true
    }

    private fun saveState(controller: ActivityController<ComponentActivity>): Bundle =
        Bundle().also { controller.saveInstanceState(it) }

    private fun failedResult() = OAuthActivityResultContract.Result(response = null, exception = GeneralErrors.NETWORK_ERROR)

    private fun installBrowser() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val browserIntent = Intent(Intent.ACTION_VIEW)
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setData(Uri.fromParts("http", "", null))
        val browserFilter = IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addDataScheme("http")
            addDataScheme("https")
        }
        val resolveInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = BROWSER_PACKAGE
                name = "BrowserActivity"
            }
            filter = browserFilter
        }
        val packageManager = shadowOf(application.packageManager)
        packageManager.addResolveInfoForIntent(browserIntent, resolveInfo)
        packageManager.installPackage(
            PackageInfo().apply {
                packageName = BROWSER_PACKAGE
                signatures = arrayOf(Signature("0102"))
            },
        )
    }

    private class TestAuthClientConfig(override val provider: SyncProviderSource) : AuthClientConfig {
        override val clientId: String = "client-${provider.name}"
        override val clientSecret: String = "secret"
        override val redirectUri: String = "tvmaniac://callback"
        override val authorizationEndpoint: String = "https://example.com/authorize"
        override val tokenEndpoint: String = "https://example.com/token"
        override val scopes: List<String> = emptyList()
    }

    private companion object {
        private const val BROWSER_PACKAGE = "com.example.browser"
    }
}
