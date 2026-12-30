package com.thomaskioko.tvmaniac.app

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.thomaskioko.tvmaniac.app.test.TvManiacTestApplication
import com.thomaskioko.tvmaniac.core.deeplink.api.DeepLink
import com.thomaskioko.tvmaniac.core.notifications.api.EpisodeNotification
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationIconProvider
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_FROM_NOTIFICATION
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_SEASON_NUMBER
import com.thomaskioko.tvmaniac.core.notifications.api.NotificationManager.Companion.EXTRA_SHOW_ID
import com.thomaskioko.tvmaniac.core.notifications.implementation.AndroidNotificationManager
import com.thomaskioko.tvmaniac.core.notifications.implementation.EpisodeNotificationReceiver
import com.thomaskioko.tvmaniac.testing.integration.ui.wrappedIntent
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.seconds

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = TvManiacTestApplication::class)
internal class EpisodeNotificationTapTest {

    private val application = ApplicationProvider.getApplicationContext<TvManiacTestApplication>()
    private val systemNotifications = application.getSystemService(NotificationManager::class.java)

    private val notificationManager by lazy {
        AndroidNotificationManager(
            context = application,
            notificationIconProvider = object : NotificationIconProvider {
                override val smallIconResId: Int = android.R.drawable.ic_popup_reminder
                override val debugIconResId: Int = android.R.drawable.ic_popup_reminder
            },
            dateTimeProvider = application.graph.dateTimeProvider,
            logger = application.graph.logger,
        )
    }

    @Test
    fun `should open the episode given its notification is tapped`() = runTest {
        notificationManager.scheduleNotification(notification(id = FIRST_ID, episodeNumber = 2))

        linkOfTap(FIRST_ID) shouldBe episodeLink(episodeNumber = 2)
    }

    @Test
    fun `should open its own episode given two notifications of one show`() = runTest {
        notificationManager.scheduleNotification(notification(id = FIRST_ID, episodeNumber = 2))
        notificationManager.scheduleNotification(notification(id = SECOND_ID, episodeNumber = 3))

        linkOfTap(FIRST_ID) shouldBe episodeLink(episodeNumber = 2)
        linkOfTap(SECOND_ID) shouldBe episodeLink(episodeNumber = 3)
    }

    @Test
    fun `should open the show given a notification with no episode number`() {
        val intentOfAnEarlierVersion = Intent()
            .putExtra(EXTRA_FROM_NOTIFICATION, true)
            .putExtra(EXTRA_SHOW_ID, SHOW_ID)
            .putExtra("season_id", 5L)
            .putExtra(EXTRA_SEASON_NUMBER, 1L)

        intentOfAnEarlierVersion.notificationDeepLink() shouldBe DeepLink.ShowDetails(showId = SHOW_ID)
    }

    @Test
    fun `should open nothing given the app is not opened from a notification`() {
        Intent().putExtra(EXTRA_SHOW_ID, SHOW_ID).notificationDeepLink() shouldBe null
    }

    @Test
    fun `should show and open the episode given a notification stored by an earlier version fires`() {
        application.getSharedPreferences("episode_notifications", Context.MODE_PRIVATE).edit {
            putString(
                "pending_notifications",
                """[{"id":$FIRST_ID,"showId":$SHOW_ID,"seasonId":5,"showName":"Show","episodeTitle":"Episode",""" +
                    """"seasonNumber":1,"episodeNumber":2,"imageUrl":null,"scheduledTime":0}]""",
            )
        }

        application.sendBroadcast(Intent(application, EpisodeNotificationReceiver::class.java).putExtra("notification_id", FIRST_ID))
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        runBlocking {
            withTimeout(10.seconds) {
                while (postedNotification(FIRST_ID) == null) delay(10)
            }
        }

        linkOfTap(FIRST_ID) shouldBe episodeLink(episodeNumber = 2)
    }

    private fun linkOfTap(notificationId: Long): DeepLink? =
        checkNotNull(postedNotification(notificationId)).contentIntent.wrappedIntent.notificationDeepLink()

    private fun postedNotification(notificationId: Long) =
        systemNotifications.activeNotifications.firstOrNull { it.id == notificationId.toInt() }?.notification

    private fun episodeLink(episodeNumber: Long) = DeepLink.Episode(showId = SHOW_ID, seasonNumber = 1, episodeNumber = episodeNumber)

    private fun notification(id: Long, episodeNumber: Long) = EpisodeNotification(
        id = id,
        showId = SHOW_ID,
        seasonId = 5,
        showName = "Show",
        episodeTitle = "Episode",
        seasonNumber = 1,
        episodeNumber = episodeNumber,
        imageUrl = null,
        scheduledTime = 0,
        message = "New episode",
    )

    private companion object {
        const val SHOW_ID = 7L
        const val FIRST_ID = 11L
        const val SECOND_ID = 12L
    }
}
