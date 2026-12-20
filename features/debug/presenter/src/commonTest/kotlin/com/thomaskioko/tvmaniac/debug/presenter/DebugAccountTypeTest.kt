package com.thomaskioko.tvmaniac.debug.presenter

import com.thomaskioko.tvmaniac.subscription.api.AccountType
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class DebugAccountTypeTest {

    @Test
    fun `should give the matching debug account type given each account type`() {
        AccountType.Premium.toDebugAccountType() shouldBe DebugAccountType.Premium
        AccountType.Free.toDebugAccountType() shouldBe DebugAccountType.Free
        AccountType.None.toDebugAccountType() shouldBe DebugAccountType.None
    }

    @Test
    fun `should give the matching account type given each debug account type`() {
        DebugAccountType.Premium.toAccountType() shouldBe AccountType.Premium
        DebugAccountType.Free.toAccountType() shouldBe AccountType.Free
        DebugAccountType.None.toAccountType() shouldBe AccountType.None
    }

    @Test
    fun `should keep one debug account type for each account type given a round trip`() {
        DebugAccountType.entries.size shouldBe AccountType.entries.size
        AccountType.entries.map { it.toDebugAccountType().toAccountType() } shouldBe AccountType.entries
    }
}
