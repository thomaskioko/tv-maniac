package com.thomaskioko.tvmaniac.i18n

import com.thomaskioko.tvmaniac.accountmanager.api.AccountSwitchFailedException
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.core.view.ErrorToStringMapper
import com.thomaskioko.tvmaniac.data.backup.api.BackupExportException
import com.thomaskioko.tvmaniac.data.backup.api.model.BackupFailure
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.lists.api.ListShowRejectedException
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class LocalizedErrorToStringMapper(
    private val localizer: Localizer,
) : ErrorToStringMapper {

    override fun mapError(throwable: Throwable): String = when (throwable) {
        is AccountSwitchFailedException -> localizer.getString(StringResourceKey.LabelAccountSwitchFailed)
        is BackupExportException -> mapBackupFailure(throwable.reason)
        is ListShowRejectedException -> localizer.getPlural(
            key = PluralsResourceKey.SyncListShowRejected,
            quantity = throwable.showCount,
            throwable.provider.displayName,
            throwable.showCount,
        )
        else -> throwable.toSyncError()
            ?.let(::mapSyncError)
            ?: localizer.getString(StringResourceKey.ErrorGeneric)
    }

    private fun mapBackupFailure(failure: BackupFailure): String = when (failure) {
        BackupFailure.WriteFailed -> localizer.getString(StringResourceKey.ErrorBackupSaveFailed)
        BackupFailure.VerificationFailed -> localizer.getString(StringResourceKey.ErrorBackupReadFailed)
        BackupFailure.LocationUnavailable ->
            localizer.getString(StringResourceKey.ErrorBackupLocationUnavailable)
    }

    private fun mapSyncError(error: SyncError): String = when (error) {
        is SyncError.Retryable.RateLimited -> localizer.getString(StringResourceKey.ErrorRateLimited)
        is SyncError.Retryable.Timeout -> localizer.getString(StringResourceKey.ErrorTimeout)
        is SyncError.Retryable.NetworkError -> localizer.getString(StringResourceKey.ErrorNetwork)
        is SyncError.Retryable.ServerError -> localizer.getString(StringResourceKey.ErrorServer)
        is SyncError.Permanent.AuthenticationFailed -> localizer.getString(StringResourceKey.ErrorAuthFailed)
        is SyncError.Permanent.NotFound -> localizer.getString(StringResourceKey.ErrorNotFound)
        is SyncError.Permanent.InvalidData -> localizer.getString(StringResourceKey.ErrorParse)
        is SyncError.Permanent.Forbidden -> localizer.getString(StringResourceKey.ErrorForbidden)
        is SyncError.Permanent.AccountLimitExceeded ->
            localizer.getString(StringResourceKey.AccountLimitBannerMessage)
        is SyncError.Unknown -> localizer.getString(StringResourceKey.ErrorGeneric)
    }
}
