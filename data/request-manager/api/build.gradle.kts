plugins {
    alias(libs.plugins.app.api)
}

scaffold {
    optIn(
        "kotlinx.coroutines.ExperimentalCoroutinesApi",
    )
}
