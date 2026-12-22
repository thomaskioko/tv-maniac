package com.thomaskioko.tvmaniac.i18n

import com.thomaskioko.tvmaniac.accountmanager.api.AccountSwitchFailedException
import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiHttpException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiNetworkException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiSerializationException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiService
import com.thomaskioko.tvmaniac.core.networkutil.api.model.NoInternetException
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncError
import com.thomaskioko.tvmaniac.core.networkutil.api.model.SyncException
import com.thomaskioko.tvmaniac.core.view.ErrorAction
import com.thomaskioko.tvmaniac.data.backup.api.BackupExportException
import com.thomaskioko.tvmaniac.data.backup.api.model.BackupFailure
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

        underTest.mapError(error, ErrorAction.UpdateList) shouldBe "Trakt couldn't add 1 show to your list."
    }

    @Test
    fun `should map to the rejected list show message with the count given many rejected shows`() {
        val error = ListShowRejectedException(showCount = 2, provider = SyncProviderSource.TRAKT)

        underTest.mapError(error, null) shouldBe "Trakt couldn't add 2 shows to your list."
    }

    @Test
    fun `should name the action and the service given a timeout from TMDB`() {
        val error = networkError(ApiResponse.Error.NetworkFailure.Kind.Timeout, ApiService.Tmdb)

        underTest.mapError(error, ErrorAction.LoadShowDetails) shouldBe
            "Couldn't load show details. No response from TMDB. Check your connection and try again."
    }

    @Test
    fun `should leave out the service given a timeout with no service`() {
        val error = networkError(ApiResponse.Error.NetworkFailure.Kind.Timeout, service = null)

        underTest.mapError(error, ErrorAction.LoadSeason) shouldBe
            "Couldn't load the season. No response. Check your connection and try again."
    }

    @Test
    fun `should show only the cause given no action`() {
        val error = networkError(ApiResponse.Error.NetworkFailure.Kind.Connectivity, ApiService.Trakt)

        underTest.mapError(error, null) shouldBe "Can't reach Trakt. Check your connection and try again."
    }

    @Test
    fun `should say the device is offline given no connection`() {
        underTest.mapError(NoInternetException, ErrorAction.RefreshUpNext) shouldBe "Couldn't refresh Up Next. You're offline."
    }

    @Test
    fun `should say the service has problems given a server error`() {
        val error = ApiHttpException(code = 503, message = "HTTP 503", service = ApiService.Simkl)

        underTest.mapError(error, ErrorAction.Sync) shouldBe
            "Couldn't sync. Simkl is having problems. Try again in a few minutes."
    }

    @Test
    fun `should say the service no longer has it given a not found error`() {
        val error = SyncException(SyncError.Permanent.NotFound(service = ApiService.Tmdb))

        underTest.mapError(error, ErrorAction.LoadSeason) shouldBe "Couldn't load the season. TMDB no longer has this item."
    }

    @Test
    fun `should say the service is busy given too many requests`() {
        val error = ApiHttpException(code = 429, message = "HTTP 429", service = ApiService.Trakt)

        underTest.mapError(error, ErrorAction.MarkWatched) shouldBe
            "Couldn't mark it watched. Trakt is busy. Try again in a minute."
    }

    @Test
    fun `should ask to sign in again given an expired Trakt sign-in`() {
        val error = ApiHttpException(code = 401, message = "HTTP 401", service = ApiService.Trakt)

        underTest.mapError(error, ErrorAction.Sync) shouldBe
            "Couldn't sync. Your Trakt sign-in has expired. Sign in again to keep syncing."
    }

    @Test
    fun `should ask to update the app given TMDB refused the token`() {
        val error = ApiHttpException(code = 401, message = "HTTP 401", service = ApiService.Tmdb)

        underTest.mapError(error, ErrorAction.LoadShows) shouldBe
            "Couldn't load shows. Something went wrong with TMDB. Try again later or update the app."
    }

    @Test
    fun `should ask to update the app given a forbidden error`() {
        val error = ApiHttpException(code = 403, message = "HTTP 403", service = ApiService.Simkl)

        underTest.mapError(error, ErrorAction.SaveRating) shouldBe
            "Couldn't save your rating. Something went wrong with Simkl. Try again later or update the app."
    }

    @Test
    fun `should name the service without technical words given a decoding error`() {
        val error = ApiSerializationException(message = "Missing field", service = ApiService.Tmdb)

        underTest.mapError(error, ErrorAction.LoadShowDetails) shouldBe
            "Couldn't load show details. Something went wrong with TMDB. Try again later or update the app."
    }

    @Test
    fun `should ask to try again given an unknown error with an action`() {
        underTest.mapError(IllegalStateException("boom"), ErrorAction.SignOut) shouldBe "Couldn't sign out. Try again."
    }

    @Test
    fun `should show the generic message given an unknown error with no action`() {
        underTest.mapError(IllegalStateException("boom"), null) shouldBe "Something went wrong. Try again."
    }

    @Test
    fun `should map in German given the German locale`() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("de")
        val error = networkError(ApiResponse.Error.NetworkFailure.Kind.Timeout, ApiService.Tmdb)

        underTest.mapError(error, ErrorAction.LoadShowDetails) shouldBe
            "Seriendetails konnten nicht geladen werden. Keine Antwort von TMDB. " +
            "Prüfen Sie Ihre Verbindung und versuchen Sie es erneut."
    }

    @Test
    fun `should map in French given the French locale`() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("fr")
        val error = ApiHttpException(code = 500, message = "HTTP 500", service = ApiService.Trakt)

        underTest.mapError(error, ErrorAction.Sync) shouldBe
            "Impossible de synchroniser. Trakt rencontre des problèmes. Réessayez dans quelques minutes."
    }

    @Test
    fun `should avoid the word server given a server error with no service`() {
        val error = ApiHttpException(code = 500, message = "HTTP 500", service = null)

        underTest.mapError(error, ErrorAction.LoadShows) shouldBe
            "Couldn't load shows. Something went wrong. Try again in a few minutes."
    }

    @Test
    fun `should ask to try again given a failed account switch`() {
        underTest.mapError(AccountSwitchFailedException(target = SyncProviderSource.SIMKL), null) shouldBe "Couldn't switch accounts. Try again."
    }

    @Test
    fun `should use the polite form in French given two rejected shows`() {
        StringDesc.localeType = StringDesc.LocaleType.Custom("fr")
        val error = ListShowRejectedException(provider = SyncProviderSource.TRAKT, showCount = 2)

        underTest.mapError(error, null) shouldBe "Trakt n'a pas pu ajouter 2 séries à votre liste."
    }

    @Test
    fun `should say the backup was not saved given the saved file fails its check`() {
        val error = BackupExportException(reason = BackupFailure.VerificationFailed)

        underTest.mapError(error, null) shouldBe "Couldn't save the backup. Try another location."
    }

    private fun networkError(kind: ApiResponse.Error.NetworkFailure.Kind, service: ApiService?) =
        ApiNetworkException(kind = kind, message = "Network failure: $kind", service = service)
}
