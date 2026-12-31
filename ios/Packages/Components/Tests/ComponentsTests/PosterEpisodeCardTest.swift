import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

class PosterEpisodeCardTest: SnapshotTestCase {
    func test_PosterEpisodeCard() {
        PosterEpisodeCard(
            title: "The Walking Dead: Daryl Dixon",
            episodeNumber: "S02E01",
            imageUrl: nil,
            runtime: "45 min",
            longPressLabel: "More",
            onClick: {},
            onLongClick: {}
        )
        .padding()
        .appPreview()
        .assertSnapshot(testName: "PosterEpisodeCard")
    }

    @MainActor
    func test_PosterEpisodeCard_Tbd() {
        card(hasAired: false)
            .padding()
            .appPreview()
            .assertSnapshot(testName: "PosterEpisodeCard_Tbd")
    }

    @MainActor
    func test_shouldShowTheDaysInPlaceOfTheRuntimeGivenTheEpisodeHasNotAired() throws {
        let label = try label(of: card(hasAired: false, daysUntilAir: 7))

        XCTAssertTrue(label.contains("7 days"), label)
        XCTAssertFalse(label.contains("45 min"), label)
    }

    @MainActor
    func test_shouldShowTbdGivenTheAirDateIsUnknown() throws {
        let label = try label(of: card(hasAired: false, daysUntilAir: nil))

        XCTAssertTrue(label.contains("TBD"), label)
        XCTAssertFalse(label.contains("45 min"), label)
    }

    @MainActor
    func test_shouldKeepItsSizeGivenAnImageTallerThanTheCard() throws {
        let card = try card(imageUrl: tallImageFile())

        let size = try withNodes(of: card.appPreview()) { nodes in
            try XCTUnwrap(nodes.first { identifier(of: $0) == "card" }).accessibilityFrame.size
        }

        XCTAssertEqual(size, CGSize(width: 300, height: 160))
    }

    @MainActor
    func test_shouldSayItIsWatchedGivenTheEpisodeIsWatched() throws {
        XCTAssertTrue(try label(of: card(isWatched: true)).contains("Watched"))
        XCTAssertFalse(try label(of: card()).contains("Watched"))
    }

    @MainActor
    private func label(of card: PosterEpisodeCard) throws -> String {
        try withNodes(of: card.appPreview()) { nodes in
            let node = try XCTUnwrap(nodes.first { identifier(of: $0) == "card" }, "The card is not one element.")
            return try XCTUnwrap(node.accessibilityLabel)
        }
    }

    private func card(
        isWatched: Bool = false,
        hasAired: Bool = true,
        daysUntilAir: Int? = nil,
        imageUrl: String? = nil
    ) -> PosterEpisodeCard {
        PosterEpisodeCard(
            title: "Solitude",
            episodeNumber: "S01 | E05",
            imageUrl: imageUrl,
            runtime: "45 min",
            isWatched: isWatched,
            hasAired: hasAired,
            daysUntilAir: daysUntilAir,
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            watchedMarkLabel: "Watched",
            testTag: "card",
            onClick: {}
        )
    }
}

func tallImageFile() throws -> String {
    let format = UIGraphicsImageRendererFormat()
    format.scale = 1
    let image = UIGraphicsImageRenderer(size: CGSize(width: 500, height: 750), format: format).image { context in
        UIColor.gray.setFill()
        context.fill(CGRect(x: 0, y: 0, width: 500, height: 750))
    }
    let file = FileManager.default.temporaryDirectory.appendingPathComponent("tall-still.png")
    try XCTUnwrap(image.pngData()).write(to: file)
    return file.absoluteString
}
