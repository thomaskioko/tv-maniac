import Components
import DesignSystem
import SwiftUI

struct SectionBrowseChips: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    let rows: [SectionBrowseScreen.Row]
    let selectedId: String?
    let isLoading: Bool
    let chipTag: ((String) -> String)?
    let onChipClicked: (String) -> Void

    var body: some View {
        ScrollViewReader { proxy in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: theme.spacing.xSmall) {
                    ForEach(rows) { row in
                        FilterChip(label: row.title, isSelected: row.id == selectedId) { onChipClicked(row.id) }
                            .accessibilityAddTraits(row.id == selectedId ? .isSelected : [])
                            .testTag(chipTag?(row.id))
                            .id(row.id)
                    }
                    if isLoading {
                        ForEach(0 ..< DimensionConstants.loadingChips, id: \.self) { _ in
                            FilterChip(label: DimensionConstants.loadingLabel, isSelected: false, onTap: {})
                                .hidden()
                                .overlay { ShimmerView(cornerRadius: theme.shapes.medium) }
                        }
                        .accessibilityHidden(true)
                    }
                }
                .padding(.horizontal, theme.spacing.medium)
                .padding(.vertical, theme.spacing.xSmall)
            }
            .onChange(of: selectedId) { _, id in
                withAnimation(reduceMotion ? nil : .default) { proxy.scrollTo(id) }
            }
        }
    }
}

private enum DimensionConstants {
    static let loadingChips = 6
    static let loadingLabel = "Adventure"
}

#Preview {
    SectionBrowseChips(
        rows: [.init(id: "all", title: "All", shows: []), .init(id: "genre:action", title: "Action", shows: [])],
        selectedId: "all",
        isLoading: true,
        chipTag: nil,
        onChipClicked: { _ in }
    )
    .appPreview()
}
