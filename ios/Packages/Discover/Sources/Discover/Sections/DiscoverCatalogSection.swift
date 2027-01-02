import Components
import DesignSystem
import DiscoverUI
import Models
import SwiftUI
import TvManiacKit

struct DiscoverCatalogSection: View {
    private let presenter: DiscoverCatalogPresenter
    @StateValue private var state: DiscoverCatalogState

    init(presenter: DiscoverCatalogPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        DiscoverCatalogContent(
            trendingTitle: state.trendingTitle,
            upcomingTitle: state.upcomingTitle,
            popularTitle: state.popularTitle,
            topRatedTitle: state.topRatedTitle,
            seeAllLabel: String(.btn_see_all),
            captionLabels: .init(
                scoreFormat: { String(.cd_show_score, parameter: $0) },
                dateFormat: { String(.cd_show_starts, parameter: $0) },
                inLibrary: String(.cd_in_library)
            ),
            trendingShows: state.trendingShowsSwift,
            upcomingShows: state.upcomingShowsSwift,
            popularShows: state.popularShowsSwift,
            topRatedShows: state.topRatedShowsSwift,
            trendingVisible: state.trendingVisible,
            upcomingVisible: state.upcomingVisible,
            popularVisible: state.popularVisible,
            topRatedVisible: state.topRatedVisible,
            trendingCardTag: { DiscoverTestTags.shared.showCard(rowKey: DiscoverTestTags.shared.ROW_KEY_TRENDING, traktId: $0) },
            trendingMoreTag: DiscoverTestTags.shared.moreButton(rowKey: DiscoverTestTags.shared.ROW_KEY_TRENDING),
            upcomingCardTag: { DiscoverTestTags.shared.showCard(rowKey: DiscoverTestTags.shared.ROW_KEY_UPCOMING, traktId: $0) },
            upcomingMoreTag: DiscoverTestTags.shared.moreButton(rowKey: DiscoverTestTags.shared.ROW_KEY_UPCOMING),
            popularCardTag: { DiscoverTestTags.shared.showCard(rowKey: DiscoverTestTags.shared.ROW_KEY_POPULAR, traktId: $0) },
            popularMoreTag: DiscoverTestTags.shared.moreButton(rowKey: DiscoverTestTags.shared.ROW_KEY_POPULAR),
            topRatedCardTag: { DiscoverTestTags.shared.showCard(rowKey: DiscoverTestTags.shared.ROW_KEY_TOP_RATED, traktId: $0) },
            topRatedMoreTag: DiscoverTestTags.shared.moreButton(rowKey: DiscoverTestTags.shared.ROW_KEY_TOP_RATED),
            onShowClicked: { id in
                presenter.dispatch(action: CatalogShowClicked(showId: id))
            },
            onTrendingMoreClicked: {
                presenter.dispatch(action: TrendingMoreClicked())
            },
            onUpcomingMoreClicked: {
                presenter.dispatch(action: UpcomingMoreClicked())
            },
            onPopularMoreClicked: {
                presenter.dispatch(action: PopularMoreClicked())
            },
            onTopRatedMoreClicked: {
                presenter.dispatch(action: TopRatedMoreClicked())
            }
        )
    }
}
