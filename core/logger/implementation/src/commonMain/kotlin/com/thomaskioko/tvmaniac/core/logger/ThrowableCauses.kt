package com.thomaskioko.tvmaniac.core.logger

internal fun Throwable.withCauses(): Set<Throwable> = buildSet {
    var next: Throwable? = this@withCauses
    while (next != null && add(next)) next = next.cause
}
