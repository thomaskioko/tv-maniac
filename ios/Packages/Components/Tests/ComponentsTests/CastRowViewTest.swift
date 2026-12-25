import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class CastRowViewTest: SnapshotTestCase {
    func test_CastRowViewIs56PointsHighAtTheDefaultTextSize() {
        XCTAssertEqual(rowHeight(details: ["Claire Temple"]), 56)
    }

    func test_CastRowViewHasNoSecondLineWhenEveryDetailIsEmpty() {
        let empty = rowHeight(details: ["", ""], dynamicTypeSize: .accessibility5)

        XCTAssertEqual(empty, rowHeight(details: [], dynamicTypeSize: .accessibility5))
        XCTAssertLessThan(empty, rowHeight(details: ["Claire Temple"], dynamicTypeSize: .accessibility5))
    }

    func test_CastRowViewWrapsItsTextAtAccessibilitySizes() {
        XCTAssertGreaterThan(
            rowHeight(details: ["Kate Bishop of the Young Avengers, also known as Hawkeye"], dynamicTypeSize: .accessibility3),
            rowHeight(details: ["Kate"], dynamicTypeSize: .accessibility3)
        )
    }

    private func rowHeight(details: [String], dynamicTypeSize: DynamicTypeSize = .large) -> CGFloat {
        let row = CastRowView(profileUrl: nil, name: "Rosario Dawson", details: details)
            .environment(\.dynamicTypeSize, dynamicTypeSize)

        return UIHostingController(rootView: row)
            .sizeThatFits(in: CGSize(width: 320, height: UIView.layoutFittingExpandedSize.height))
            .height
    }
}
