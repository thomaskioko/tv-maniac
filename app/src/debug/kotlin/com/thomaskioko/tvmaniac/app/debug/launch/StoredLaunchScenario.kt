package com.thomaskioko.tvmaniac.app.debug.launch

import android.app.Application
import android.content.Context
import com.thomaskioko.tvmaniac.testing.integration.Scenarios
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

private const val PREFERENCES_NAME = "launch_scenario"
private const val KEY_NAME = "name"

@Inject
@SingleIn(AppScope::class)
public class StoredLaunchScenario(application: Application) {
    private val preferences = application.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    // A failed commit still changes the value that SharedPreferences holds in memory.
    @Volatile
    public var name: String? = preferences.getString(KEY_NAME, null)
        private set

    public fun save(name: String?): Boolean {
        val saved = preferences.edit().putString(KEY_NAME, name).commit()
        if (saved) this.name = name
        return saved
    }
}

internal fun isSupportedScenario(name: String): Boolean =
    name != Scenarios.AUTHENTICATED_TRAKT && Scenarios.find(name) != null
