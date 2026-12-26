package com.thomaskioko.tvmaniac.testtags.episodedetails

public object EpisodeDetailsTestTags {
    public const val SCREEN_TEST_TAG: String = "episode_details_screen"
    public const val LOADING_TEST_TAG: String = "episode_details_loading"
    public const val BACK_BUTTON_TEST_TAG: String = "episode_details_back_button"
    public const val SHOW_TITLE_TEST_TAG: String = "episode_details_show_title"
    public const val IMAGE_PAGER_TEST_TAG: String = "episode_details_image_pager"
    public const val TITLE_TEST_TAG: String = "episode_details_title"
    public const val SCORE_TEST_TAG: String = "episode_details_score"
    public const val CHECK_BUTTON_TEST_TAG: String = "episode_details_check_button"
    public const val RATE_BUTTON_TEST_TAG: String = "episode_details_rate_button"
    public const val CHANGE_DATE_MENU_ITEM_TEST_TAG: String = "episode_details_change_date"
    public const val REMOVE_WATCH_MENU_ITEM_TEST_TAG: String = "episode_details_remove_watch"
    public const val WATCH_AGAIN_BUTTON_TEST_TAG: String = "episode_details_watch_again"
    public const val REMOVE_WATCH_CONFIRM_BUTTON_TEST_TAG: String = "episode_details_remove_watch_confirm"
    public const val REMOVE_WATCH_DISMISS_BUTTON_TEST_TAG: String = "episode_details_remove_watch_dismiss"
    public const val SEASON_LINK_TEST_TAG: String = "episode_details_season_link"
    public const val ADJACENT_SEASON_TEST_TAG: String = "episode_details_adjacent_season"
    public const val RETRY_BUTTON_TEST_TAG: String = "episode_details_retry"

    public fun episodePage(episodeId: Long): String = "episode_details_page_$episodeId"
    public fun watchMenuButton(watchId: String): String = "episode_details_watch_menu_$watchId"
    public fun castCard(personId: Long): String = "episode_details_cast_$personId"
}
