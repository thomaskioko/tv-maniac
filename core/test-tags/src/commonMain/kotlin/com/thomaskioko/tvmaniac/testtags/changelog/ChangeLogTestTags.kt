package com.thomaskioko.tvmaniac.testtags.changelog

public object ChangeLogTestTags {
    public const val SCREEN_TEST_TAG: String = "change_log_screen"
    public const val BACK_BUTTON_TEST_TAG: String = "change_log_back_button"
    public const val LIST_TEST_TAG: String = "change_log_list"
    public const val RELEASE_TAG_PREFIX: String = "change_log_release_"
    public const val CHANGE_TAG_PREFIX: String = "change_log_change_"
    public fun release(index: Int): String = "$RELEASE_TAG_PREFIX$index"
    public fun change(releaseIndex: Int, changeIndex: Int): String = "$CHANGE_TAG_PREFIX${releaseIndex}_$changeIndex"
}
