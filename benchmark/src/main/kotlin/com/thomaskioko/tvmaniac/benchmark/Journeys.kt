package com.thomaskioko.tvmaniac.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import com.thomaskioko.tvmaniac.testtags.home.HomeTestTags
import com.thomaskioko.tvmaniac.testtags.myshows.MyShowsTestTags
import com.thomaskioko.tvmaniac.testtags.notifications.NotificationRationaleTestTags
import com.thomaskioko.tvmaniac.testtags.profile.ProfileTestTags
import com.thomaskioko.tvmaniac.testtags.progress.ProgressTestTags
import com.thomaskioko.tvmaniac.testtags.search.SearchTestTags
import com.thomaskioko.tvmaniac.testtags.seasondetails.SeasonDetailsTestTags
import com.thomaskioko.tvmaniac.testtags.settings.SettingsTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import com.thomaskioko.tvmaniac.testtags.startwatching.StartWatchingTestTags
import com.thomaskioko.tvmaniac.testtags.upnext.UpNextTestTags
import java.util.regex.Pattern

private const val WAIT_TIMEOUT_MS: Long = 30_000
private const val GESTURE_MARGIN_DIVISOR: Int = 5
private const val SCROLL_COUNT: Int = 3
private const val STALE_ATTEMPTS: Int = 3
private const val BACK_SETTLE_TIMEOUT_MS: Long = 5_000
private const val TAPPABLE_SCROLL_ATTEMPTS: Int = 12
private const val TAPPABLE_SCROLL_PERCENT: Float = 0.4f
private const val VISIBLE_TAG_LIMIT: Int = 40

private fun MacrobenchmarkScope.visibleTags(): String =
    device.findObjects(By.res(Pattern.compile(".+")))
        .mapNotNull { runCatching { it.resourceName }.getOrNull() }
        .distinct()
        .take(VISIBLE_TAG_LIMIT)
        .joinToString()

internal fun MacrobenchmarkScope.waitForTag(tag: String, timeoutMs: Long = WAIT_TIMEOUT_MS) {
    check(device.wait(Until.hasObject(By.res(tag)), timeoutMs)) {
        "Tag '$tag' was not found within $timeoutMs ms. Tags on screen: ${visibleTags()}"
    }
}

private fun MacrobenchmarkScope.waitForTagPrefix(prefix: String) {
    check(device.wait(Until.hasObject(By.res(tagPrefixPattern(prefix))), WAIT_TIMEOUT_MS)) {
        "No tag starting with '$prefix' was found within $WAIT_TIMEOUT_MS ms. Tags on screen: ${visibleTags()}"
    }
}

private fun MacrobenchmarkScope.hasAnyTag(firstTag: String, secondTag: String, timeoutMs: Long): Boolean {
    val pattern = Pattern.compile("${Pattern.quote(firstTag)}|${Pattern.quote(secondTag)}")
    return device.wait(Until.hasObject(By.res(pattern)), timeoutMs)
}

private fun MacrobenchmarkScope.waitForAnyTag(firstTag: String, secondTag: String) {
    check(hasAnyTag(firstTag = firstTag, secondTag = secondTag, timeoutMs = WAIT_TIMEOUT_MS)) {
        "Neither tag '$firstTag' nor tag '$secondTag' was found within $WAIT_TIMEOUT_MS ms"
    }
}

private fun MacrobenchmarkScope.waitForGone(tag: String) {
    check(device.wait(Until.gone(By.res(tag)), WAIT_TIMEOUT_MS)) {
        "Tag '$tag' was still shown after $WAIT_TIMEOUT_MS ms"
    }
}

private fun tagPrefixPattern(prefix: String): Pattern = Pattern.compile("${Pattern.quote(prefix)}.*")

private fun MacrobenchmarkScope.actOn(selector: BySelector, name: String, action: (UiObject2) -> Unit) {
    var lastStale: StaleObjectException? = null
    repeat(STALE_ATTEMPTS) {
        val target = checkNotNull(device.wait(Until.findObject(selector), WAIT_TIMEOUT_MS)) {
            "$name was not found within $WAIT_TIMEOUT_MS ms. Tags on screen: ${visibleTags()}"
        }
        try {
            action(target)
            return
        } catch (stale: StaleObjectException) {
            lastStale = stale
        }
    }
    throw IllegalStateException("$name was stale in each of $STALE_ATTEMPTS attempts", lastStale)
}

private fun MacrobenchmarkScope.actOnTag(tag: String, action: (UiObject2) -> Unit) {
    actOn(selector = By.res(tag), name = "Tag '$tag'", action = action)
}

private fun MacrobenchmarkScope.flingTagOnce(tag: String) {
    actOnTag(tag) { list ->
        list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
        list.fling(Direction.DOWN)
    }
    device.waitForIdle()
}

