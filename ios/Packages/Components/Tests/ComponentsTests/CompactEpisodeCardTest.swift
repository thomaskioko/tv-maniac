import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
final class CompactEpisodeCardTest: SnapshotTestCase {
    func test_CompactEpisodeCard() {
        card(isWatched: false)
            .padding()
            .appPreview()
            .assertSnapshot(testName: "CompactEpisodeCard")
    }

    func test_CompactEpisodeCard_WatchedCover() {
        card(isWatched: true, watchedLabel: "Watched S06E01 · Circle of Life")
            .padding()
            .appPreview()
            .assertSnapshot(testName: "CompactEpisodeCard_WatchedCover")
    }

    func test_CompactEpisodeCard_ShowName() {
        card(isWatched: false, showName: "The Walking Dead: Daryl Dixon")
            .padding()
            .appPreview()
            .assertSnapshot(testName: "CompactEpisodeCard_ShowName")
    }

    func test_CompactEpisodeCard_UnknownAirDateFrench() {
        unknownAirDateCard(tbdLabel: "À déterminer")
            .padding()
            .appPreview()
            .assertSnapshot(testName: "CompactEpisodeCard_UnknownAirDateFrench")
    }

    func test_shouldShowTheWholeEpisodeNumberGivenTheFrenchTextForAnUnknownAirDate() throws {
        let english = try XCTUnwrap(ImageRenderer(content: unknownAirDateCard(tbdLabel: "TBD").appPreview()).uiImage)
        let french = try XCTUnwrap(ImageRenderer(content: unknownAirDateCard(tbdLabel: "À déterminer").appPreview()).uiImage)

        let numberLine = CGRect(x: 110, y: 20, width: 90, height: 30)
        XCTAssertEqual(try pixels(of: french, in: numberLine), try pixels(of: english, in: numberLine))
    }

    private func unknownAirDateCard(tbdLabel: String) -> CompactEpisodeCard {
        CompactEpisodeCard(
            episodeNumber: "S01 | E05",
            episodeTitle: "Solitude",
            imageUrl: nil,
            isWatched: false,
            hasAired: false,
            daysUntilAir: nil,
            watchedLabel: nil,
            dayLabelFormat: { _ in "jours" },
            tbdLabel: tbdLabel,
            onClick: {},
            onMarkWatched: {}
        )
    }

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

    func test_coversAMarkedCardWithItsWatchedRow() throws {
        let marked = try render(isWatched: true, watchedLabel: "Watched S06E01 · Circle of Life")
        let watched = try render(isWatched: true)

        for area in [episodeImage, episodeText, checkButton] {
            XCTAssertNotEqual(try pixels(of: marked, in: area), try pixels(of: watched, in: area))
        }
    }

    func test_showsASpinnerGivenItIsUpdating() throws {
        let saving = try render(isWatched: true, isUpdating: true)
        let watched = try render(isWatched: true)

        XCTAssertNotEqual(try pixels(of: saving, in: checkButton), try pixels(of: watched, in: checkButton))
    }

    func test_shouldDisableTheCheckOnlyGivenItIsUpdating() throws {
        XCTAssertTrue(try checkTraits(isUpdating: true).contains(.notEnabled))
        XCTAssertFalse(try checkTraits().contains(.notEnabled))
    }

    func test_readsOnlyTheWatchedTextOfAMarkedCard() throws {
        let label = "Watched S06E01 · Circle of Life"

        let shown = try withNodes(of: card(isWatched: true, watchedLabel: label).appPreview()) { nodes in
            (labels: nodes.compactMap(\.accessibilityLabel), hasCheck: nodes.contains { identifier(of: $0) == "check" })
        }

        XCTAssertTrue(shown.labels.contains(label))
        XCTAssertFalse(shown.hasCheck)
    }

    func test_shouldNameTheCheckAndAskForTheWatchDateFromVoiceOver() throws {
        var holds = 0

        let label = try withNodes(of: card(isWatched: false, onLongPress: { holds += 1 }).appPreview()) { nodes in
            let check = try XCTUnwrap(nodes.first { identifier(of: $0) == "check" }, "The check is not in the accessibility tree.")
            try perform("Custom watch date", on: check)
            return check.accessibilityLabel
        }

        XCTAssertEqual(label, "Mark watched")
        XCTAssertEqual(holds, 1)
    }

    func test_shouldOfferTheLongPressFromVoiceOverGivenALongPressAction() throws {
        var holds = 0

        try withNodes(of: card(isWatched: false, onLongClick: { holds += 1 }).appPreview()) { nodes in
            let episode = try XCTUnwrap(
                nodes.first { $0.accessibilityCustomActions?.contains { $0.name == "More" } == true },
                "The card offers no More action."
            )
            try perform("More", on: episode)
        }

        XCTAssertEqual(holds, 1)
    }

    private let episodeImage = CGRect(x: 0, y: 0, width: 100, height: 120)
    private let checkButton = CGRect(x: 230, y: 30, width: 60, height: 60)
    private let episodeText = CGRect(x: 110, y: 0, width: 190, height: 120)

    private func pixels(of image: UIImage, in area: CGRect) throws -> Data {
        try XCTUnwrap(UIImage(cgImage: XCTUnwrap(image.cgImage?.cropping(to: area))).pngData())
    }

    private func render(
        isWatched: Bool,
        hidesSpoilers: Bool = false,
        isUpdating: Bool = false,
        watchedLabel: String? = nil
    ) throws -> UIImage {
        let card = card(isWatched: isWatched, isUpdating: isUpdating, watchedLabel: watchedLabel)
        let image = try XCTUnwrap(ImageRenderer(content: card.appPreview().blurImage(hidesSpoilers)).uiImage)
        let attachment = XCTAttachment(image: image)
        attachment.name = "watched-\(isWatched)-hides-\(hidesSpoilers)-covered-\(watchedLabel != nil)-updating-\(isUpdating)"
        attachment.lifetime = .keepAlways
        add(attachment)
        return image
    }

    private func card(
        isWatched: Bool,
        isUpdating: Bool = false,
        watchedLabel: String? = nil,
        showName: String? = nil,
        onLongPress: (() -> Void)? = nil,
        onLongClick: (() -> Void)? = nil
    ) -> CompactEpisodeCard {
        CompactEpisodeCard(
            episodeNumber: "S06 | E01",
            episodeTitle: "Circle of Life",
            imageUrl: nil,
            isWatched: isWatched,
            hasAired: true,
            daysUntilAir: nil,
            watchedLabel: watchedLabel,
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            markWatchedTestTag: "check",
            markWatchedLabel: "Mark watched",
            markWatchedLongPressLabel: "Custom watch date",
            onClick: {},
            onMarkWatched: {},
            onMarkWatchedLongPress: onLongPress,
            isUpdating: isUpdating,
            showName: showName,
            longPressLabel: "More",
            onLongClick: onLongClick
        )
    }

    private func checkTraits(isUpdating: Bool = false) throws -> UIAccessibilityTraits {
        try withNodes(of: card(isWatched: true, isUpdating: isUpdating).appPreview()) { nodes in
            let check = nodes.first { identifier(of: $0) == "check" }
            return try XCTUnwrap(check, "The check button is not in the accessibility tree.").accessibilityTraits
        }
    }
}
