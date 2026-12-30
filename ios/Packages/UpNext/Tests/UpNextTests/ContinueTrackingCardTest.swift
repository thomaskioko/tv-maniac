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

    func test_showsAMarkedCardAsAWatchedOneWhileItsMarkIsSaving() throws {
        let marked = try render(isWatched: true, isMarkPending: true, isUpdating: true)
        let watched = try render(isWatched: true)
        let unwatched = try render(isWatched: false)

        XCTAssertEqual(marked.pngData(), watched.pngData())
        XCTAssertNotEqual(try pixels(of: marked, in: checkButton), try pixels(of: unwatched, in: checkButton))
    }

    func test_coversAMarkedCardWithItsWatchedRow() throws {
        let marked = try render(isWatched: true, isMarkPending: true, watchedLabel: "Watched S06E01 · Circle of Life")
        let watched = try render(isWatched: true)

        for area in [episodeImage, episodeText, checkButton] {
            XCTAssertNotEqual(try pixels(of: marked, in: area), try pixels(of: watched, in: area))
        }
    }

    func test_showsASpinnerGivenASaveWithNoPendingMark() throws {
        let saving = try render(isWatched: true, isUpdating: true)
        let watched = try render(isWatched: true)

        XCTAssertNotEqual(try pixels(of: saving, in: checkButton), try pixels(of: watched, in: checkButton))
    }

    func test_shouldDisableTheCheckOnlyGivenASaveWithNoPendingMark() throws {
        try setAccessibilityAutomation(true)
        defer { try? setAccessibilityAutomation(false) }

        XCTAssertTrue(try checkTraits(isUpdating: true).contains(.notEnabled))
        XCTAssertFalse(try checkTraits(isMarkPending: true, isUpdating: true).contains(.notEnabled))
        XCTAssertFalse(try checkTraits().contains(.notEnabled))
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
        isMarkPending: Bool = false,
        isUpdating: Bool = false,
        watchedLabel: String? = nil
    ) throws -> UIImage {
        let card = card(isWatched: isWatched, isMarkPending: isMarkPending, isUpdating: isUpdating, watchedLabel: watchedLabel)
        let image = try XCTUnwrap(ImageRenderer(content: card.appPreview().blurImage(hidesSpoilers)).uiImage)
        let attachment = XCTAttachment(image: image)
        attachment.name = "watched-\(isWatched)-hides-\(hidesSpoilers)-pending-\(isMarkPending)-updating-\(isUpdating)"
        attachment.lifetime = .keepAlways
        add(attachment)
        return image
    }

    private func card(
        isWatched: Bool,
        isMarkPending: Bool,
        isUpdating: Bool,
        watchedLabel: String? = nil
    ) -> ContinueTrackingCard {
        ContinueTrackingCard(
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
                hasAired: true,
                isMarkPending: isMarkPending,
                watchedLabel: watchedLabel
            ),
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            onMarkWatched: {},
            isUpdating: isUpdating,
            watchedButtonTag: "check"
        )
    }

    private func checkTraits(isMarkPending: Bool = false, isUpdating: Bool = false) throws -> UIAccessibilityTraits {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
        let shown = card(isWatched: true, isMarkPending: isMarkPending, isUpdating: isUpdating)
        window.rootViewController = UIHostingController(rootView: shown.appPreview())
        window.makeKeyAndVisible()
        defer { window.isHidden = true }
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))
        let identifier = #selector(getter: UIAccessibilityIdentification.accessibilityIdentifier)
        let check = nodes(window).first { $0.responds(to: identifier) && $0.value(forKey: "accessibilityIdentifier") as? String == "check" }
        return try XCTUnwrap(check, "The check button is not in the accessibility tree.").accessibilityTraits
    }

    private func nodes(_ root: NSObject) -> [NSObject] {
        let children = (root.accessibilityElements as? [NSObject]) ?? (root as? UIView)?.subviews ?? []
        return [root] + children.flatMap(nodes)
    }

    private func setAccessibilityAutomation(_ isOn: Bool) throws {
        let root = ProcessInfo.processInfo.environment["IPHONE_SIMULATOR_ROOT"] ?? ""
        let library = try XCTUnwrap(dlopen(root + "/usr/lib/libAccessibility.dylib", RTLD_NOW))
        let symbol = try XCTUnwrap(dlsym(library, "_AXSSetAutomationEnabled"))
        unsafeBitCast(symbol, to: (@convention(c) (Int32) -> Void).self)(isOn ? 1 : 0)
    }
}
