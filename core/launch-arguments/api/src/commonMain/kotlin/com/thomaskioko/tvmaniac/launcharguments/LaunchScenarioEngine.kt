package com.thomaskioko.tvmaniac.launcharguments

import io.ktor.client.engine.HttpClientEngine

/**
 * Supplies the HTTP engine of a stub scenario. The Android Trakt and TMDB clients ask it before
 * they create their own engine. The default returns null.
 */
public interface LaunchScenarioEngine {

    /** Returns the stub engine, or null when the clients use their own engine. */
    public fun engineOrNull(): HttpClientEngine?
}
