import Components
import SnapshotTestingLib
import SwiftUI
import XCTest

class FilterChipSectionTest: SnapshotTestCase {
    func test_filterChipSection_collapsed() {
        FilterChipSection(
            title: "KATEGORIE",
            items: ["Beliebt", "Im Trend", "Bestbewertet", "Meistgesehen"],
            selectedItems: ["Beliebt"],
            labelProvider: { $0 },
            onItemToggle: { _ in },
            collapsedItemCount: 3,
            showLessLabel: "Weniger anzeigen",
            showMoreLabel: "Mehr anzeigen"
        )
        .padding()
        .appPreview()
        .assertSnapshot(layout: .defaultDevice, testName: "FilterChipSection_Collapsed")
    }

    func test_filterChipSection_expanded() {
        FilterChipSection(
            title: "KATEGORIE",
            items: ["Beliebt", "Im Trend", "Bestbewertet", "Meistgesehen"],
            selectedItems: ["Beliebt"],
            labelProvider: { $0 },
            onItemToggle: { _ in },
            collapsedItemCount: 3,
            showLessLabel: "Weniger anzeigen",
            showMoreLabel: "Mehr anzeigen",
            isExpanded: true
        )
        .padding()
        .appPreview()
        .assertSnapshot(layout: .defaultDevice, testName: "FilterChipSection_Expanded")
    }
}
