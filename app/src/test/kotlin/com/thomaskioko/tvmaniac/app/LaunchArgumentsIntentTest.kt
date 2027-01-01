package com.thomaskioko.tvmaniac.app

import android.app.Application
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_DEEP_LINK
import com.thomaskioko.tvmaniac.launcharguments.LaunchArguments
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
internal class LaunchArgumentsIntentTest {

    @Test
    fun `should read the launch extras and no other extra`() {
        val intent = Intent()
            .putExtra(LaunchArguments.FLAG_OVERRIDES, """{"enable_account_switch":true}""")
            .putExtra(LaunchArguments.STUB_SCENARIO, "search")
            .putExtra(EXTRA_DEEP_LINK, "debug")

        intent.launchArguments() shouldBe mapOf(
            LaunchArguments.FLAG_OVERRIDES to """{"enable_account_switch":true}""",
            LaunchArguments.STUB_SCENARIO to "search",
        )
    }

    @Test
    fun `should read nothing given a start with no launch extras`() {
        Intent().putExtra(EXTRA_DEEP_LINK, "debug").launchArguments().shouldBeEmpty()
    }
}
