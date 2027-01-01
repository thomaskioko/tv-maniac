package com.thomaskioko.tvmaniac.launcharguments.implementation

import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.core.logger.Logger
import com.thomaskioko.tvmaniac.featureflags.FeatureFlag
import com.thomaskioko.tvmaniac.featureflags.FeatureFlagLocalStore
import com.thomaskioko.tvmaniac.launcharguments.LaunchArgumentsApplier
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultLaunchArgumentsApplier(
    private val flags: Set<FeatureFlag<Boolean>>,
    private val localStore: FeatureFlagLocalStore,
    private val debugConfig: DebugConfig,
    private val logger: Logger,
) : LaunchArgumentsApplier {

    override suspend fun apply(raw: Map<String, String>) {
        if (!debugConfig.isDebug) return
        val arguments = parseLaunchArguments(raw, logger)
        val knownKeys = flags.mapTo(mutableSetOf()) { it.key }
        val (known, unknown) = arguments.flagOverrides.entries.partition { it.key in knownKeys }
        unknown.forEach { logger.logIgnoredFlag(it.key) }
        known.forEach { localStore.set(it.key, it.value) }
        if (known.isNotEmpty()) {
            logger.logLaunchArgument("applied flag overrides ${known.joinToString { it.key }}")
        }
        arguments.scenario?.let { logger.logLaunchArgument("scenario $it") }
    }
}
