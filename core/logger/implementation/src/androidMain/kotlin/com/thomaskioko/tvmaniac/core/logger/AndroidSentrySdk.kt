package com.thomaskioko.tvmaniac.core.logger

import android.app.Application
import com.thomaskioko.tvmaniac.appconfig.DebugConfig
import com.thomaskioko.tvmaniac.appconfig.SentryConfig
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.sentry.Breadcrumb
import io.sentry.Sentry
import io.sentry.android.core.SentryAndroid

private const val HTTP_BREADCRUMB_CATEGORY = "http"

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class AndroidSentrySdk(
    private val application: Application,
    private val sentryConfig: SentryConfig,
    private val debugConfig: DebugConfig,
) : SentrySdk {

    override fun start() {
        SentryAndroid.init(application) { options ->
            options.dsn = sentryConfig.dsn
            options.environment = if (debugConfig.isDebug) "debug" else "release"
            options.isSendDefaultPii = false
            options.isAttachScreenshot = false
            options.isAttachViewHierarchy = false
            options.tracesSampleRate = null
            options.setBeforeBreadcrumb { breadcrumb, _ ->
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
        Sentry.setTag(key, value)
    }
}
