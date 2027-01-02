import Components
import DesignSystem
@_exported import MoreShowsUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct MoreShowsView: View {
    private let presenter: MoreShowsPresenter
    @StateValue private var uiState: MoreShowsState

    public init(presenter: MoreShowsPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        MoreShowsContent(
            uiState: uiState,
            onItemAppear: { presenter.onItemVisible(index: Int32($0)) },
            onLoadMore: { presenter.loadMore() },
            onRefresh: { try? await presenter.refresh() },
            onAction: { presenter.dispatch(action: $0) }
        )
    }
}

public struct UpcomingMonthView: View {
    private let presenter: UpcomingMonthPresenter
    @StateValue private var uiState: MoreShowsState

    public init(presenter: UpcomingMonthPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        MoreShowsContent(
            uiState: uiState,
            onItemAppear: { presenter.onItemVisible(index: Int32($0)) },
            onLoadMore: { presenter.loadMore() },
            onRefresh: { try? await presenter.refresh() },
            onAction: { presenter.dispatch(action: $0) }
        )
    }
}

private struct MoreShowsContent: View {
    let uiState: MoreShowsState
    let onItemAppear: (Int) -> Void
    let onLoadMore: () -> Void
    let onRefresh: () async -> Void
    let onAction: (MoreShowsActions) -> Void

    @State private var toast: Toast?

    var body: some View {
        MoreShowsScreen(
            state: uiState.toState(),
            toast: $toast,
            onItemAppear: onItemAppear,
            onLoadMore: onLoadMore,
            onAction: { onAction(MoreShowClicked(showId: $0)) },
            onBack: { onAction(MoreBackClicked()) },
            onRetry: { onAction(RetryLoadMore()) },
            gridTag: MoreShowsTestTags.shared.GRID_TEST_TAG,
            cardTag: { MoreShowsTestTags.shared.showCard(traktId: $0) },
            dateFormat: { String(.cd_show_starts, parameter: $0) }
        )
        .refreshable {
            await onRefresh()
        }
        .onChange(of: uiState.errorMessage, initial: true) { _, message in
            if let message {
                toast = Toast(type: .error, message: message)
            }
        }
        .onChange(of: toast) { _, newValue in
            if newValue == nil, uiState.errorMessage != nil {
                onAction(DismissErrorMessage())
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
