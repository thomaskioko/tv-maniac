package com.thomaskioko.tvmaniac.core.logger

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn

private val queryString = Regex("""(/[^\s?]*)\?\S*|\?[^\s=]+=\S*|api_key=\S*""", RegexOption.IGNORE_CASE)

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class CompositeCrashReporter(
    private val reporters: Set<CrashReporter>,
) : CrashReporter {

    override fun setCollectionEnabled(enabled: Boolean) {
        reporters.forEach { it.setCollectionEnabled(enabled) }
    }

    override fun recordException(throwable: Throwable, keys: Map<String, String>) {
        val safeThrowable = throwable.withoutQueryString()
        val safeKeys = keys.mapValues { (_, value) -> value.withoutQueryString() }
        reporters.forEach { it.recordException(safeThrowable, safeKeys) }
    }

    override fun setCustomKey(key: String, value: String) {
        reporters.forEach { it.setCustomKey(key, value) }
    }

    override fun setUserId(userId: String) {
        reporters.forEach { it.setUserId(userId) }
    }

    override fun log(message: String) {
        val safeMessage = message.withoutQueryString()
        reporters.forEach { it.log(safeMessage) }
    }
}

internal class RedactedException(message: String) : Exception(message)

private fun String.withoutQueryString(): String = replace(queryString) { it.groupValues[1] }

private fun Throwable.withoutQueryString(): Throwable {
    val chain = withCauses()
    if (chain.none { queryString.containsMatchIn(it.message.orEmpty()) }) return this
    return RedactedException(
        chain.joinToString(separator = ", caused by ") { "${it::class.simpleName}: ${it.message.orEmpty().withoutQueryString()}" },
    )
}
