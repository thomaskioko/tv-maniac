import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class HorizontalShowContentViewTest: SnapshotTestCase {
    private let sampleItems: [SwiftShow] = [
        .init(showId: 124, title: "Terminator", posterUrl: "", backdropUrl: nil, inLibrary: false),
        .init(showId: 123_346, title: "The Perfect Couple", posterUrl: "", backdropUrl: nil, inLibrary: false),
        .init(showId: 2346, title: "One Piece", posterUrl: "", backdropUrl: nil, inLibrary: false),
    ]

    func test_HorizontalShowContentView_Metallic() {
        HorizontalShowContentView(
            title: "Trending Today",
            cardStyle: .metallic,
            items: sampleItems,
            onClick: { _ in }
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "HorizontalShowContentView_Metallic")
    }

    func test_HorizontalShowContentView_Poster() {
        HorizontalShowContentView(
            title: "Trending Today",
            chevronStyle: .withTitle("See All"),
            cardStyle: .poster,
            items: sampleItems,
            onClick: { _ in }
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "HorizontalShowContentView_Poster")
    }

    func test_HorizontalShowContentView_PosterCaption() {
        HorizontalShowContentView(
            title: "Trending Today",
            chevronStyle: .withTitle("See All"),
            cardStyle: .poster,
            items: [
                .init(showId: 1, title: "Loki", posterUrl: "", inLibrary: false, score: 8.2),
                .init(showId: 2, title: "Star Wars: Maul - Shadow Lord and the Long Way Home", posterUrl: "", inLibrary: true, score: 7.5),
                .init(showId: 3, title: "No Score", posterUrl: "", inLibrary: false),
            ],
            captionLabels: .init(scoreFormat: { "Score \($0)" }, inLibrary: "In your library"),
            onClick: { _ in }
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "HorizontalShowContentView_PosterCaption")
    }

    func test_HorizontalShowContentView_Backdrop() {
        HorizontalShowContentView(
            title: "Coming Soon",
            cardStyle: .backdrop,
            items: sampleItems,
            onClick: { _ in }
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "HorizontalShowContentView_Backdrop")
    }
}
