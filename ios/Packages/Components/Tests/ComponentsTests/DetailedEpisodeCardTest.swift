@testable import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import XCTest

@MainActor
final class DetailedEpisodeCardTest: SnapshotTestCase {
    func test_DetailedEpisodeCard_Next() throws {
        try assertCard(card(), named: "DetailedEpisodeCard_Next")
    }

    func test_DetailedEpisodeCard_Watched() throws {
        try assertCard(card(isWatched: true, badge: "Watched"), named: "DetailedEpisodeCard_Watched")
    }

    func test_DetailedEpisodeCard_NoBadge() throws {
        try assertCard(card(badge: nil), named: "DetailedEpisodeCard_NoBadge")
    }

    func test_DetailedEpisodeCard_NotAiredDays() throws {
        try assertCard(card(hasAired: false, daysUntilAir: 7, badge: nil), named: "DetailedEpisodeCard_NotAiredDays")
    }

    func test_DetailedEpisodeCard_NotAiredTbd() throws {
        try assertCard(
            card(hasAired: false, badge: nil, airDate: nil, rating: nil),
            named: "DetailedEpisodeCard_NotAiredTbd"
        )
    }

    func test_DetailedEpisodeCard_NoImage() throws {
        try assertCard(card(), named: "DetailedEpisodeCard_NoImage", hasImage: false)
    }

    func test_DetailedEpisodeCard_NoDetails() throws {
        try assertCard(card(overview: nil, airDate: nil, runtime: nil, rating: nil), named: "DetailedEpisodeCard_NoDetails")
    }

    func test_DetailedEpisodeCard_ShowName() throws {
        try assertCard(card(showName: "Nocturne", badge: nil), named: "DetailedEpisodeCard_ShowName")
    }

    func test_DetailedEpisodeCard_LargeText() throws {
        try assertCard(
            card(isWatched: true, episodeTitle: "The Long Way Home", badge: "Watched"),
            named: "DetailedEpisodeCard_LargeText",
            textSize: .accessibility3
        )
    }

    func test_DetailedEpisodeCard_HideSpoilers() throws {
        try assertCard(card(), named: "DetailedEpisodeCard_HideSpoilers", hidesSpoilers: true)
    }

    func test_DetailedEpisodeCard_Saving() {
        DetailedEpisodeCardContent(card: card(isWatched: true, badge: "Watched", isUpdating: true), image: nil)
            .fixedSize(horizontal: false, vertical: true)
            .appPreview()
            .assertSnapshot(layout: .sizeThatFits, testName: "DetailedEpisodeCard_Saving")
    }

    func test_shouldBlurTheImageOfAnUnwatchedCardAndKeepItsOverviewGivenSpoilersAreHidden() throws {
        let shown = try render(card())
        let hidden = try render(card(), hidesSpoilers: true)

        XCTAssertGreaterThan(try largestDifference(of: shown, and: hidden, in: imageArea), 50)
        XCTAssertLessThanOrEqual(try largestDifference(of: shown, and: hidden, in: textArea), renderNoise)
    }

    func test_shouldKeepTheImageOfAWatchedCardGivenSpoilersAreHidden() throws {
        let shown = try render(card(isWatched: true))
        let hidden = try render(card(isWatched: true), hidesSpoilers: true)

        XCTAssertLessThanOrEqual(try largestDifference(of: shown, and: hidden, in: imageArea), renderNoise)
    }

    func test_shouldBe300WideAndAtLeast340High() {
        let host = UIHostingController(rootView: card().fixedSize(horizontal: false, vertical: true).appPreview())

        let size = host.sizeThatFits(in: CGSize(width: 390, height: 2000))

        XCTAssertEqual(size.width, 300)
        XCTAssertGreaterThanOrEqual(size.height, 340)
    }

    func test_shouldGiveTheCheckAndTheMenuATouchTargetOf44() throws {
        let sizes = try withNodes(of: card().appPreview()) { nodes in
            try ["check", "menu"].map { try node($0, in: nodes).accessibilityFrame.size }
        }

        for size in sizes {
            XCTAssertGreaterThanOrEqual(size.width, 44)
            XCTAssertGreaterThanOrEqual(size.height, 44)
        }
    }

    func test_shouldReadTheEpisodeAsOneElementApartFromItsButtons() throws {
        let labels = try withNodes(of: card().appPreview()) { nodes in
            try [episodeElement(in: nodes), node("check", in: nodes), node("menu", in: nodes)].map { $0.accessibilityLabel ?? "" }
        }

        for text in ["Up Next", "S01 | E05", "Solitude", "Nov 19, 2026", "54m", "7.5"] {
            XCTAssertTrue(labels[0].localizedCaseInsensitiveContains(text), "The card does not read \(text): \(labels[0])")
        }
        XCTAssertEqual(labels[1], "Mark watched")
        XCTAssertEqual(labels[2], "More")
    }

    func test_shouldOpenTheEpisodeGivenATapOnTheCard() throws {
        let taps = Taps()

        try withNodes(of: card(taps: taps).appPreview()) { nodes in
            _ = try episodeElement(in: nodes).accessibilityActivate()
        }

        XCTAssertEqual(taps.all, ["open"])
    }

