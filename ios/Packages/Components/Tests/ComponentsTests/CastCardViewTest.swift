import Components
import DesignSystem
import Models
import SnapshotTestingLib
import SwiftUI
import XCTest

class CastCardViewTest: SnapshotTestCase {
    func test_CastCardViewWithImage() {
        CastCardView(
            profileUrl: "",
            name: "Rosario Dawson",
            characterName: "Claire Temple",
            episodeCount: "30 Episodes"
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "CastCardView")
    }

    func test_CastCardViewWithoutEpisodeCount() {
        CastCardView(
            profileUrl: "",
            name: "Rosario Dawson",
            characterName: "Claire Temple"
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "CastCardViewNoEpisodeCount")
    }

    func test_CastCardViewKeepsItsHeightWithoutEpisodeCount() {
        for size in [DynamicTypeSize.large, .accessibility3] {
            XCTAssertEqual(
                cardHeight(episodeCount: nil, dynamicTypeSize: size),
                cardHeight(episodeCount: "30 Episodes", dynamicTypeSize: size)
            )
        }
    }

    func test_CastCardViewKeepsItsHeightWithoutCharacterName() {
        for size in [DynamicTypeSize.large, .accessibility3] {
            XCTAssertEqual(
                cardHeight(characterName: "", episodeCount: "30 Episodes", dynamicTypeSize: size),
                cardHeight(episodeCount: "30 Episodes", dynamicTypeSize: size)
            )
        }
    }

    private func cardHeight(
        characterName: String = "Claire Temple",
        episodeCount: String?,
        dynamicTypeSize: DynamicTypeSize
    ) -> CGFloat {
        let card = CastCardView(
            profileUrl: nil,
            name: "Rosario Dawson",
            characterName: characterName,
            episodeCount: episodeCount
        )
        .environment(\.dynamicTypeSize, dynamicTypeSize)

        return UIHostingController(rootView: card).sizeThatFits(in: UIView.layoutFittingExpandedSize).height
    }
}
