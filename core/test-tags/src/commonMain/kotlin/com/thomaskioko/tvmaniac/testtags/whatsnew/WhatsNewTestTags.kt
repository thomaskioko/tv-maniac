package com.thomaskioko.tvmaniac.testtags.whatsnew

public object WhatsNewTestTags {
    public const val SCREEN_TEST_TAG: String = "whats_new_screen"
    public const val CONTINUE_BUTTON_TEST_TAG: String = "whats_new_continue_button"
    public const val CLOSE_BUTTON_TEST_TAG: String = "whats_new_close_button"
    public const val HIGHLIGHT_TAG_PREFIX: String = "whats_new_highlight_"
    public const val HIGHLIGHT_ICON_TEST_TAG: String = "whats_new_icon"
    public fun highlight(index: Int): String = "$HIGHLIGHT_TAG_PREFIX$index"
}
