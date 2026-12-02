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
import com.thomaskioko.tvmaniac.testtags.search.SearchTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import com.thomaskioko.tvmaniac.testtags.startwatching.StartWatchingTestTags
import java.util.regex.Pattern

private const val WAIT_TIMEOUT_MS: Long = 30_000
private const val GESTURE_MARGIN_DIVISOR: Int = 5
private const val SCROLL_COUNT: Int = 3
private const val STALE_ATTEMPTS: Int = 3
private const val CARD_WAIT_TIMEOUT_MS: Long = 3_000

internal fun MacrobenchmarkScope.waitForTag(tag: String, timeoutMs: Long = WAIT_TIMEOUT_MS) {
    check(device.wait(Until.hasObject(By.res(tag)), timeoutMs)) {
        "Tag '$tag' was not found within $timeoutMs ms"
    }
}

private fun MacrobenchmarkScope.waitForTagPrefix(prefix: String) {
    check(device.wait(Until.hasObject(By.res(tagPrefixPattern(prefix))), WAIT_TIMEOUT_MS)) {
        "No tag starting with '$prefix' was found within $WAIT_TIMEOUT_MS ms"
    }
}

private fun MacrobenchmarkScope.waitForAnyTag(firstTag: String, secondTag: String) {
    val pattern = Pattern.compile("${Pattern.quote(firstTag)}|${Pattern.quote(secondTag)}")
    check(device.wait(Until.hasObject(By.res(pattern)), WAIT_TIMEOUT_MS)) {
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
            "$name was not found within $WAIT_TIMEOUT_MS ms"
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

private fun MacrobenchmarkScope.flingTag(tag: String) {
    repeat(SCROLL_COUNT) {
        flingTagOnce(tag)
    }
}

internal fun MacrobenchmarkScope.startAndWaitForDiscover() {
    startActivityAndWait()
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollDiscover() {
    flingTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.openFirstShow() {
    val prefix = DiscoverTestTags.SHOW_CARD_TAG_PREFIX
    actOn(selector = By.res(tagPrefixPattern(prefix)), name = "Tag starting with '$prefix'") { it.click() }
    waitForTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollShowDetails() {
    flingTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.goBackToDiscoverFromShowDetails() {
    goBackToDiscover(leavingTag = ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

private fun unvisitedShowCardPattern(prefix: String, visitedShowIds: Set<String>): Pattern {
    val visited = visitedShowIds.joinToString(separator = "|") { Pattern.quote(it) }
    return Pattern.compile("${Pattern.quote(prefix)}(?!.*_(?:$visited)$).*")
}

private fun MacrobenchmarkScope.readShowCardTags(pattern: Pattern): List<String> {
    var lastStale: StaleObjectException? = null
    repeat(STALE_ATTEMPTS) {
        try {
            return device.findObjects(By.res(pattern)).map { it.resourceName }
        } catch (stale: StaleObjectException) {
            lastStale = stale
        }
    }
    throw IllegalStateException("Tags matching '$pattern' were stale in each of $STALE_ATTEMPTS attempts", lastStale)
}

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

private fun MacrobenchmarkScope.findUnvisitedShowCardTag(visitedShowIds: Set<String>): String {
    val prefix = DiscoverTestTags.SHOW_CARD_TAG_PREFIX
    val unvisitedPattern = unvisitedShowCardPattern(prefix, visitedShowIds)
    val tagsBeforeLookup = readShowCardTags(tagPrefixPattern(prefix))
    repeat(SCROLL_COUNT + 1) { attempt ->
        if (device.wait(Until.hasObject(By.res(unvisitedPattern)), CARD_WAIT_TIMEOUT_MS)) {
            findTappableTag(unvisitedPattern)?.let { return it }
        }
        if (attempt < SCROLL_COUNT) {
            flingTagOnce(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
        }
    }
    val tagsAfterScrolling = readShowCardTags(tagPrefixPattern(prefix))
    throw IllegalStateException(
        "No tag starting with '$prefix' was found for a show that is not followed yet after $SCROLL_COUNT flings. " +
            "Visited show ids: $visitedShowIds. Tags before the lookup: $tagsBeforeLookup. " +
            "Tags after the flings: $tagsAfterScrolling",
    )
}

private fun MacrobenchmarkScope.dismissNotificationRationaleIfShown() {
    if (device.hasObject(By.res(NotificationRationaleTestTags.DISMISS_BUTTON))) {
        actOnTag(NotificationRationaleTestTags.DISMISS_BUTTON) { it.click() }
        waitForGone(NotificationRationaleTestTags.BOTTOM_SHEET)
    }
}

internal fun MacrobenchmarkScope.followShows(count: Int) {
    val visitedShowIds = mutableSetOf<String>()
    repeat(count) {
        val cardTag = findUnvisitedShowCardTag(visitedShowIds)
        visitedShowIds += cardTag.substringAfterLast('_')
        actOnTag(cardTag) { it.click() }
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
        goBackToDiscoverFromShowDetails()
    }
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
    actOnTag(HomeTestTags.DISCOVER_TAB) { it.click() }
    waitForGone(StartWatchingTestTags.GRID)
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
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

private fun MacrobenchmarkScope.goBackToDiscover(leavingTag: String) {
    device.pressBack()
    waitForGone(leavingTag)
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}
