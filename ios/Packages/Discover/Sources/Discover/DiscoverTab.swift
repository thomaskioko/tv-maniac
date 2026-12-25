import Components
import DesignSystem
import DiscoverUI
import SwiftUI
import TvManiacKit

public struct DiscoverTab: View {
    private let presenter: DiscoverShowsPresenter
    @StateValue private var hostState: DiscoverViewState
    @State private var toast: Toast?

    public init(presenter: DiscoverShowsPresenter) {
        self.presenter = presenter
        _hostState = .init(presenter.stateValue)
    }

    public var body: some View {
        DiscoverScreen(
            state: DiscoverScreen.State(
                title: String(.label_discover_title),
                isLoading: hostState.isLoading,
                isEmpty: hostState.isEmpty,
                showError: hostState.showError,
                errorMessage: hostState.loadError,
                isRefreshing: hostState.isRefreshing,
                emptyContentText: String(.generic_empty_content),
                emptyMessageText: String(.label_discover_empty_message),
                retryText: String(.button_error_retry)
            ),
            toast: $toast,
            searchButtonTag: DiscoverTestTags.shared.SEARCH_BUTTON_TEST_TAG,
            onSearchClicked: { presenter.dispatch(action: SearchIconClicked()) },
            onRefresh: { presenter.dispatch(action: RefreshData()) }
        ) {
            DiscoverFeaturedSection(presenter: presenter.featuredPresenter)
            DiscoverSectionsContent(presenter: presenter)
        }
        .showToast($toast, for: hostState.message) { id in
            presenter.dispatch(action: MessageShown(id: id))
        }
        .screenTag(DiscoverTestTags.shared.SCREEN_TEST_TAG)
    }
}

private struct DiscoverSectionsContent: View {
    @Environment(\.appTheme) private var appTheme
    let presenter: DiscoverShowsPresenter
    @StateValue private var startWatchingState: DiscoverStartWatchingState

    init(presenter: DiscoverShowsPresenter) {
        self.presenter = presenter
        _startWatchingState = .init(presenter.startWatchingPresenter.stateValue)
    }

    var body: some View {
        VStack {
            DiscoverUpNextSection(presenter: presenter.upNextPresenter)
            if startWatchingState.startWatchingVisible {
                DiscoverStartWatchingSection(presenter: presenter.startWatchingPresenter)
            }
            DiscoverCatalogSection(presenter: presenter.catalogPresenter)
        }
        .padding(.top, appTheme.spacing.medium)
        .background(.appBackground)
        .offset(y: -10)
    }
}
