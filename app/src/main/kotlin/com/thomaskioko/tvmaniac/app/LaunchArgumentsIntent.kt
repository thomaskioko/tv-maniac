package com.thomaskioko.tvmaniac.app

import android.content.Intent
import com.thomaskioko.tvmaniac.launcharguments.LaunchArguments

internal fun Intent.launchArguments(): Map<String, String> = buildMap {
    for (name in listOf(LaunchArguments.FLAG_OVERRIDES, LaunchArguments.STUB_SCENARIO)) {
        getStringExtra(name)?.let { put(name, it) }
    }
}
