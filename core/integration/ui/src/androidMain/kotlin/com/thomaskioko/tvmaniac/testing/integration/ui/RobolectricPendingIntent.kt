package com.thomaskioko.tvmaniac.testing.integration.ui

import android.app.PendingIntent
import android.content.Intent
import org.robolectric.Shadows.shadowOf

public val PendingIntent.wrappedIntent: Intent
    get() = shadowOf(this).savedIntent
