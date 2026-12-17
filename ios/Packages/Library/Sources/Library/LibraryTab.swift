import Components
import DesignSystem
import Models
import SwiftUI
import TvManiacKit

public struct LibraryTab: View {
    private let presenter: LibraryPresenter
    @StateValue private var uiState: LibraryState
    @State private var showSortOptions = false

    public init(presenter: LibraryPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        LibraryScreen(
            state: uiState.toState(),
            emptySearchResultFormat: { query in String(\.label_watchlist_empty_result, parameter: query) },
            onQueryChanged: { presenter.dispatch(action: LibraryQueryChanged(query: $0)) },
            onQueryCleared: { presenter.dispatch(action: ClearLibraryQuery()) },
            onLayoutSelected: { target in
                presenter.dispatch(action: ChangeListStyleClicked(listStyle: target.toLibraryListStyle))
            },
            onUpgradeRequested: { presenter.dispatch(action: LibraryUpgradeClicked()) },
            onToggleSearch: { presenter.dispatch(action: ToggleSearchActive()) },
            onSortClicked: { showSortOptions = true },
            onShowClicked: { id in presenter.dispatch(action: LibraryShowClicked(showId: id)) }
        )
        .sheet(isPresented: $showSortOptions) {
            SortOptionsSheet(
                state: uiState,
                onSortOptionSelected: { sortOption in
                    presenter.dispatch(action: ChangeSortOption(sortOption: sortOption))
                },
                onGenreToggle: { genre in
                    presenter.dispatch(action: ToggleGenreFilter(genre: genre))
                },
                onStatusToggle: { status in
                    presenter.dispatch(action: ToggleStatusFilter(status: status))
                },
                onClearFilters: {
                    presenter.dispatch(action: ClearFilters())
                },
                onApplyFilters: {
                    showSortOptions = false
                }
            )
            .presentationDetents([.large])
        }
    }
}

private extension LibraryState {
    func toState() -> LibraryScreen.State {
        LibraryScreen.State(
            title: String(\.label_library_title),
            searchPlaceholder: String(\.label_search_placeholder),
            emptyText: String(\.generic_empty_content),
            isLoading: showLoading,
            isRefreshing: isRefreshing,
            isEmpty: isEmpty,
            layout: listStyle.toSwift(),
            isLayoutLocked: isListStyleLocked,
            layoutMenuCopy: LayoutMenuCopy(
                grid: String(\.label_layout_grid),
                list: String(\.label_layout_list),
                compact: String(\.label_layout_compact),
                detailed: String(\.label_layout_detailed),
                premiumSectionTitle: String(\.label_premium_badge),
                lockedAccessibilitySuffix: String(\.cd_locked),
                lockedHint: "\(String(\.label_layouts_locked_title)). \(String(\.label_layouts_locked_message))",
                upgradeActionName: String(\.label_upgrade_to_premium)
            ),
            isSearchActive: isSearchActive,
            query: query,
            gridItems: Array(items).map {
                LibraryGridItem(showId: $0.showId, title: $0.title, posterImageUrl: $0.posterImageUrl)
            },
            listItems: Array(items).map { $0.toSwift() }
        )
    }
}
