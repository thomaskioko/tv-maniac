import Components
import DesignSystem
import DiscoverUI
import Models
import SwiftUI
import TvManiacKit

struct DiscoverFeaturedSection: View {
    private let presenter: DiscoverFeaturedPresenter
    @StateValue private var state: DiscoverFeaturedState
    @StateObject private var store = SettingsAppStorage.shared
    @State private var currentIndex: Int
    @State private var selectedShow: SwiftShow?
    @State private var isDraggingCarousel: Bool = false

    init(presenter: DiscoverFeaturedPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
        _currentIndex = State(initialValue: SettingsAppStorage.shared.savedIndex)
    }

    var body: some View {
        DiscoverFeaturedContent(
            shows: state.featuredShowsSwift,
            currentIndex: $currentIndex,
            selectedShow: $selectedShow,
            isDraggingCarousel: $isDraggingCarousel,
            pagerTag: DiscoverTestTags.shared.FEATURED_PAGER_TEST_TAG,
            onShowClicked: { id in
                presenter.dispatch(action: FeaturedShowClicked(showId: id))
            },
            onIndexChanged: { index in
                store.savedIndex = index
            }
        )
    }
}
