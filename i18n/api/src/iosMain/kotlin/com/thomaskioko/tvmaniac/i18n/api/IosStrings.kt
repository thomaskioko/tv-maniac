package com.thomaskioko.tvmaniac.i18n.api

import com.thomaskioko.tvmaniac.i18n.MR
import dev.icerock.moko.resources.PluralsResource
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.desc.PluralFormatted
import dev.icerock.moko.resources.desc.Resource
import dev.icerock.moko.resources.desc.ResourceFormatted
import dev.icerock.moko.resources.desc.StringDesc

public object IosStrings {
    private val bundle get() = MR.strings.__platformDetails.nsBundle

    public fun string(key: String): String =
        StringDesc.Resource(StringResource(key, bundle)).localized()

    public fun string(key: String, parameter: Any): String =
        StringDesc.ResourceFormatted(StringResource(key, bundle), parameter).localized()

    public fun plural(key: String, quantity: Int, args: List<Any>): String =
        StringDesc.PluralFormatted(PluralsResource(key, bundle), quantity, *args.ifEmpty { listOf(quantity) }.toTypedArray()).localized()
}
