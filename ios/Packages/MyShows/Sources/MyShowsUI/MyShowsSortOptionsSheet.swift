import Components
import DesignSystem
import SwiftUI

public struct MyShowsSortOptionsSheet: View {
    public struct Option: Hashable {
        public let id: String
        public let label: String

        public init(id: String, label: String) {
            self.id = id
            self.label = label
        }
    }

    @Environment(\.appTheme) private var theme
    @Environment(\.dismiss) private var dismiss

    private let title: String
    private let showLessLabel: String
    private let showMoreLabel: String
    private let options: [Option]
    private let selectedOption: Option
    private let screenTag: String?
    private let onOptionSelected: (Option) -> Void

    public init(
        title: String,
        showLessLabel: String,
        showMoreLabel: String,
        options: [Option],
        selectedOption: Option,
        screenTag: String? = nil,
        onOptionSelected: @escaping (Option) -> Void
    ) {
        self.title = title
        self.showLessLabel = showLessLabel
        self.showMoreLabel = showMoreLabel
        self.options = options
        self.selectedOption = selectedOption
        self.screenTag = screenTag
        self.onOptionSelected = onOptionSelected
    }

    public var body: some View {
        NavigationStack {
            ScrollView(showsIndicators: false) {
                sortBySection
                    .padding(.horizontal)
                    .padding(.top, theme.spacing.medium)
            }
            .navigationBarTitleDisplayMode(.inline)
            .navigationTitle(title)
            .containerBackground(.clear, for: .navigation)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(role: .close) {
                        dismiss()
                    }
                    .tint(theme.colors.onSurface)
                }
            }
        }
        .screenTag(screenTag)
    }

    private var sortBySection: some View {
        FilterChipSection(
            title: title,
            items: options,
            selectedItems: [selectedOption],
            labelProvider: \.label,
            onItemToggle: { onOptionSelected($0) },
            collapsedItemCount: 6,
            showLessLabel: showLessLabel,
            showMoreLabel: showMoreLabel
        )
    }
}
