package com.thomaskioko.tvmaniac.launcharguments.implementation

import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.launcharguments.LaunchArguments
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

internal fun parseLaunchArguments(raw: Map<String, String>, logger: Logger): LaunchArguments = LaunchArguments(
    flagOverrides = raw[LaunchArguments.FLAG_OVERRIDES]?.let { parseFlagOverrides(it, logger) }.orEmpty(),
    scenario = raw[LaunchArguments.STUB_SCENARIO],
)

private fun parseFlagOverrides(text: String, logger: Logger): Map<String, Boolean> {
    val json = try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (_: SerializationException) {
        null
    }
    if (json == null) {
        logger.logLaunchArgument("ignored ${LaunchArguments.FLAG_OVERRIDES}, not a JSON object")
        return emptyMap()
    }
    return buildMap {
        for ((key, element) in json) {
            val value = (element as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull
            if (value == null) logger.logIgnoredFlag(key) else put(key, value)
        }
    }
}

internal fun Logger.logIgnoredFlag(key: String) {
    logLaunchArgument("ignored flag $key")
}

/** Logs at warning level, because `log show` on iOS leaves out info lines. */
internal fun Logger.logLaunchArgument(text: String) {
    warning(LaunchArguments.LOG_TAG, "Launch arguments: $text")
}
