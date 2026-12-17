package com.thomaskioko.tvmaniac.debug.presenter

import com.thomaskioko.tvmaniac.subscription.api.AccountType

public enum class DebugAccountType {
    Premium,
    Free,
    None,
}

internal fun AccountType.toDebugAccountType(): DebugAccountType = when (this) {
    AccountType.Premium -> DebugAccountType.Premium
    AccountType.Free -> DebugAccountType.Free
    AccountType.None -> DebugAccountType.None
}

internal fun DebugAccountType.toAccountType(): AccountType = when (this) {
    DebugAccountType.Premium -> AccountType.Premium
    DebugAccountType.Free -> AccountType.Free
    DebugAccountType.None -> AccountType.None
}
