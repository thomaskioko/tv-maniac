package com.thomaskioko.tvmaniac.core.notifications.api

public interface NotificationManager {
    public suspend fun scheduleNotification(notification: EpisodeNotification)
    public suspend fun cancelNotification(notificationId: Long)
    public suspend fun cancelNotificationsForShow(showId: Long)
    public suspend fun cancelAllNotifications()
    public suspend fun getPendingNotifications(): List<EpisodeNotification>
    public suspend fun clearStaleNotifications()

    public companion object {
        public const val EXTRA_FROM_NOTIFICATION: String = "extra_from_notification"
        public const val EXTRA_SHOW_ID: String = "show_id"
        public const val EXTRA_SEASON_NUMBER: String = "season_number"
        public const val EXTRA_EPISODE_NUMBER: String = "episode_number"
        public const val EXTRA_DEEP_LINK: String = "extra_deep_link"
        public const val DEEP_LINK_DEBUG_MENU: String = "debug_menu"
    }
}
