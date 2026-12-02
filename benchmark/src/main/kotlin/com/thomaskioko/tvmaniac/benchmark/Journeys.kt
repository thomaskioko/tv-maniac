package com.thomaskioko.tvmaniac.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import com.thomaskioko.tvmaniac.testtags.discover.DiscoverTestTags
import com.thomaskioko.tvmaniac.testtags.showdetails.ShowDetailsTestTags
import java.util.regex.Pattern

private const val WAIT_TIMEOUT_MS: Long = 30_000
private const val GESTURE_MARGIN_DIVISOR: Int = 5
private const val SCROLL_COUNT: Int = 3

internal fun MacrobenchmarkScope.waitForTag(tag: String, timeoutMs: Long = WAIT_TIMEOUT_MS) {
    check(device.wait(Until.hasObject(By.res(tag)), timeoutMs)) {
        "Tag '$tag' was not found within $timeoutMs ms"
    }
}

internal fun MacrobenchmarkScope.startAndWaitForDiscover() {
    startActivityAndWait()
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollDiscover() {
    repeat(SCROLL_COUNT) {
        val list = checkNotNull(device.findObject(By.res(DiscoverTestTags.DISCOVER_LIST_TEST_TAG))) {
            "Tag '${DiscoverTestTags.DISCOVER_LIST_TEST_TAG}' was not found before scrolling"
        }
        list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
        list.fling(Direction.DOWN)
        device.waitForIdle()
    }
}

internal fun MacrobenchmarkScope.openFirstShow() {
    val showCardPattern = Pattern.compile("${Pattern.quote(DiscoverTestTags.SHOW_CARD_TAG_PREFIX)}.*")
    val card = checkNotNull(device.wait(Until.findObject(By.res(showCardPattern)), WAIT_TIMEOUT_MS)) {
        "No tag starting with '${DiscoverTestTags.SHOW_CARD_TAG_PREFIX}' was found within $WAIT_TIMEOUT_MS ms"
    }
    card.click()
    waitForTag(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG)
}

internal fun MacrobenchmarkScope.scrollShowDetails() {
    repeat(SCROLL_COUNT) {
        val list = checkNotNull(device.findObject(By.res(ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG))) {
            "Tag '${ShowDetailsTestTags.SHOW_DETAILS_SCREEN_TEST_TAG}' was not found before scrolling"
        }
        list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
        list.fling(Direction.DOWN)
        device.waitForIdle()
    }
}

internal fun MacrobenchmarkScope.goBackToDiscover() {
    device.pressBack()
    waitForTag(DiscoverTestTags.DISCOVER_LIST_TEST_TAG)
}
