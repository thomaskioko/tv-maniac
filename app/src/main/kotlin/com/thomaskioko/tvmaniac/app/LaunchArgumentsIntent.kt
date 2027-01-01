package com.thomaskioko.tvmaniac.app

import android.content.Intent
import com.thomaskioko.tvmaniac.launcharguments.LaunchArguments

internal fun Intent.launchArguments(): Map<String, String> = buildMap {
    // A start from Recents can deliver the first intent again, with no saved state.
    if (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return@buildMap
    for (name in listOf(LaunchArguments.FLAG_OVERRIDES, LaunchArguments.STUB_SCENARIO)) {
        getStringExtra(name)?.let { put(name, it) }
    }
}