private fun MacrobenchmarkScope.scrollTagOnce(tag: String, percent: Float) {
    actOnTag(tag) { list ->
        list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
        list.scroll(Direction.DOWN, percent)
    }
    device.waitForIdle()
}

private fun MacrobenchmarkScope.flingTag(tag: String) {
    repeat(SCROLL_COUNT) {
        flingTagOnce(tag)
    }
}

internal fun MacrobenchmarkScope.startAndWaitForDiscover() {
    device.executeShellCommand("setprop debug.hwui.drawing_enabled true")
    startActivityAndWait()
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollDiscover() {
    flingTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.openFirstShow() = openDiscoverShow(tagPrefixPattern(DiscoverTestTags.SHOW_CARD_TAG_PREFIX))

internal fun MacrobenchmarkScope.openDiscoverShow(pattern: Pattern) {
    val cardTag = checkNotNull(
        scrollToTappableTag(listTag = DiscoverTestTags.DISCOVER_LIST_TEST_TAG, pattern = pattern),
    ) {
        "No tappable show card matching '$pattern' after $TAPPABLE_SCROLL_ATTEMPTS scrolls. Tags on screen: ${visibleTags()}"
    }
    actOnTag(cardTag) { it.click() }
    waitForTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollShowDetails() {
    flingTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.recordEpisodeProgress(season: Long, episodeId: Long) {
    scrollToAndClick(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG, ShowDetailsTestTags.seasonChip(season))
    waitForTag(SeasonDetailsTestTags.SCREEN_TEST_TAG)
    val markWatched = SeasonDetailsTestTags.markEpisodeWatchedButton(episodeId)
    val markUnwatched = SeasonDetailsTestTags.markEpisodeUnwatchedButton(episodeId)
    scrollToAndClick(SeasonDetailsTestTags.SEASON_DETAILS_LIST_TEST_TAG, markWatched)
    actOnTag(markUnwatched) { it.click() }
    actOnTag(SeasonDetailsTestTags.UNWATCH_EPISODE_DIALOG_CONFIRM_BUTTON_TEST_TAG) { it.click() }
    waitForTag(markWatched)
    device.pressBack()
    waitForTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.goBackToDiscoverFromShowDetails() {
    goBackToDiscover(leavingTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

private fun unvisitedResultPattern(visitedShowIds: Set<String>): Pattern {
    val visited = visitedShowIds.joinToString(separator = "|") { Pattern.quote(it) }
    return Pattern.compile("${Pattern.quote(SearchTestTags.RESULT_ITEM_TAG_PREFIX)}(?!(?:$visited)$).+")
}

private fun <T> MacrobenchmarkScope.readObjects(pattern: Pattern, read: (UiObject2) -> T): List<T> {
    var lastStale: StaleObjectException? = null
    repeat(STALE_ATTEMPTS) {
        try {
            return device.findObjects(By.res(pattern)).map(read)
        } catch (stale: StaleObjectException) {
            lastStale = stale
        }
    }
    throw IllegalStateException("Tags matching '$pattern' were stale in each of $STALE_ATTEMPTS attempts", lastStale)
}

private fun MacrobenchmarkScope.readShowCardTags(pattern: Pattern): List<String> =
    readObjects(pattern) { it.resourceName }

private fun MacrobenchmarkScope.findTappableTag(pattern: Pattern): String? {
    val marginY = device.displayHeight / GESTURE_MARGIN_DIVISOR
    var lastStale: StaleObjectException? = null
    repeat(STALE_ATTEMPTS) {
        try {
            return device.findObjects(By.res(pattern))
                .firstOrNull { it.visibleCenter.y in marginY..(device.displayHeight - marginY) }
                ?.resourceName
        } catch (stale: StaleObjectException) {
            lastStale = stale
        }
    }
    throw IllegalStateException("Tags matching '$pattern' were stale in each of $STALE_ATTEMPTS attempts", lastStale)
}

private fun MacrobenchmarkScope.scrollToTappableTag(listTag: String, pattern: Pattern): String? {
    repeat(TAPPABLE_SCROLL_ATTEMPTS + 1) { attempt ->
        findTappableTag(pattern)?.let { return it }
        if (attempt < TAPPABLE_SCROLL_ATTEMPTS) {
            scrollTagOnce(tag = listTag, percent = TAPPABLE_SCROLL_PERCENT)
        }
    }
    return null
}

private fun MacrobenchmarkScope.scrollToAndClick(listTag: String, tag: String) {
    checkNotNull(scrollToTappableTag(listTag, Pattern.compile(Pattern.quote(tag)))) {
        "Could not scroll to '$tag' in '$listTag'. Tags on screen: ${visibleTags()}"
    }
    actOnTag(tag) { it.click() }
}

private fun MacrobenchmarkScope.findUnvisitedResultTag(visitedShowIds: Set<String>): String {
    val prefix = SearchTestTags.RESULT_ITEM_TAG_PREFIX
    val tagsBeforeLookup = readShowCardTags(tagPrefixPattern(prefix))
    scrollToTappableTag(listTag = SearchTestTags.SCREEN_TEST_TAG, pattern = unvisitedResultPattern(visitedShowIds))
        ?.let { return it }
    val tagsAfterScrolling = readShowCardTags(tagPrefixPattern(prefix))
    throw IllegalStateException(
        "No tappable search result that is not visited yet was found with tag prefix '$prefix' " +
            "after $TAPPABLE_SCROLL_ATTEMPTS scrolls. Visited show ids: $visitedShowIds. " +
            "Tags before the lookup: $tagsBeforeLookup. Tags after the scrolls: $tagsAfterScrolling",
    )
}

private fun MacrobenchmarkScope.dismissNotificationRationaleIfShown() {
    if (device.hasObject(By.res(NotificationRationaleTestTags.DISMISS_BUTTON))) {
        actOnTag(NotificationRationaleTestTags.DISMISS_BUTTON) { it.click() }
        waitForGone(NotificationRationaleTestTags.BOTTOM_SHEET)
    }
}

internal fun MacrobenchmarkScope.followShows(query: String, count: Int) {
    searchFor(query)
    val visitedShowIds = mutableSetOf<String>()
    repeat(count) {
        val resultTag = findUnvisitedResultTag(visitedShowIds)
        visitedShowIds += resultTag.removePrefix(SearchTestTags.RESULT_ITEM_TAG_PREFIX)
        actOnTag(resultTag) { it.click() }
        waitForTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
        waitForAnyTag(
            firstTag = ShowDetailsTestTags.TRACK_BUTTON_TEST_TAG,
            secondTag = ShowDetailsTestTags.STOP_TRACKING_BUTTON_TEST_TAG,
        )
        if (device.hasObject(By.res(ShowDetailsTestTags.TRACK_BUTTON_TEST_TAG))) {
            actOnTag(ShowDetailsTestTags.TRACK_BUTTON_TEST_TAG) { it.click() }
            waitForAnyTag(
                firstTag = ShowDetailsTestTags.STOP_TRACKING_BUTTON_TEST_TAG,
                secondTag = NotificationRationaleTestTags.DISMISS_BUTTON,
            )
            dismissNotificationRationaleIfShown()
            waitForTag(ShowDetailsTestTags.STOP_TRACKING_BUTTON_TEST_TAG)
        }
        dismissNotificationRationaleIfShown()
        leaveShowDetailsAfterFollow()
    }
    goBackToDiscoverFromSearch()
}

private fun MacrobenchmarkScope.leaveShowDetailsAfterFollow() {
    device.pressBack()
    val hasSettled = hasAnyTag(
        firstTag = SearchTestTags.SCREEN_TEST_TAG,
        secondTag = NotificationRationaleTestTags.DISMISS_BUTTON,
        timeoutMs = BACK_SETTLE_TIMEOUT_MS,
    )
    if (!hasSettled && device.hasObject(By.res(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG))) {
        device.pressBack()
    } else if (device.hasObject(By.res(NotificationRationaleTestTags.DISMISS_BUTTON))) {
        actOnTag(NotificationRationaleTestTags.DISMISS_BUTTON) { it.click() }
        waitForGone(NotificationRationaleTestTags.BOTTOM_SHEET)
        if (device.hasObject(By.res(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG))) {
            device.pressBack()
        }
    }
    waitForGone(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
    waitForTag(SearchTestTags.SCREEN_TEST_TAG)
    waitForTagPrefix(SearchTestTags.RESULT_ITEM_TAG_PREFIX)
}

internal fun MacrobenchmarkScope.openMyShows() {
    actOnTag(HomeTestTags.MY_SHOWS_TAB) { it.click() }
    actOnTag(MyShowsTestTags.START_WATCHING_TAB) { it.click() }
    waitForTag(StartWatchingTestTags.GRID)
}

internal fun MacrobenchmarkScope.scrollMyShows() {
    flingTag(StartWatchingTestTags.GRID)
}

internal fun MacrobenchmarkScope.goBackToDiscoverFromMyShows() {
    goBackToDiscoverFromTab(leavingTag = StartWatchingTestTags.GRID)
}

internal fun MacrobenchmarkScope.openUpNext() {
    selectUpNextTab()
    waitForTag(UpNextTestTags.PAGE_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollUpNext() {
    flingTag(UpNextTestTags.PAGE_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.goBackToDiscoverFromUpNext() {
    goBackToDiscoverFromTab(leavingTag = ProgressTestTags.SCREEN_TEST_TAG)
}

private fun MacrobenchmarkScope.selectUpNextTab() {
    actOnTag(HomeTestTags.PROGRESS_TAB) { it.click() }
    actOnTag(ProgressTestTags.UPNEXT_TAB) { it.click() }
}

internal fun MacrobenchmarkScope.markFirstEpisodesWatched(query: String, count: Int = FOLLOWED_SHOW_COUNT) {
    searchFor(query)
    val visitedShowIds = mutableSetOf<String>()
    repeat(count) {
        val resultTag = findUnvisitedResultTag(visitedShowIds)
        visitedShowIds += resultTag.removePrefix(SearchTestTags.RESULT_ITEM_TAG_PREFIX)
        markFirstEpisodeWatched(resultTag)
    }
    goBackToDiscoverFromSearch()
}

private fun MacrobenchmarkScope.markFirstEpisodeWatched(resultTag: String) {
    val showId = resultTag.removePrefix(SearchTestTags.RESULT_ITEM_TAG_PREFIX)
    val prefix = ShowDetailsTestTags.CONTINUE_TRACKING_MARK_WATCHED_TAG_PREFIX
    actOnTag(resultTag) { it.click() }
    waitForTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
    val watchedMarkWatchedButton = By.res(tagPrefixPattern(prefix)).checked(true)
    val markWatchedTag = checkNotNull(
        scrollToTappableTag(listTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG, pattern = tagPrefixPattern(prefix)),
    ) {
        "No tappable mark-watched button with tag prefix '$prefix' was found after $TAPPABLE_SCROLL_ATTEMPTS scrolls. " +
            "Show id: $showId"
    }
    if (!device.hasObject(watchedMarkWatchedButton)) {
        actOnTag(markWatchedTag) { it.click() }
        check(device.wait(Until.hasObject(watchedMarkWatchedButton), WAIT_TIMEOUT_MS)) {
            "No watched mark-watched button with tag prefix '$prefix' was found within $WAIT_TIMEOUT_MS ms. " +
                "Show id: $showId"
        }
    }
    leaveShowDetailsAfterFollow()
}

internal fun MacrobenchmarkScope.openProfile() {
    actOnTag(HomeTestTags.PROFILE_TAB) { it.click() }
    waitForTag(ProfileTestTags.SIGN_IN_BUTTON_TEST_TAG)
}

internal fun MacrobenchmarkScope.changeAndRestoreHaptics() {
    actOnTag(ProfileTestTags.SETTINGS_BUTTON_TEST_TAG) { it.click() }
    actOnTag(SettingsTestTags.GENERAL_LAYOUT_ROW_TEST_TAG) { it.click() }
    val toggle = SettingsTestTags.HAPTIC_FEEDBACK_TOGGLE_TEST_TAG
    val original = checkNotNull(device.wait(Until.findObject(By.res(toggle)), WAIT_TIMEOUT_MS)).isChecked
    actOnTag(toggle) { it.click() }
    actOn(By.res(toggle).checked(!original), "Changed haptic feedback setting") { it.click() }
    check(device.wait(Until.hasObject(By.res(toggle).checked(original)), WAIT_TIMEOUT_MS)) {
        "Haptic feedback did not return to its original setting"
    }
    device.pressBack()
    waitForTag(SettingsTestTags.GENERAL_LAYOUT_ROW_TEST_TAG)
    device.pressBack()
    waitForTag(ProfileTestTags.SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.goBackToDiscoverFromProfile() {
    goBackToDiscoverFromTab(leavingTag = ProfileTestTags.SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.searchFor(query: String) {
    actOnTag(DiscoverTestTags.SEARCH_BUTTON_TEST_TAG) { it.click() }
    actOnTag(SearchTestTags.SEARCH_BAR_TEST_TAG) { it.text = query }
    waitForTagPrefix(SearchTestTags.RESULT_ITEM_TAG_PREFIX)
}

internal fun MacrobenchmarkScope.scrollSearchResults() {
    flingTag(SearchTestTags.SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.goBackToDiscoverFromSearch() {
    goBackToDiscover(leavingTag = SearchTestTags.SCREEN_TEST_TAG)
}

private fun MacrobenchmarkScope.goBackToDiscoverFromTab(leavingTag: String) {
    actOnTag(HomeTestTags.DISCOVER_TAB) { it.click() }
    waitForGone(leavingTag)
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}

private fun MacrobenchmarkScope.goBackToDiscover(leavingTag: String) {
    device.pressBack()
    waitForGone(leavingTag)
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}