    func test_shouldMarkTheEpisodeGivenATapOnTheCheckButton() throws {
        let taps = Taps()

        try withNodes(of: card(taps: taps).appPreview()) { nodes in
            _ = try node("check", in: nodes).accessibilityActivate()
        }

        XCTAssertEqual(taps.all, ["mark"])
    }

    func test_shouldAskForTheWatchDateGivenTheVoiceOverActionOfTheCheckButton() throws {
        let taps = Taps()

        try withNodes(of: card(taps: taps).appPreview()) { nodes in
            try perform("Custom watch date", on: node("check", in: nodes))
        }

        XCTAssertEqual(taps.all, ["hold"])
    }

    func test_shouldShowASpinnerAndDisableTheCheckGivenItIsUpdating() throws {
        let window = UIWindow(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
        window.rootViewController = UIHostingController(rootView: card(isWatched: true, isUpdating: true).appPreview())
        window.makeKeyAndVisible()
        defer { window.isHidden = true }
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date(timeIntervalSinceNow: 0.5))

        let traits = try withNodes(of: card(isWatched: true, isUpdating: true).appPreview()) { nodes in
            try node("check", in: nodes).accessibilityTraits
        }

        XCTAssertEqual(spinners(in: window), 1)
        XCTAssertTrue(traits.contains(.notEnabled))
    }

    private func spinners(in view: UIView) -> Int {
        (view is UIActivityIndicatorView ? 1 : 0) + view.subviews.reduce(0) { $0 + spinners(in: $1) }
    }

    func test_shouldAskForMoreGivenATapOnTheMenuButtonOfACardWithNoMenu() throws {
        let taps = Taps()

        try withNodes(of: card(taps: taps).appPreview()) { nodes in
            _ = try node("menu", in: nodes).accessibilityActivate()
        }

        XCTAssertEqual(taps.all, ["menu"])
    }

    func test_shouldAskForMoreGivenTheVoiceOverActionOfTheCard() throws {
        let taps = Taps()

        try withNodes(of: card(taps: taps).appPreview()) { nodes in
            try perform("More", on: episodeElement(in: nodes))
        }

        XCTAssertEqual(taps.all, ["more"])
    }

    func test_shouldNotOfferTheWatchDateActionGivenTheCheckIsSaving() throws {
        let actions = try withNodes(of: card(isWatched: true, isUpdating: true).appPreview()) { nodes in
            try node("check", in: nodes).accessibilityCustomActions?.map(\.name) ?? []
        }

        XCTAssertFalse(actions.contains("Custom watch date"))
    }

    func test_shouldDrawOnlyTheSpinnerGivenTheCheckIsSaving() throws {
        let watched = try render(card(isWatched: true, badge: nil, isUpdating: true), hasImage: false)
        let unwatched = try render(card(badge: nil, isUpdating: true), hasImage: false)
        let check = CGRect(x: 48, y: watched.size.height * watched.scale - 180, width: 132, height: 132)

        XCTAssertLessThanOrEqual(try largestDifference(of: watched, and: unwatched, in: check), renderNoise)
    }

    func test_shouldDisableTheMenuButtonGivenNoMenuAndNoMoreAction() throws {
        let traits = try withNodes(of: card(hasMoreAction: false).appPreview()) { nodes in
            try node("menu", in: nodes).accessibilityTraits
        }

        XCTAssertTrue(traits.contains(.notEnabled))
    }

    func test_shouldShowTheEpisodeNumberAtFullSizeGivenNoBadgeAndNoDate() throws {
        let dated = try render(card(badge: nil), hasImage: false, textSize: .accessibility3)
        let bare = try render(card(badge: nil, airDate: nil), hasImage: false, textSize: .accessibility3)

        XCTAssertLessThanOrEqual(try largestDifference(of: dated, and: bare, in: numberArea), renderNoise)
    }

    func test_shouldAskForAnImageNoWiderThanTheCardNeeds() {
        let saved = UserDefaults.standard.string(forKey: "image.quality")
        defer { UserDefaults.standard.set(saved, forKey: "image.quality") }

        for (quality, width) in [("AUTO", "w780"), ("HIGH", "w780"), ("MEDIUM", "w780"), ("LOW", "w300")] {
            UserDefaults.standard.set(quality, forKey: "image.quality")

            let address = card(imageUrl: "https://image.tmdb.org/t/p/original/still.jpg").imageAddress

            XCTAssertEqual(address?.absoluteString, "https://image.tmdb.org/t/p/\(width)/still.jpg", quality)
        }
    }

    private let numberArea = CGRect(x: 48, y: 540, width: 804, height: 84)
    private let imageArea = CGRect(x: 60, y: 60, width: 780, height: 240)
    private let textArea = CGRect(x: 0, y: 660, width: 900, height: 165)
    private let renderNoise = 2

