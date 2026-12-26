import DesignSystem
import RatingSheetUI
import SwiftUI
import XCTest

@MainActor
final class RatingSheetSpoilerTest: XCTestCase {
    func test_changesTheImageOfAnUnwatchedEpisodeWhenSpoilersAreHidden() throws {
        let shown = try render(showsUnwatchedEpisode: true, hidesSpoilers: false)
        let hidden = try render(showsUnwatchedEpisode: true, hidesSpoilers: true)

        XCTAssertNotEqual(shown, hidden)
    }

    func test_keepsTheImageOfAWatchedEpisodeWhenSpoilersAreHidden() throws {
        let shown = try render(showsUnwatchedEpisode: false, hidesSpoilers: false)
        let hidden = try render(showsUnwatchedEpisode: false, hidesSpoilers: true)

        XCTAssertEqual(shown, hidden)
    }

    func test_showsTheImageOfAnUnwatchedEpisodeLikeAWatchedOneWhenSpoilersAreShown() throws {
        let unwatched = try render(showsUnwatchedEpisode: true, hidesSpoilers: false)
        let watched = try render(showsUnwatchedEpisode: false, hidesSpoilers: false)

        XCTAssertEqual(unwatched, watched)
    }

    func test_keepsThePosterWhenSpoilersAreHidden() throws {
        let shown = try render(posterUrl: "/lioness.jpg", showsUnwatchedEpisode: false, hidesSpoilers: false)
        let hidden = try render(posterUrl: "/lioness.jpg", showsUnwatchedEpisode: false, hidesSpoilers: true)

        XCTAssertEqual(shown, hidden)
    }

    private func render(posterUrl: String? = nil, showsUnwatchedEpisode: Bool, hidesSpoilers: Bool) throws -> Data {
        let sheet = RatingSheetContent(
            headerLabel: "You're rating",
            title: "Sacrificial Soldiers",
            subtitle: "Lioness • S1E1",
            posterUrl: posterUrl,
            backdropUrl: posterUrl == nil ? "/sacrificial-soldiers.jpg" : nil,
            showsUnwatchedEpisode: showsUnwatchedEpisode,
            scoreLabel: "Your rating",
            removeLabel: "Remove rating",
            userRating: nil,
            onRatingSelected: { _ in },
            onRemove: {}
        )
        .frame(width: 390)
        let image = try XCTUnwrap(ImageRenderer(content: sheet.appPreview().blurImage(hidesSpoilers)).uiImage)
        let attachment = XCTAttachment(image: image)
        attachment.name = "unwatched-\(showsUnwatchedEpisode)-hides-\(hidesSpoilers)"
        attachment.lifetime = .keepAlways
        add(attachment)
        return try XCTUnwrap(image.pngData())
    }
}
