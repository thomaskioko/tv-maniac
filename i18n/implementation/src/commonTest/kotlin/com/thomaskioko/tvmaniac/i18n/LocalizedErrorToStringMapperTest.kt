package com.thomaskioko.tvmaniac.i18n

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.i18n.util.BaseResourceTests
import com.thomaskioko.tvmaniac.lists.api.ListShowRejectedException
import dev.icerock.moko.resources.desc.StringDesc
import io.kotest.matchers.shouldBe
import kotlin.test.BeforeTest
import kotlin.test.Test

class LocalizedErrorToStringMapperTest : BaseResourceTests() {

    private val underTest by lazy { LocalizedErrorToStringMapper(localizer) }

    @BeforeTest
    fun resetLocale() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("en")
    }

    @Test
    fun `should map to the rejected list show message with the provider name given one rejected show`() {
        val error = ListShowRejectedException(showCount = 1, provider = SyncProviderSource.TRAKT)

        underTest.mapError(error) shouldBe "Trakt couldn't add 1 show to your list."
    }

    @Test
    fun `should map to the rejected list show message with the count given many rejected shows`() {
        val error = ListShowRejectedException(showCount = 2, provider = SyncProviderSource.TRAKT)

        underTest.mapError(error) shouldBe "Trakt couldn't add 2 shows to your lists."
    }
}
