import DesignSystem
import Models
import SwiftUI
import UpNext
import XCTest

@MainActor
final class ContinueTrackingCardTest: XCTestCase {
    func test_changesTheImageOfAnUnwatchedEpisodeWhenSpoilersAreHidden() throws {
        let shown = try render(isWatched: false, hidesSpoilers: false)

        XCTAssertEqual(shown, try render(isWatched: false, hidesSpoilers: false))
        XCTAssertNotEqual(shown, try render(isWatched: false, hidesSpoilers: true))
    }

    func test_keepsTheImageOfAWatchedEpisodeWhenSpoilersAreHidden() throws {
        XCTAssertEqual(
            try render(isWatched: true, hidesSpoilers: false),
            try render(isWatched: true, hidesSpoilers: true)
        )
    }

    private func render(isWatched: Bool, hidesSpoilers: Bool) throws -> Data {
        let card = ContinueTrackingCard(
            episode: SwiftContinueTrackingEpisode(
                episodeId: 1,
                seasonId: 1,
                showId: 1,
                episodeNumber: 1,
                seasonNumber: 6,
                episodeNumberFormatted: "S06 | E01",
                episodeTitle: "Circle of Life",
                imageUrl: nil,
                isWatched: isWatched,
                daysUntilAir: nil,
                hasAired: true
            ),
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            onMarkWatched: {}
        )
        let image = try XCTUnwrap(ImageRenderer(content: card.appPreview().blurImage(hidesSpoilers)).uiImage)
        let attachment = XCTAttachment(image: image)
        attachment.name = "watched-\(isWatched)-hides-\(hidesSpoilers)"
        attachment.lifetime = .keepAlways
        add(attachment)
        return try XCTUnwrap(image.pngData())
    }
}
