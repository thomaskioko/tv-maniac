import Components
import DesignSystem
import SwiftUI

public struct ListsScreen: View {
    @Environment(\.appTheme) private var theme

    private let state: State
    private let backButtonAccessibilityLabel: String
    private let onBack: () -> Void
    private let onListClicked: (Int64) -> Void

    public init(
        state: State,
        backButtonAccessibilityLabel: String = "",
        onBack: @escaping () -> Void = {},
        onListClicked: @escaping (Int64) -> Void = { _ in }
    ) {
        self.state = state
        self.backButtonAccessibilityLabel = backButtonAccessibilityLabel
        self.onBack = onBack
        self.onListClicked = onListClicked
    }

    public var body: some View {
        stateBody
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarBackButtonHidden(true)
            .swipeBackGesture(onSwipe: onBack)
            .appScreen()
            .navigationTitle(state.title)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(action: onBack) {
                        Image(systemName: "chevron.left")
                    }
                    .tint(theme.colors.onSurface)
                    .accessibilityLabel(backButtonAccessibilityLabel)
                }
            }
    }

    @ViewBuilder
    private var stateBody: some View {
        if state.isLoading {
            loadingPlaceholder
        } else if let errorMessage = state.errorMessage {
            EmptyStateView(systemName: "exclamationmark.triangle", title: errorMessage)
        } else if state.lists.isEmpty {
            EmptyStateView(title: state.emptyMessage)
        } else {
            contentScrollView
        }
    }

    private var loadingPlaceholder: some View {
        ScrollView(showsIndicators: false) {
            LazyVGrid(columns: gridColumns, spacing: theme.spacing.small) {
                ForEach(0 ..< 4, id: \.self) { _ in
                    ShimmerView(cornerRadius: theme.shapes.large)
                        .frame(height: ListCollageCard.cardSize.height)
                }
            }
            .padding(.horizontal, theme.spacing.medium)
        }
        .contentMargins(.top, theme.spacing.small)
    }

    private var contentScrollView: some View {
        ScrollView(showsIndicators: false) {
            LazyVGrid(columns: gridColumns, spacing: theme.spacing.small) {
                ForEach(state.lists) { list in
                    ListCollageCard(list: list, fillsAvailableWidth: true, onClick: { onListClicked(list.id) })
                }
            }
            .padding(.horizontal, theme.spacing.medium)
            .padding(.bottom, theme.spacing.large)
        }
        .contentMargins(.top, theme.spacing.small)
    }

    private var gridColumns: [GridItem] {
        [
            GridItem(.flexible(), spacing: theme.spacing.small),
            GridItem(.flexible(), spacing: theme.spacing.small),
        ]
    }
}
