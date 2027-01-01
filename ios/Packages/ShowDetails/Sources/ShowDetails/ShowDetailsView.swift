import Components
import DesignSystem
import ShowDetailsUI
import SwiftUI
import TvManiacKit

public struct ShowDetailsView: View {
    @Environment(\.appTheme) private var theme
    private let presenter: ShowDetailsPresenter
    @StateValue private var hostState: ShowDetailsState
    @StateValue private var headerState: ShowDetailsHeaderState
    @StateValue private var seasonsEpisodesState: ShowDetailsSeasonsEpisodesState
    @State private var toast: Toast?

    public init(presenter: ShowDetailsPresenter) {
        self.presenter = presenter
        _hostState = .init(presenter.stateValue)
        _headerState = .init(presenter.headerPresenter.stateValue)
        _seasonsEpisodesState = .init(presenter.seasonsEpisodesPresenter.stateValue)
    }

    public var body: some View {
        ShowDetailsScreen(
            state: ShowDetailsScreen.State(
                title: headerState.title,
                overview: headerState.overview,
                headerImageUrl: headerState.headerImageUrl,
                logoImageUrl: headerState.logoImageUrl,
                status: headerState.status,
                year: headerState.year,
                language: headerState.language,
                communityRating: headerState.communityRating as? Double,
                communityVotes: headerState.communityVotes as? Int64,
                userRating: headerState.userRating as? Int,
                numberOfSeasons: Int(seasonsEpisodesState.numberOfSeasons)
            ),
            toast: $toast,
            seasonCountFormat: { count in String(.season_count, quantity: count) },
            votesCountFormat: { count in String(.rating_votes_count, quantity: count) },
            showMoreLabel: String(.label_library_filter_show_more),
            showLessLabel: String(.label_library_filter_show_less),
            isRefreshing: hostState.isRefreshing,
            refreshLabel: String(.cd_refresh),
            refreshingLabel: String(.cd_refreshing),
            backButtonTag: ShowDetailsTestTags.shared.BACK_BUTTON_TEST_TAG,
            refreshButtonTag: ShowDetailsTestTags.shared.REFRESH_BUTTON_TEST_TAG,
            onBack: { presenter.dispatch(action: ShowDetailsBackClicked()) },
            onRefresh: { presenter.dispatch(action: ShowDetailsReload()) }
        ) {
            ShowDetailsHeaderSection(presenter: presenter.headerPresenter)
                .padding(.top, theme.spacing.xSmall)
        } content: {
            ShowDetailsContentSections(
                presenter: presenter,
                showStatus: headerState.status
            )
        }
        .screenTag(ShowDetailsTestTags.shared.SHOW_DETAILS_SCREEN_TEST_TAG)
        .showToast($toast, for: hostState.message) { id in
            presenter.dispatch(action: ShowDetailsMessageShown(id: id))
        }
        .tintedPage(imageUrl: headerState.headerImageUrl)
    }
}

private struct ShowDetailsContentSections: View {
    @Environment(\.appTheme) private var theme
    let presenter: ShowDetailsPresenter
    let showStatus: String?

    var body: some View {
        VStack(spacing: theme.spacing.medium) {
            ShowDetailsProvidersSection(presenter: presenter.providersPresenter)
            ShowDetailsSeasonEpisodesSection(
                presenter: presenter.seasonsEpisodesPresenter,
                showStatus: showStatus
            )
            ShowDetailsTrailersSection(presenter: presenter.trailersPresenter)
            ShowDetailsCastSection(presenter: presenter.castPresenter)
            ShowDetailsSimilarSection(presenter: presenter.similarPresenter)
            ShowDetailsRecommendedSection(presenter: presenter.recommendedPresenter)
        }
    }
}
