package com.thomaskioko.tvmaniac.core.notifications.implementation

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosNotificationManagerTest {

    @Test
    fun `should skip system cancellation given a stubbed UI launch`() {
        var cancelled = false

        cancelSystemNotifications(mapOf("TVMANIAC_STUB_SCENARIO" to "authenticatedTrakt")) {
            cancelled = true
        }

        assertFalse(cancelled)
    }

    @Test
    fun `should cancel system notifications given a regular launch`() {
        var cancelled = false

        cancelSystemNotifications(emptyMap<String, String>()) {
            cancelled = true
        }

        assertTrue(cancelled)
    }
}
