import Components
import DesignSystem
import SwiftUI
import TvManiac
import TvManiacKit

struct MyShowsSortOptionsSheet: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dismiss) private var dismiss

    let selectedSortOption: MyShowsSortOption
    let onSortOptionSelected: (MyShowsSortOption) -> Void

    var body: some View {
        NavigationStack {
            ScrollView(showsIndicators: false) {
                sortBySection
                    .padding(.horizontal)
                    .padding(.top, theme.spacing.medium)
            }
            .navigationBarTitleDisplayMode(.inline)
            .liquidGlassVariant(
                liquidGlass: { view in
                    view
                        .navigationTitle(String(\.label_library_sort_by))
                        .containerBackground(.clear, for: .navigation)
                        .toolbar {
                            ToolbarItem(placement: .topBarLeading) {
                                Button(role: .close) {
                                    dismiss()
                                }
                                .tint(theme.colors.onSurface)
                            }
                        }
                },
                legacy: { view in
                    view
                        .background(theme.colors.background)
                        .toolbar {
                            ToolbarItem(placement: .principal) {
                                Text(String(\.label_library_sort_by))
                                    .textStyle(theme.typography.titleMedium)
                                    .foregroundColor(theme.colors.onSurface)
                            }
                            ToolbarItem(placement: .navigationBarLeading) {
                                Button {
                                    dismiss()
                                } label: {
                                    Image(systemName: "xmark")
                                        .foregroundColor(theme.colors.onSurface)
                                }
                            }
                        }
                }
            )
        }
        .screenTag(MyShowsTestTags.shared.SORT_SHEET_TEST_TAG)
    }

    private var sortBySection: some View {
        FilterChipSection(
            title: String(\.label_library_sort_by),
            items: Array(MyShowsSortOption.entries),
            selectedItems: [selectedSortOption],
            labelProvider: { option in
                if option == MyShowsSortOption.addeddesc {
                    return String(\.label_library_sort_added_desc)
                }
                if option == MyShowsSortOption.addedasc {
                    return String(\.label_library_sort_added_asc)
                }
                if option == MyShowsSortOption.releaseddesc {
                    return String(\.label_library_sort_released_desc)
                }
                if option == MyShowsSortOption.releasedasc {
                    return String(\.label_library_sort_released_asc)
                }
                if option == MyShowsSortOption.titleasc {
                    return String(\.label_library_sort_title_asc)
                }
                if option == MyShowsSortOption.titledesc {
                    return String(\.label_library_sort_title_desc)
                }
                return String(\.label_library_sort_added_desc)
            },
            onItemToggle: { onSortOptionSelected($0) },
            collapsedItemCount: 6
        )
    }
}
