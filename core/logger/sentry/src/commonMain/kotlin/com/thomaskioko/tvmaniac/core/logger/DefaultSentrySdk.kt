package com.thomaskioko.tvmaniac.core.logger

import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.appconfig.SentryConfig
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.sentry.kotlin.multiplatform.Sentry
import io.sentry.kotlin.multiplatform.protocol.Breadcrumb

private const val HTTP_BREADCRUMB_CATEGORY = "http"

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultSentrySdk(
    private val sentryConfig: SentryConfig,
    private val debugConfig: DebugConfig,
) : SentrySdk {

    override fun start() {
        Sentry.init { options ->
            options.dsn = sentryConfig.dsn
            options.environment = if (debugConfig.isDebug) "debug" else "release"
            options.sendDefaultPii = false
            options.attachScreenshot = false
            options.attachViewHierarchy = false
            options.enableCaptureFailedRequests = false
            options.tracesSampleRate = null
            options.beforeBreadcrumb = { breadcrumb ->
                breadcrumb.takeUnless { it.category == HTTP_BREADCRUMB_CATEGORY }
            }
        }
    }

    override fun close() {
        Sentry.close()
    }

    override fun captureException(throwable: Throwable, tags: Map<String, String>) {
        Sentry.captureException(throwable) { scope ->
            tags.forEach { (key, value) -> scope.setTag(key, value) }
        }
    }

    override fun addBreadcrumb(message: String) {
        Sentry.addBreadcrumb(Breadcrumb.info(message))
    }

    override fun setTag(key: String, value: String) {
        Sentry.configureScope { scope -> scope.setTag(key, value) }
    }
}
