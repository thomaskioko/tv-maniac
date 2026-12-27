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

    func test_shouldWrapALongNameGivenTheCardMayWrapItsText() {
        XCTAssertGreaterThan(longNameHeight(wrapsText: true), longNameHeight(wrapsText: false))
    }

    private func longNameHeight(wrapsText: Bool) -> CGFloat {
        let card = CastCardView(
            profileUrl: nil,
            name: "Christopher Mintz-Plasse Steinfeld",
            characterName: "Vi",
            wrapsText: wrapsText
        )
        .environment(\.dynamicTypeSize, .accessibility2)

        return UIHostingController(rootView: card).sizeThatFits(in: UIView.layoutFittingExpandedSize).height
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
