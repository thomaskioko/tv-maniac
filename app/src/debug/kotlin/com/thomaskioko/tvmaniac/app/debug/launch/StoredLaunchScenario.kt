package com.thomaskioko.tvmaniac.app.debug.launch

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import com.thomaskioko.tvmaniac.testing.integration.Scenarios
import dev.zacsweers.metro.Inject

private const val PREFERENCES_NAME = "launch_scenario"
private const val KEY_NAME = "name"

@Inject
public class StoredLaunchScenario(application: Application) {
    private val preferences = application.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    public var name: String?
        get() = preferences.getString(KEY_NAME, null)
        set(value) = preferences.edit(commit = true) { putString(KEY_NAME, value) }
}

internal fun isSupportedScenario(name: String): Boolean =
    name != Scenarios.AUTHENTICATED_TRAKT && Scenarios.find(name) != null
