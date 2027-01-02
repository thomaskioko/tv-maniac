import Components
import DesignSystem
import Models
import SwiftUI

public enum SearchScreenState {
    case loading
    case searchLoading
    case empty
    case searchResults(results: [SwiftSearchShow], isUpdating: Bool)
    case browsingGenres(genres: [SwiftGenreRow], recentSearches: [String] = [], isRefreshing: Bool)
    case error(message: String)
}

public struct SearchScreen: View {
    public struct State {
        public let title: String
        public let screenState: SearchScreenState
        public let searchPlaceholder: String
        public let emptyResultsMessage: String
        public let retryButtonText: String
        public let selectedCategory: String
        public let categories: [String]
        public let categoryTitle: String
        public let showLessLabel: String
        public let showMoreLabel: String
        public let seeAllLabel: String
        public let canChangeCategory: Bool
        public let recentSearchesTitle: String
        public let clearRecentSearchesText: String

        public init(
            title: String,
            screenState: SearchScreenState,
            searchPlaceholder: String,
            emptyResultsMessage: String,
            retryButtonText: String,
            showLessLabel: String,
            showMoreLabel: String,
            seeAllLabel: String,
            selectedCategory: String = "",
            categories: [String] = [],
            categoryTitle: String = "Category",
            canChangeCategory: Bool = false,
            recentSearchesTitle: String = "Recent searches",
            clearRecentSearchesText: String = "Clear"
        ) {
            self.title = title
            self.screenState = screenState
            self.searchPlaceholder = searchPlaceholder
            self.emptyResultsMessage = emptyResultsMessage
            self.retryButtonText = retryButtonText
            self.selectedCategory = selectedCategory
            self.categories = categories
            self.categoryTitle = categoryTitle
            self.showLessLabel = showLessLabel
            self.showMoreLabel = showMoreLabel
            self.seeAllLabel = seeAllLabel
            self.canChangeCategory = canChangeCategory
            self.recentSearchesTitle = recentSearchesTitle
            self.clearRecentSearchesText = clearRecentSearchesText
        }
    }

    @Environment(\.appTheme) private var theme

    private let state: State
    @Binding private var query: String
    private let screenTag: String?
    private let filterButtonTag: String?
    private let resultTag: (Int64) -> String?
    private let onShowClicked: (Int64) -> Void
    private let onRetry: () -> Void
    private let onBack: () -> Void
    private let onCategoryChanged: (String) -> Void
    private let onSubmit: () -> Void
    private let onRecentSearchSelected: (String) -> Void
    private let onClearRecentSearches: () -> Void
    private let onGenreMoreClicked: (String, String) -> Void

    @FocusState private var isSearchFocused: Bool
    @SwiftUI.State private var searchText: String = ""
    @SwiftUI.State private var showFilterSheet = false

    public init(
        state: State,
        query: Binding<String>,
        screenTag: String? = nil,
        filterButtonTag: String? = nil,
        resultTag: @escaping (Int64) -> String? = { _ in nil },
        onShowClicked: @escaping (Int64) -> Void,
        onRetry: @escaping () -> Void,
        onBack: @escaping () -> Void,
        onCategoryChanged: @escaping (String) -> Void = { _ in },
        onSubmit: @escaping () -> Void = {},
        onRecentSearchSelected: @escaping (String) -> Void = { _ in },
        onClearRecentSearches: @escaping () -> Void = {},
        onGenreMoreClicked: @escaping (String, String) -> Void = { _, _ in }
    ) {
        self.state = state
        _query = query
        self.screenTag = screenTag
        self.filterButtonTag = filterButtonTag
        self.resultTag = resultTag
        self.onShowClicked = onShowClicked
        self.onRetry = onRetry
        self.onBack = onBack
        self.onCategoryChanged = onCategoryChanged
        self.onSubmit = onSubmit
        self.onRecentSearchSelected = onRecentSearchSelected
        self.onClearRecentSearches = onClearRecentSearches
        self.onGenreMoreClicked = onGenreMoreClicked
    }

