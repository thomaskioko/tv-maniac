package com.thomaskioko.tvmaniac.i18n

import com.thomaskioko.tvmaniac.accountmanager.api.AccountSwitchFailedException
import com.thomaskioko.tvmaniac.accountmanager.api.displayName
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.toSyncError
import com.thomaskioko.tvmaniac.core.view.ErrorAction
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

    override fun mapError(throwable: Throwable, action: ErrorAction?): String = when (throwable) {
        is AccountSwitchFailedException -> actionAndRetry(ErrorAction.SwitchAccount)
        is BackupExportException -> mapBackupFailure(throwable.reason)
        is ListShowRejectedException -> localizer.getPlural(
            key = PluralsResourceKey.SyncListShowRejected,
            quantity = throwable.showCount,
            throwable.provider.displayName,
            throwable.showCount,
        )
        else -> {
            val syncError = throwable.toSyncError()
            when {
                action == null -> syncError?.let(::mapCause) ?: localizer.getString(StringResourceKey.ErrorGeneric)
                syncError == null || syncError is SyncError.Unknown -> actionAndRetry(action)
                else -> "${mapAction(action)} ${mapCause(syncError)}"
            }
        }
    }

    private fun mapCause(error: SyncError): String {
        val service = error.service?.displayName
        return when (error) {
            is SyncError.Retryable.Offline -> localizer.getString(StringResourceKey.ErrorOffline)
            is SyncError.Retryable.Timeout -> text(service, StringResourceKey.ErrorTimeout, StringResourceKey.ErrorTimeoutService)
            is SyncError.Retryable.NetworkError ->
                text(service, StringResourceKey.ErrorNetwork, StringResourceKey.ErrorNetworkService)
            is SyncError.Retryable.ServerError -> text(service, StringResourceKey.ErrorServer, StringResourceKey.ErrorServerService)
            is SyncError.Retryable.RateLimited ->
                text(service, StringResourceKey.ErrorRateLimited, StringResourceKey.ErrorRateLimitedService)
            is SyncError.Permanent.AuthenticationFailed -> if (error.service == ApiService.Tmdb) {
                text(service, StringResourceKey.ErrorUpdateApp, StringResourceKey.ErrorUpdateAppService)
            } else {
                text(service, StringResourceKey.ErrorAuthFailed, StringResourceKey.ErrorAuthFailedService)
            }
            is SyncError.Permanent.Forbidden -> text(service, StringResourceKey.ErrorUpdateApp, StringResourceKey.ErrorUpdateAppService)
            is SyncError.Permanent.NotFound -> text(service, StringResourceKey.ErrorNotFound, StringResourceKey.ErrorNotFoundService)
            is SyncError.Permanent.InvalidData -> text(service, StringResourceKey.ErrorUpdateApp, StringResourceKey.ErrorUpdateAppService)
            is SyncError.Permanent.AccountLimitExceeded -> localizer.getString(StringResourceKey.AccountLimitBannerMessage)
            is SyncError.Unknown -> localizer.getString(StringResourceKey.ErrorGeneric)
        }
    }

    private fun actionAndRetry(action: ErrorAction): String =
        "${mapAction(action)} ${localizer.getString(StringResourceKey.ErrorTryAgain)}"

    private fun text(service: String?, withoutService: StringResourceKey, withService: StringResourceKey): String =
        if (service == null) localizer.getString(withoutService) else localizer.getString(withService, service)

    private fun mapBackupFailure(failure: BackupFailure): String = when (failure) {
        BackupFailure.WriteFailed -> localizer.getString(StringResourceKey.ErrorBackupSaveFailed)
        BackupFailure.VerificationFailed -> localizer.getString(StringResourceKey.ErrorBackupReadFailed)
        BackupFailure.LocationUnavailable ->
            localizer.getString(StringResourceKey.ErrorBackupLocationUnavailable)
    }

    private fun mapAction(action: ErrorAction): String = localizer.getString(
        when (action) {
            ErrorAction.LoadShows -> StringResourceKey.ErrorActionLoadShows
            ErrorAction.LoadShowDetails -> StringResourceKey.ErrorActionLoadShowDetails
            ErrorAction.LoadSeason -> StringResourceKey.ErrorActionLoadSeason
            ErrorAction.LoadTrailers -> StringResourceKey.ErrorActionLoadTrailers
            ErrorAction.LoadCalendar -> StringResourceKey.ErrorActionLoadCalendar
            ErrorAction.LoadStatistics -> StringResourceKey.ErrorActionLoadStatistics
            ErrorAction.LoadProfile -> StringResourceKey.ErrorActionLoadProfile
            ErrorAction.LoadLists -> StringResourceKey.ErrorActionLoadLists
            ErrorAction.Search -> StringResourceKey.ErrorActionSearch
            ErrorAction.RefreshUpNext -> StringResourceKey.ErrorActionRefreshUpNext
            ErrorAction.RefreshContinueWatching -> StringResourceKey.ErrorActionRefreshContinueWatching
            ErrorAction.CreateList -> StringResourceKey.ErrorActionCreateList
            ErrorAction.RenameList -> StringResourceKey.ErrorActionRenameList
            ErrorAction.DeleteList -> StringResourceKey.ErrorActionDeleteList
            ErrorAction.UpdateList -> StringResourceKey.ErrorActionUpdateList
            ErrorAction.UpdateLibrary -> StringResourceKey.ErrorActionUpdateLibrary
            ErrorAction.MarkWatched -> StringResourceKey.ErrorActionMarkWatched
            ErrorAction.MarkUnwatched -> StringResourceKey.ErrorActionMarkUnwatched
            ErrorAction.StartRewatch -> StringResourceKey.ErrorActionStartRewatch
            ErrorAction.SaveRating -> StringResourceKey.ErrorActionSaveRating
            ErrorAction.RemoveRating -> StringResourceKey.ErrorActionRemoveRating
            ErrorAction.SignOut -> StringResourceKey.ErrorActionSignOut
            ErrorAction.SwitchAccount -> StringResourceKey.ErrorActionSwitchAccount
            ErrorAction.ChangeNotifications -> StringResourceKey.ErrorActionChangeNotifications
            ErrorAction.Sync -> StringResourceKey.ErrorActionSync
        },
    )
}