    private var still: UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        return UIGraphicsImageRenderer(size: CGSize(width: 320, height: 180), format: format).image { context in
            let colors: [UIColor] = [.systemTeal, .systemOrange, .systemIndigo, .systemGreen]
            for column in 0 ..< 8 {
                for row in 0 ..< 5 {
                    colors[(column + row) % colors.count].setFill()
                    context.fill(CGRect(x: column * 40, y: row * 40, width: 40, height: 40))
                }
            }
        }
    }

    private func assertCard(
        _ card: DetailedEpisodeCard,
        named name: String,
        hasImage: Bool = true,
        hidesSpoilers: Bool = false,
        textSize: DynamicTypeSize = .large,
        file: StaticString = #file,
        line: UInt = #line
    ) throws {
        for (style, scheme) in [(SnapshotStyles.light, ColorScheme.light), (.dark, .dark)] {
            let rendered = try render(card, hasImage: hasImage, hidesSpoilers: hidesSpoilers, textSize: textSize, scheme: scheme)
            Image(uiImage: rendered)
                .assertSnapshot(
                    layout: .sizeThatFits,
                    styles: style,
                    perceptualPrecision: 0.98,
                    file: file,
                    line: line,
                    testName: name
                )
        }
    }

    private func render(
        _ card: DetailedEpisodeCard,
        hasImage: Bool = true,
        hidesSpoilers: Bool = false,
        textSize: DynamicTypeSize = .large,
        scheme: ColorScheme = .light
    ) throws -> UIImage {
        let shown = hasImage ? Image(uiImage: still) : nil
        let renderer = ImageRenderer(
            content: DetailedEpisodeCardContent(card: card, image: shown)
                .fixedSize(horizontal: false, vertical: true)
                .appPreview()
                .blurImage(hidesSpoilers)
                .environment(\.colorScheme, scheme)
                .environment(\.dynamicTypeSize, textSize)
        )
        renderer.scale = 3
        return try XCTUnwrap(renderer.uiImage)
    }

    private func largestDifference(of first: UIImage, and second: UIImage, in area: CGRect) throws -> Int {
        let pairs = try zip(bytes(of: first, in: area), bytes(of: second, in: area))
        return pairs.reduce(0) { max($0, abs(Int($1.0) - Int($1.1))) }
    }

    private func bytes(of image: UIImage, in area: CGRect) throws -> [UInt8] {
        let crop = try XCTUnwrap(image.cgImage?.cropping(to: area))
        var pixels = [UInt8](repeating: 0, count: crop.width * crop.height * 4)
        let context = try XCTUnwrap(CGContext(
            data: &pixels,
            width: crop.width,
            height: crop.height,
            bitsPerComponent: 8,
            bytesPerRow: crop.width * 4,
            space: CGColorSpaceCreateDeviceRGB(),
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ))
        context.draw(crop, in: CGRect(x: 0, y: 0, width: crop.width, height: crop.height))
        return pixels
    }

    private func episodeElement(in nodes: [NSObject]) throws -> NSObject {
        try XCTUnwrap(
            nodes.first { $0.accessibilityTraits.contains(.button) && $0.accessibilityLabel?.contains("Solitude") == true },
            "The episode is not one button."
        )
    }

    private func node(_ tag: String, in nodes: [NSObject]) throws -> NSObject {
        try XCTUnwrap(nodes.first { identifier(of: $0) == tag }, "The \(tag) is not in the accessibility tree.")
    }

    private func card(
        isWatched: Bool = false,
        hasAired: Bool = true,
        daysUntilAir: Int? = nil,
        episodeTitle: String = "Solitude",
        overview: String? = "Determined to find answers, Jonah pieces together a chilling theory about Jurek's true motive.",
        showName: String? = nil,
        badge: String? = "Up Next",
        airDate: String? = "Nov 19, 2026",
        runtime: String? = "54m",
        rating: Double? = 7.5,
        isUpdating: Bool = false,
        imageUrl: String? = nil,
        hasMoreAction: Bool = true,
        taps: Taps = Taps()
    ) -> DetailedEpisodeCard {
        DetailedEpisodeCard(
            imageUrl: imageUrl,
            episodeNumber: "S01 | E05",
            episodeTitle: episodeTitle,
            overview: overview,
            isWatched: isWatched,
            hasAired: hasAired,
            daysUntilAir: daysUntilAir,
            dayLabelFormat: { _ in "days" },
            tbdLabel: "TBD",
            markWatchedLabel: "Mark watched",
            markWatchedLongPressLabel: "Custom watch date",
            moreLabel: "More",
            showName: showName,
            badge: badge,
            airDate: airDate,
            runtime: runtime,
            rating: rating,
            testTag: "card",
            markWatchedTestTag: "check",
            menuButtonTestTag: "menu",
            isUpdating: isUpdating,
            onClick: { taps.all.append("open") },
            onMarkWatched: { taps.all.append("mark") },
            onMarkWatchedLongPress: { taps.all.append("hold") },
            onLongClick: { taps.all.append("more") },
            onMenuClick: hasMoreAction ? { taps.all.append("menu") } : nil
        )
    }
}

private final class Taps {
    var all: [String] = []
}
