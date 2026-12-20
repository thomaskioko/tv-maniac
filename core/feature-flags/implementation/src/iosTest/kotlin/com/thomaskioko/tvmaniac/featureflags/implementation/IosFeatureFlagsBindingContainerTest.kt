package com.thomaskioko.tvmaniac.featureflags.implementation

import io.kotest.matchers.shouldBe
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.posix.setenv
import platform.posix.unsetenv
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalForeignApi::class)
class IosFeatureFlagsBindingContainerTest {

    private val fileManager = NSFileManager.defaultManager
    private val overridesPath: String by lazy {
        val documentDirectory: NSURL? = fileManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )
        requireNotNull(documentDirectory).path + "/feature_flag_locals.preferences_pb"
    }

    @BeforeTest
    fun setUp() {
        fileManager.createFileAtPath(overridesPath, contents = null, attributes = null)
    }

    @AfterTest
    fun tearDown() {
        unsetenv(CLEAR_STATE_ENV)
        fileManager.removeItemAtPath(overridesPath, null)
    }

    @Test
    fun `should delete the saved flag overrides given a clear state launch`() = runTest {
        setenv(CLEAR_STATE_ENV, "1", 1)

        IosFeatureFlagsBindingContainer.provideLocalsDataStore(backgroundScope)

        fileManager.fileExistsAtPath(overridesPath) shouldBe false
    }

    @Test
    fun `should keep the saved flag overrides given a launch without clear state`() = runTest {
        unsetenv(CLEAR_STATE_ENV)

        IosFeatureFlagsBindingContainer.provideLocalsDataStore(backgroundScope)

        fileManager.fileExistsAtPath(overridesPath) shouldBe true
    }

    private companion object {
        const val CLEAR_STATE_ENV = "TVMANIAC_CLEAR_STATE"
    }
}