    public var body: some View {
        ScrollView(showsIndicators: false) {
            contentView
                .padding(.top, theme.spacing.medium)
        }
        .appScreen()
        .navigationTitle(state.title)
        .toolbar { toolbarContent }
        .toolbar { DefaultToolbarItem(kind: .search, placement: .bottomBar) }
        .searchable(text: $searchText, prompt: state.searchPlaceholder)
        .searchFocused($isSearchFocused)
        .onSubmit(of: .search) { onSubmit() }
        .onChange(of: searchText) { _, newValue in
            if newValue != query {
                query = newValue
            }
        }
        .onChange(of: query) { _, newValue in
            if newValue.isEmpty, !searchText.isEmpty {
                searchText = ""
            }
        }
        .onAppear { searchText = query }
        .screenTag(screenTag)
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(true)
        .disableAutocorrection(true)
        .textInputAutocapitalization(.never)
        .sheet(isPresented: $showFilterSheet) {
            filterSheetContent
                .presentationDetents([.height(200)])
        }
    }

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            Button(action: onBack) {
                Image(systemName: "chevron.left")
            }
            .tint(theme.colors.onSurface)
        }
        if state.canChangeCategory {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    showFilterSheet = true
                } label: {
                    Image(systemName: "line.3.horizontal.decrease")
                }
                .testTag(filterButtonTag)
                .tint(theme.colors.onSurface)
            }
        }
    }

    private var filterSheetContent: some View {
        VStack(spacing: theme.spacing.medium) {
            FilterChipSection(
                title: state.categoryTitle,
                items: state.categories,
                selectedItems: Set([state.selectedCategory]),
                labelProvider: { $0 },
                onItemToggle: { category in
                    onCategoryChanged(category)
                    showFilterSheet = false
                },
                showLessLabel: state.showLessLabel,
                showMoreLabel: state.showMoreLabel
            )
            .padding(.horizontal, theme.spacing.medium)
            .padding(.top, theme.spacing.medium)

            Spacer()
        }
    }

    @ViewBuilder
    private var contentView: some View {
        switch state.screenState {
        case .loading:
            loadingView
                .transition(.opacity)
        case .searchLoading:
            SearchResultsShimmerView()
                .transition(.opacity)
        case .empty:
            emptyStateView
                .transition(.opacity)
        case let .searchResults(results, isUpdating):
            searchResultsView(results: results, isUpdating: isUpdating)
                .transition(.opacity)
        case let .browsingGenres(genres, recentSearches, isRefreshing):
            genreRowsSection(genreRows: genres, recentSearches: recentSearches, isUpdating: isRefreshing)
        case let .error(message):
            errorView(message: message)
                .transition(.opacity)
        }
    }

    private func genreRowsSection(genreRows: [SwiftGenreRow], recentSearches: [String], isUpdating: Bool) -> some View {
        VStack(spacing: 0) {
            if isUpdating {
                ProgressView()
                    .progressViewStyle(CircularProgressViewStyle())
                    .scaleEffect(1.5)
                    .tint(theme.colors.accent)
                    .padding(.horizontal)
                    .padding(.bottom, theme.spacing.xSmall)
            }

            if !recentSearches.isEmpty {
                RecentSearchesSectionView(
                    title: state.recentSearchesTitle,
                    clearButtonText: state.clearRecentSearchesText,
                    recentSearches: recentSearches,
                    onRecentSearchSelected: onRecentSearchSelected,
                    onClearRecentSearches: onClearRecentSearches
                )
            }

            ForEach(genreRows, id: \.id) { genreRow in
                HorizontalShowContentView(
                    title: genreRow.name,
                    subtitle: genreRow.subtitle,
                    chevronStyle: .withTitle(state.seeAllLabel),
                    items: genreRow.shows,
                    onClick: { id in
                        onShowClicked(id)
                    },
                    onMoreClicked: {
                        onGenreMoreClicked(genreRow.id, genreRow.name)
                    }
                )
            }
        }
    }

    private func searchResultsView(results: [SwiftSearchShow], isUpdating: Bool) -> some View {
        VStack {
            if isUpdating {
                LoadingIndicatorView()
            }

            SearchResultsGridView(
                items: results,
                itemTag: resultTag,
                onClick: { id in
                    onShowClicked(id)
                }
            )
        }
    }

    private var loadingView: some View {
        CenteredFullScreenView {
            LoadingIndicatorView()
        }
    }

    private var emptyStateView: some View {
        EmptyStateView(
            systemName: "exclamationmark.magnifyingglass",
            title: state.emptyResultsMessage
        )
    }

    private func errorView(message: String) -> some View {
        EmptyStateView(
            systemName: "exclamationmark.arrow.triangle.2.circlepath",
            title: message,
            buttonText: state.retryButtonText,
            action: onRetry
        )
        .frame(height: 200)
    }
}
