package com.thomaskioko.tvmaniac.launcharguments

/**
 * The launch arguments of one app start, parsed from the raw values that the platform collects.
 *
 * @property flagOverrides Feature flag values by Firebase Remote Config key. The keys are not yet
 * checked against the flags of the app.
 * @property scenario Name of the stub scenario, or null when the start names none.
 */
public data class LaunchArguments(
    public val flagOverrides: Map<String, Boolean>,
    public val scenario: String?,
) {
    public companion object {
        /** Name of the raw value that holds a JSON object of flag key to Boolean. */
        public const val FLAG_OVERRIDES: String = "TVMANIAC_FLAG_OVERRIDES"

        /** Name of the raw value that holds the stub scenario name. */
        public const val STUB_SCENARIO: String = "TVMANIAC_STUB_SCENARIO"

        /** Log tag of every `Launch arguments:` line. */
        public const val LOG_TAG: String = "LaunchArguments"
    }
}
