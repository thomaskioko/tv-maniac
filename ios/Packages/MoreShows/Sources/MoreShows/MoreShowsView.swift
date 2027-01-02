import Components
import DesignSystem
@_exported import MoreShowsUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct MoreShowsView: View {
    private let presenter: MoreShowsPresenter
    @StateValue private var uiState: MoreShowsState
    @State private var toast: Toast?

    public init(presenter: MoreShowsPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        MoreShowsScreen(
            state: uiState.toState(),
            toast: $toast,
            onItemAppear: { index in
                presenter.onItemVisible(index: Int32(index))
            },
            onLoadMore: {
                presenter.loadMore()
            },
            onAction: { id in
                presenter.dispatch(action: MoreShowClicked(showId: id))
            },
            onBack: {
                presenter.dispatch(action: MoreBackClicked())
            },
            onRetry: {
                presenter.dispatch(action: RetryLoadMore())
            },
            gridTag: MoreShowsTestTags.shared.GRID_TEST_TAG,
            cardTag: { MoreShowsTestTags.shared.showCard(traktId: $0) }
        )
        .refreshable {
            try? await presenter.refresh()
        }
        .onChange(of: uiState.errorMessage, initial: true) { _, message in
            if let message {
                toast = Toast(type: .error, message: message)
            }
        }
        .onChange(of: toast) { _, newValue in
            if newValue == nil, uiState.errorMessage != nil {
                presenter.dispatch(action: DismissErrorMessage())
            }
        }
    }
}

private extension MoreShowsState {
    func toState() -> MoreShowsScreen.State {
        MoreShowsScreen.State(
            title: categoryTitle ?? "",
            items: items.map { $0.toSwift() },
            isLoadingMore: isAppendLoading,
            hasNextPage: hasNextPage,
            loadError: appendError,
            retryLabel: String(.button_error_retry),
            inLibraryLabel: String(.cd_in_library),
            backLabel: String(.cd_back)
        )
    }
}
