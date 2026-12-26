package com.thomaskioko.tvmaniac.testtags.episodetracking

public object EpisodeActionsTestTags {
    public const val MENU: String = "episode_actions_menu"
    public const val CONFIRMATION_SHEET: String = "episode_actions_confirmation"
    public const val CONFIRMATION_TITLE: String = "episode_actions_confirmation_title"
    public const val CONFIRMATION_MESSAGE: String = "episode_actions_confirmation_message"
    public const val CONFIRMATION_CONFIRM: String = "episode_actions_confirmation_confirm"
    public const val CONFIRMATION_CANCEL: String = "episode_actions_confirmation_cancel"
    public const val CONFIRMATION_LOADING: String = "episode_actions_confirmation_loading"
    public fun menuItem(item: String): String = "episode_actions_menu_item_$item"
    public fun watchedRow(episodeId: Long): String = "episode_watched_row_$episodeId"
}
