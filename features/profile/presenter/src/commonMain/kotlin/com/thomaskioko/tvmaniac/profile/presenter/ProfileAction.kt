package com.thomaskioko.tvmaniac.profile.presenter

import com.thomaskioko.tvmaniac.profile.presenter.model.ProfileSyncProvider

public sealed interface ProfileAction {
    public data class LoginClicked(val provider: ProfileSyncProvider) : ProfileAction

    public data object SettingsClicked : ProfileAction

    public data object StatisticsClicked : ProfileAction

    public data object ViewListsClicked : ProfileAction

    public data class ListClicked(val listId: Long, val name: String) : ProfileAction

    public data object RefreshProfile : ProfileAction

    public data class ShowClicked(val showId: Long) : ProfileAction

    public data class EpisodeClicked(val showId: Long, val episodeId: Long?) : ProfileAction

    public data class MessageShown(val id: Long) : ProfileAction
}
