import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class IconChipTest: SnapshotTestCase {
    func test_IconChip() {
        HStack {
            IconChip(icon: "person.2.fill", label: "Cast", isSelected: true)
            IconChip(icon: "video.fill", label: "Crew")
            IconChip(icon: "video.fill", label: "Crew", shape: RoundedRectangle(cornerRadius: 4))
        }
        .padding()
        .appPreview()
        .assertSnapshot(testName: "IconChip")
    }

    func test_IconChip_PageTint() {
        tabs
            .pageTinted()
            .appPreview()
            .assertSnapshot(testName: "IconChip_PageTint")
    }

    func test_IconChip_PageTintCrimson() {
        tabs
            .pageTinted()
            .appPreview(CrimsonTheme())
            .assertSnapshot(styles: .dark, testName: "IconChip_PageTintCrimson")
    }

    private var tabs: some View {
        HStack {
            IconChip(icon: "person.2.fill", label: "Cast", isSelected: true)
            IconChip(icon: "video.fill", label: "Crew")
        }
        .padding()
    }
}
