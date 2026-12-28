package com.thomaskioko.tvmaniac.app.test

import android.app.Application
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.matchers.shouldBe
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
internal class CrashReportingManifestTest {

    @Test
    fun `should keep crash reports off at startup given a debug build`() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val metaData = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA).metaData

        metaData.getBoolean("firebase_crashlytics_collection_enabled", true) shouldBe false
    }
}
