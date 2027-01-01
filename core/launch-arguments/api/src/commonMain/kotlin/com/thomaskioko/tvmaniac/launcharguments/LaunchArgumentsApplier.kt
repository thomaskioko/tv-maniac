package com.thomaskioko.tvmaniac.launcharguments

/**
 * Applies the launch arguments of a debug build. Flag overrides go into the debug flag store, and
 * each applied or ignored argument gets a `Launch arguments:` log line. Does nothing in release
 * builds.
 */
public interface LaunchArgumentsApplier {

    /**
     * Applies the values of [raw] that are named [LaunchArguments.FLAG_OVERRIDES] and
     * [LaunchArguments.STUB_SCENARIO]. Other entries are not read.
     */
    public suspend fun apply(raw: Map<String, String>)
}
