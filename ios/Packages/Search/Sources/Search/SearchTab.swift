import Components
import DesignSystem
import SearchUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct SearchTab: View {
    private let presenter: SearchShowsPresenter
    @StateValue private var uiState: SearchShowState

    public init(presenter: SearchShowsPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    private var searchQueryBinding: Binding<String> {
        BindingFactories.searchQuery(
            get: { uiState.query },
            onChanged: { presenter.dispatch(action: QueryChanged(query: $0)) },
            onCleared: { presenter.dispatch(action: ClearQuery()) }
        )
    }

    public var body: some View {
        let categoryLabels = Array(uiState.categories).map { $0 as CategoryItem }

        SearchScreen(
            state: uiState.toState(categoryLabels: categoryLabels),
            query: searchQueryBinding,
            screenTag: SearchTestTags.shared.SCREEN_TEST_TAG,
            filterButtonTag: SearchTestTags.shared.FILTER_BUTTON_TEST_TAG,
            resultTag: { SearchTestTags.shared.resultItem(traktId: $0) },
            onShowClicked: { id in presenter.dispatch(action: SearchShowClicked(showId: id)) },
            onRetry: { presenter.dispatch(action: ReloadShowContent()) },
            onBack: { presenter.dispatch(action: BackClicked__()) },
            onCategoryChanged: { label in
                if let item = categoryLabels.first(where: { $0.label == label }) {
                    presenter.dispatch(action: CategoryChanged(category: item.category))
                }
            },
            onSubmit: { presenter.dispatch(action: SearchSubmitted()) },
            onRecentSearchSelected: { query in presenter.dispatch(action: RecentSearchClicked(query: query)) },
            onClearRecentSearches: { presenter.dispatch(action: ClearRecentSearches()) },
            onGenreMoreClicked: { slug, name in
                presenter.dispatch(action: GenreMoreClicked(slug: slug, name: name))
            }
        )
    }
}

private extension SearchShowState {
    func toState(categoryLabels: [CategoryItem]) -> SearchScreen.State {
        SearchScreen.State(
            title: String(.label_search_title),
            screenState: uiState.toScreenState(),
            searchPlaceholder: String(.label_search_placeholder),
            emptyResultsMessage: String(.label_search_empty_results),
            retryButtonText: String(.button_error_retry),
            showLessLabel: String(.label_library_filter_show_less),
            showMoreLabel: String(.label_library_filter_show_more),
            seeAllLabel: String(.btn_see_all),
            selectedCategory: categoryLabels.first { $0.category == selectedCategory }?.label ?? "",
            categories: categoryLabels.map(\.label),
            categoryTitle: categoryTitle,
            canChangeCategory: canChangeCategory,
            recentSearchesTitle: String(.label_search_recent),
            clearRecentSearchesText: String(.btn_search_clear_recent)
        )
    }
}

private extension SearchUiState {
    func toScreenState() -> SearchScreenState {
        switch self {
        case is SearchUiStateInitialLoading:
            .loading
        case is SearchUiStateSearchLoading:
            .searchLoading
        case is SearchUiStateSearchEmpty:
            .empty
        case let state as SearchUiStateSearchResults:
            .searchResults(
                results: state.results.map { ($0 as ShowItem).toSwift() },
                isUpdating: state.isUpdating
            )
        case let state as SearchUiStateBrowsingGenres:
            .browsingGenres(
                genres: Array(state.genreRows).map { $0.toSwift() },
                recentSearches: Array(state.recentSearches),
                isRefreshing: state.isRefreshing
            )
        case let state as SearchUiStateError:
            .error(message: state.message)
        default:
            .loading
        }
    }
}
