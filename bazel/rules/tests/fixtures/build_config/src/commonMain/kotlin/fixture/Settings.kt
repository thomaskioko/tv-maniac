package fixture

import fixture.buildconfig.BuildConfig

public val greeting: String = BuildConfig.GREETING

public val secret: String = BuildConfig.BAZEL_RULES_FIXTURE_SECRET
