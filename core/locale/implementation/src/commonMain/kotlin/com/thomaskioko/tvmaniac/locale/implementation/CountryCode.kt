package com.thomaskioko.tvmaniac.locale.implementation

internal fun String.toCountryCodeOrNull(): String? = takeIf { code -> code.length == 2 && code.all { it in 'A'..'Z' } }
