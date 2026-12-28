import DesignSystem
import Models
import SwiftUI
import UpNext
import XCTest

@MainActor
final class ContinueTrackingCardTest: XCTestCase {
    func test_changesOnlyTheImageOfAnUnwatchedEpisodeWhenSpoilersAreHidden() throws {
        let shown = try render(isWatched: false, hidesSpoilers: false)
        let hidden = try render(isWatched: false, hidesSpoilers: true)

        XCTAssertNotEqual(try pixels(of: shown, in: episodeImage), try pixels(of: hidden, in: episodeImage))
        XCTAssertEqual(try pixels(of: shown, in: episodeText), try pixels(of: hidden, in: episodeText))
    }

    func test_keepsTheImageOfAWatchedEpisodeWhenSpoilersAreHidden() throws {
        let shown = try render(isWatched: true, hidesSpoilers: false)
        let hidden = try render(isWatched: true, hidesSpoilers: true)

        XCTAssertEqual(shown.pngData(), hidden.pngData())
    }

    private let episodeImage = CGRect(x: 0, y: 0, width: 100, height: 120)
    private let episodeText = CGRect(x: 110, y: 0, width: 190, height: 120)

    private func pixels(of image: UIImage, in area: CGRect) throws -> Data {
        try XCTUnwrap(UIImage(cgImage: XCTUnwrap(image.cgImage?.cropping(to: area))).pngData())
    }

    private func render(isWatched: Bool, hidesSpoilers: Bool) throws -> UIImage {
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
        return image
    }
}
