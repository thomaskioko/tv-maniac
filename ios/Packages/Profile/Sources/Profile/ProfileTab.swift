import Components
import DesignSystem
import Models
import ProfileUI
import SwiftUI
import TvManiacKit

public struct ProfileTab: View {
    @Environment(ToastManager.self) private var toastManager

    private let presenter: ProfilePresenter
    @StateValue private var uiState: ProfileState

    public init(presenter: ProfilePresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        ProfileScreen(
            state: uiState.toState(),
            settingsButtonTag: ProfileTestTags.shared.SETTINGS_BUTTON_TEST_TAG,
            statisticsRowTag: ProfileTestTags.shared.STATISTICS_ROW_TEST_TAG,
            onSettingsClicked: { presenter.dispatch(action: ProfileActionSettingsClicked()) },
            onProviderSelected: { id in
                presenter.dispatch(action: ProfileActionLoginClicked(provider: id == ProfileSyncProvider.simkl.name ? .simkl : .trakt))
            },
            onViewListsClicked: { presenter.dispatch(action: ProfileActionViewListsClicked()) },
            onListClicked: { listId, name in
                presenter.dispatch(action: ProfileActionListClicked(listId: listId, name: name))
            },
            onRetryLists: { presenter.dispatch(action: ProfileActionRefreshProfile()) },
            onShowClicked: { showId in presenter.dispatch(action: ProfileActionShowClicked(showId: showId)) },
            onRecentEpisodeClicked: { item in
                presenter.dispatch(action: ProfileActionEpisodeClicked(
                    showId: item.showId,
                    episodeId: item.episodeId.map { KotlinLong(value: $0) }
                ))
            },
            onRetryProgress: { presenter.dispatch(action: ProfileActionRefreshProfile()) },
            onViewStatistics: { presenter.dispatch(action: ProfileActionStatisticsClicked()) }
        )
        .onChange(of: uiState.errorMessage, initial: true) { _, errorMessage in
            if let errorMessage {
                toastManager.show(
                    type: .error,
                    title: String(.label_error),
                    message: errorMessage.message,
                    onDismiss: { presenter.dispatch(action: ProfileActionMessageShown(id: errorMessage.id)) }
                )
            }
        }
        .screenTag(ProfileTestTags.shared.SCREEN_TEST_TAG)
    }
}

private extension ProfileState {
    func toState() -> ProfileScreen.State {
        ProfileScreen.State(
            title: labels.title,
            isLoading: showLoading,
            userProfile: swiftUserProfile,
            editButtonLabel: labels.editButton,
            statsTitle: labels.statsTitle,
            watchTimeLabel: labels.watchTime,
            monthsLabel: labels.monthsShort,
            daysLabel: labels.daysShort,
            hoursLabel: labels.hoursShort,
            episodesWatchedLabel: labels.episodesWatched,
            showsWatchedLabel: labels.showsWatched,
            listsLabel: labels.lists,
            listsViewLabel: labels.viewButton,
            userListsTitle: labels.userListsTitle,
            viewAllLabel: labels.viewAllButton,
            retryLabel: labels.retry,
            userLists: userLists.toSwiftSectionState(),
            progressTitle: labels.progressTitle,
            inProgressLabel: labels.inProgressFilter,
            completedLabel: labels.completedFilter,
            progressEmptyLabel: labels.progressEmpty,
            inProgress: inProgress.toSwiftShowSectionState(),
            completed: completed.toSwiftShowSectionState(),
            recentlyWatchedTitle: labels.recentlyWatchedTitle,
            recentlyWatched: recentlyWatched.toSwiftRecentSectionState(),
            favoritesTitle: labels.favoritesTitle,
            favorites: favorites.toSwiftShowSectionState(),
            unauthenticatedTitle: labels.unauthenticatedTitle,
            authTitle: labels.authTitle,
            authDescription: labels.authDescription,
            isAuthenticated: authenticated,
            featureItems: swiftFeatureItems,
            authProviders: swiftAuthProviders
        )
    }

    private var swiftUserProfile: SwiftProfileInfo? {
        userProfile.map { profile in
            SwiftProfileInfo(
                username: profile.username,
                fullName: profile.fullName,
                avatarUrl: profile.avatarUrl,
                backgroundUrl: profile.backgroundUrl,
                stats: profile.stats.map { stats in
                    SwiftProfileStats(
                        showsWatched: stats.showsWatched,
                        episodesWatched: stats.episodesWatched,
                        months: stats.months,
                        days: stats.days,
                        hours: stats.hours,
                        listCount: listCount
                    )
                }
            )
        }
    }

    private var swiftFeatureItems: [SwiftFeatureItem] {
        [
            SwiftFeatureItem(
                id: "discover",
                iconName: "magnifyingglass",
                title: labels.featureDiscoverTitle,
                description: labels.featureDiscoverDescription
            ),
            SwiftFeatureItem(
                id: "track",
                iconName: "tv",
                title: labels.featureTrackTitle,
                description: labels.featureTrackDescription
            ),
            SwiftFeatureItem(
                id: "manage",
                iconName: "rectangle.stack",
                title: labels.featureManageTitle,
                description: labels.featureManageDescription
            ),
            SwiftFeatureItem(
                id: "more",
                iconName: "sparkles",
                title: labels.featureMoreTitle,
                description: labels.featureMoreDescription
            ),
        ]
    }

    private var swiftAuthProviders: [SwiftAuthProvider] {
        authProviders.compactMap { $0 as? ProfileAuthProvider }.map { option in
            SwiftAuthProvider(
                id: option.provider.name,
                label: option.label,
                logoName: option.provider == .simkl ? "SimklMono" : "TraktMono"
            )
        }
    }
}

private extension SectionState {
    func toSwiftSectionState() -> SwiftSectionState<ListCollageItem> {
        switch self {
        case is SectionStateLoading:
            return .loading
        case is SectionStateEmpty:
            return .empty
        case let error as SectionStateError:
            return .error(error.message.message)
        case let content as SectionStateContent<ProfileListItem>:
            let items = content.items.compactMap { $0 as? ProfileListItem }.map { item in
                ListCollageItem(
                    id: item.id,
                    name: item.name,
                    itemCountLabel: item.itemCountLabel,
                    posterUrls: item.posterUrls
                )
            }
            return .content(items)
        default:
            return .empty
        }
    }

    func toSwiftShowSectionState() -> SwiftSectionState<SwiftProfileShow> {
        switch self {
        case is SectionStateLoading:
            return .loading
        case is SectionStateEmpty:
            return .empty
        case let error as SectionStateError:
            return .error(error.message.message)
        case let content as SectionStateContent<ProfileShowItem>:
            let items = content.items.compactMap { $0 as? ProfileShowItem }.map { item in
                SwiftProfileShow(
                    id: item.showId,
                    title: item.title,
                    posterUrl: item.posterUrl
                )
            }
            return .content(items)
        default:
            return .empty
        }
    }

    func toSwiftRecentSectionState() -> SwiftSectionState<SwiftProfileRecentShow> {
        switch self {
        case is SectionStateLoading:
            return .loading
        case is SectionStateEmpty:
            return .empty
        case let error as SectionStateError:
            return .error(error.message.message)
        case let content as SectionStateContent<ProfileRecentItem>:
            let items = content.items.compactMap { $0 as? ProfileRecentItem }.map { item in
                SwiftProfileRecentShow(
                    showId: item.showId,
                    title: item.title,
                    posterUrl: item.posterUrl,
                    episodeLabel: item.episodeLabel,
                    episodeId: item.episodeId?.int64Value
                )
            }
            return .content(items)
        default:
            return .empty
        }
    }
}
