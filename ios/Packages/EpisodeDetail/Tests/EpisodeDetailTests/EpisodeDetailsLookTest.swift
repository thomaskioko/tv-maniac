import DesignSystem
@testable import EpisodeDetailUI
import Nuke
import SwiftUI
import XCTest

final class EpisodeDetailsLookTest: AccessibilityHostTestCase {
    private let model = ScreenModel()

    private let width: CGFloat = 354
    private let height: CGFloat = 354 * 9 / 16
    private let title = "Watch It All Burn"
    private let nextTitle = "Finally Got the Name Right"
    private let overview = "With Piltover ready for war, the Undercity weighs its options. "
        + "Jinx lies low and plots her next move. A pivotal conversation takes place."

    func test_shouldLeave32PointsBetweenTheTopBarAndTheImage() throws {
        host(screen(.preview()).blurImage(true))

        let back = try node("Navigate back").accessibilityFrame
        XCTAssertEqual(try selectedImage().minY - back.maxY, 32, accuracy: 0.5)
    }

    func test_shouldGiveTheSelectedImageAllTheWidthBut24PointsAtEachSide() throws {
        showList()

        let selected = try selectedImage()
        XCTAssertEqual(selected.minX, 24, accuracy: 0.5)
        XCTAssertEqual(selected.width, width, accuracy: 0.5)
        XCTAssertEqual(selected.height, height, accuracy: 0.5)
    }

    func test_shouldShowTheImagesAtTheSideSmallerWithAGapOf8Points() throws {
        showList()

        try assertImages(scales: [0.88, 1, 0.88])
    }

    func test_shouldScaleTheImagesByTheirDistanceGivenTheRowIsHalfWayToTheNext() throws {
        showList()

        try dragRow(pages: 0.5)

        try assertImages(scales: [0.88, 0.94, 0.94])
    }

    func test_shouldShrinkTheImagesTowardTheSelectedOneGivenARightToLeftLayout() throws {
        showList(layout: .rightToLeft)

        try assertImages(scales: [0.88, 1, 0.88])
    }

    func test_shouldShowThePillAtLeast44PointsHigh() throws {
        showList()

        let pill = try node("S02E02, Go to episode").accessibilityFrame
        let pixels = try pixels()
        let fill = Pixels.Colour(red: 0x49, green: 0x45, blue: 0x4F)
        let rows = (Int(pill.minY) - 2 ... Int(pill.maxY) + 2).filter { y in
            (Int(pill.minX) ... Int(pill.maxX)).contains { x in pixels[x, y] == fill }
        }

        XCTAssertGreaterThanOrEqual(rows.count, 43)
    }

    func test_shouldWriteWatchedBesideTheGreenCheckGivenTheEpisodeIsWatched() throws {
        showList(.preview(episode: .preview(isWatched: true)))

        XCTAssertEqual(nodes(labelled: "Watched S02E02").count, 1)
        XCTAssertGreaterThan(try node("Watched S02E02").accessibilityFrame.width, 60)
        XCTAssertTrue(nodes(labelled: "Watched").isEmpty)
    }

    func test_shouldSayNothingAboutWatchedGivenTheEpisodeIsNotWatched() {
        showList()

        XCTAssertTrue(nodes(labelled: "Watched S02E02").isEmpty)
        XCTAssertTrue(nodes(labelled: "Watched").isEmpty)
    }

    func test_shouldShowTheScoreAndTheVotesWithoutBrackets() throws {
        showList()

        _ = try node("9.0/10, 37780 votes")
    }

    func test_shouldPutTheSelectedImageBehindThePageAndChangeItWithTheSelection() throws {
        let pages = try [UIColor.red, .blue, .red].enumerated().map { index, colour in
            try EpisodePage(id: Int64(index + 1), imageUrl: imageFile(colour))
        }
        model.state = .preview(selectedEpisodeId: 1, episodes: pages)
        host(ModelScreen(model: model), settling: 2)

        for y in [4, 1390] {
            let colour = try pixels()[4, y]
            XCTAssertGreaterThan(colour.red, colour.blue + 10, "No red at \(y): \(colour).")
            XCTAssertLessThan(colour.red, 130, "The cover is too weak at \(y): \(colour).")
        }

        model.state = .preview(selectedEpisodeId: 2, episodes: pages)
        settle(2)

        for y in [4, 1390] {
            let colour = try pixels()[4, y]
            XCTAssertGreaterThan(colour.blue, colour.red + 10, "No blue at \(y): \(colour).")
        }
    }

    func test_shouldFadeTheTextWithTheFingerGivenADrag() throws {
        try assertFade(layout: .leftToRight)
    }

    func test_shouldFadeTheTextWithTheFingerGivenARightToLeftLayout() throws {
        try assertFade(layout: .rightToLeft)
    }

    func test_shouldKeepTheTextUpToHalfWayOnlyGivenReduceMotion() throws {
        showText(reduceMotion: true)
        let text = try shownText(title)

        try dragRow(pages: 0.25)
        XCTAssertEqual(try alpha(text), 1, accuracy: 0.05)

        try dragRow(pages: 0.5)
        XCTAssertEqual(try alpha(text), 0, accuracy: 0.05)
    }

    func test_shouldShowTheTextOfTheNewEpisodeGivenASwipeEndsOnIt() throws {
        showText()
        let text = try shownText(title)

        try dragRow(pages: 1)
        XCTAssertEqual(try alpha(text), 0, accuracy: 0.05)

        model.state = .preview(selectedEpisodeId: 3, episode: .preview(code: "S02E03", title: nextTitle))
        settle(1)

        XCTAssertGreaterThan(try brightness(node(nextTitle).accessibilityFrame), 240)
    }

    func test_shouldShowTheTextGivenAFarJumpOrAnotherSeason() throws {
        let pages = (1 ... 150).map { EpisodePage(id: $0, imageUrl: nil) }
        showText(.preview(episodes: pages))

        for id in [140, 3, 150] as [Int64] {
            model.state = .preview(selectedEpisodeId: id, episodes: pages)
            settle(1)

            XCTAssertGreaterThan(try brightness(node(title).accessibilityFrame), 240, "Episode \(id)")
        }

        model.state = .preview(selectedEpisodeId: 1100, episodes: (1001 ... 1150).map { EpisodePage(id: $0, imageUrl: nil) })
        settle(1)

        XCTAssertGreaterThan(try brightness(node(title).accessibilityFrame), 240, "Another season")
    }

    func test_shouldCoverTheImageWithBlackGivenTheDarkTheme() throws {
        try showScreen(.preview(episodes: [EpisodePage(id: 2, imageUrl: imageFile(.black))]))
        XCTAssertLessThan(try pixels()[4, 1390].red, 10)

        try model.state = .preview(episodes: [EpisodePage(id: 2, imageUrl: imageFile(.white))])
        settle(2)
        try XCTAssertEqual(Double(pixels()[4, 1390].red), 71, accuracy: 4)
    }

    func test_shouldCoverTheImageWithTheBackgroundGivenTheLightTheme() throws {
        try model.state = .preview(episodes: [EpisodePage(id: 2, imageUrl: imageFile(.black))])
        host(ModelScreen(model: model).appTheme(LightTheme()), settling: 2)

        try XCTAssertEqual(Double(pixels()[4, 1390].red), 213, accuracy: 4)
    }

    func test_shouldMuteTheSmallTextGivenTheDarkTheme() throws {
        showText(.preview(watchHistory: .preview))

        XCTAssertGreaterThan(try brightness(node(title).accessibilityFrame), 240)
        for label in [overview, "Nov 9, 2024", "Nov 16, 2025 at 9:00 PM"] {
            XCTAssertLessThan(try brightness(node(label).accessibilityFrame), 200, label)
        }
    }

    func test_shouldKeepTheOldBackgroundGivenTheImageOfTheNewEpisodeStillLoads() throws {
        let loader = try HeldImageLoader(images: ["red": png(.red), "blue": png(.blue)], held: "blue")
        let shared = ImagePipeline.shared
        ImagePipeline.shared = ImagePipeline {
            $0.dataLoader = loader
            $0.imageCache = nil
        }
        defer { ImagePipeline.shared = shared }
        let pages = [
            EpisodePage(id: 1, imageUrl: "https://tvmaniac.test/red"),
            EpisodePage(id: 2, imageUrl: "https://tvmaniac.test/blue"),
            EpisodePage(id: 3, imageUrl: nil),
        ]
        showScreen(.preview(selectedEpisodeId: 1, episodes: pages))

        model.state = .preview(selectedEpisodeId: 2, episodes: pages)
        settle(1)
        var colour = try pixels()[4, 1390]
        XCTAssertGreaterThan(colour.red, colour.blue + 10, "The old image is gone: \(colour).")

        loader.release()
        settle(2)
        colour = try pixels()[4, 1390]
        XCTAssertGreaterThan(colour.blue, colour.red + 10, "The new image is not shown: \(colour).")

        model.state = .preview(selectedEpisodeId: 3, episodes: pages)
        settle(2)
        colour = try pixels()[4, 1390]
        XCTAssertEqual(colour, Pixels.Colour(red: 0x37, green: 0x37, blue: 0x37))
    }

    func test_shouldKeepTheOldBackgroundGivenTheNextSeasonIsStillLoading() throws {
        let page = try EpisodePage(id: 1, imageUrl: imageFile(.red))
        showScreen(.preview(selectedEpisodeId: 1, episodes: [page]))

        model.state = .preview(isLoading: true, selectedEpisodeId: 99, episodes: [], episode: nil)
        settle(1)
        var colour = try pixels()[4, 1390]
        XCTAssertGreaterThan(colour.red, colour.blue + 10, "The old image is gone: \(colour).")

        model.state = .preview(loadError: "Failed", selectedEpisodeId: 99, episodes: [], episode: nil)
        settle(1)
        colour = try pixels()[4, 1390]
        XCTAssertEqual(colour, Pixels.Colour(red: 0x37, green: 0x37, blue: 0x37))
    }

    func test_shouldSendNothingGivenTheTextOfAnotherEpisodeIsUnderTheFinger() throws {
        var sent: [EpisodeDetailsScreenAction] = []
        model.state = crossFadeState(
            watchHistory: [EpisodeWatch(id: "first", label: "First watch", date: "Nov 16, 2025", canChangeDate: false)],
            canWatchAgain: true
        )
        host(ModelList(model: model) { sent.append($0) }.appScreen())

        try dragRow(pages: 0.8)
        try useEveryControl()
        XCTAssertEqual(sent, [])

        try dragRow(pages: -0.6)
        try useEveryControl()
        XCTAssertEqual(sent, [.checkTapped, .checkHeld, .rateTapped, .watchAgain])
    }

    func test_shouldShowExactlyOneTextGivenReduceMotionAndTheRowAtHalfAPage() throws {
        showText(crossFadeState(), reduceMotion: true)
        let title = try node(title).accessibilityFrame
        let selected = try shownText(overview)

        try dragRow(pages: 0.5)

        let alphas = try [alpha(selected), alpha(beyond(title))].sorted()
        XCTAssertEqual(alphas[0], 0, accuracy: 0.05)
        XCTAssertEqual(alphas[1], 1, accuracy: 0.05)
    }

    func test_shouldKeepTheNextTextOffTheSeasonLinkGivenItIsLongerThanTheSelectedOne() throws {
        showText(crossFadeState(episode: .preview(overview: "Short."), nextOverview: String(repeating: overview + " ", count: 4)))
        let link = try XCTUnwrap(nodes(labelled: "Season 2 episodes").last).accessibilityFrame
        let before = try colours(link)

        try dragRow(pages: 0.5)

        XCTAssertEqual(try colours(link), before)
    }

    func test_shouldShowTheNextTextGivenTheSelectedEpisodeFailedToLoad() throws {
        var state = crossFadeState()
        state = .preview(loadError: "Failed", episodes: state.episodes, episode: nil, cast: [], crew: [])
        showText(state)
        let resting = try XCTUnwrap(nodes(labelled: "Season 2 episodes").last).accessibilityFrame

        try dragRow(pages: 0.8)

        let link = try XCTUnwrap(nodes(labelled: "Season 2 episodes").last).accessibilityFrame
        XCTAssertGreaterThan(link.minY, resting.minY + 100, "The next text is on the season link.")
        let pixels = try pixels()
        let rows = (Int(resting.minY) ..< Int(link.minY)).filter { y in (16 ..< 200).contains { pixels[$0, y].red > 120 } }
        XCTAssertGreaterThan(rows.count, 40, "The next text is not shown.")
    }

    func test_shouldGiveTheSeasonTileTheAccentTint() throws {
        showText(.preview(adjacentSeason: "Next season"))
        let row = try node("Next season").accessibilityFrame

        let tile = try pixels()[Int(row.minX) + 6, Int(row.midY) - 14]

        XCTAssertGreaterThan(tile.red, tile.blue + 8, "\(tile)")
    }

    func test_shouldShowBothTextsAtHalfAlphaGivenADragHalfWayToTheNextEpisode() throws {
        showText(crossFadeState())
        let title = try node(title).accessibilityFrame
        let selected = try shownText(overview)
        let next = beyond(title)
        let linkTop = try node("Season 2 episodes").accessibilityFrame.minY

        try dragRow(pages: 0.5)
        XCTAssertEqual(try alpha(selected), 0.5, accuracy: 0.1)
        XCTAssertEqual(try alpha(next), 0.5, accuracy: 0.1)
        XCTAssertEqual(try node("Season 2 episodes").accessibilityFrame.minY, linkTop, accuracy: 0.5)

        try dragRow(pages: -0.25)
        XCTAssertEqual(try alpha(selected), 0.75, accuracy: 0.1)
        XCTAssertEqual(try alpha(next), 0.25, accuracy: 0.1)
    }

    func test_shouldShowTheTextOfTheEpisodeTwoPagesAwayGivenSwipesWithoutARest() throws {
        showText(crossFadeState(longTitlePage: 4))
        let title = try node(title).accessibilityFrame
        let selected = try shownText(overview)

        try dragRow(pages: 1.5)
        XCTAssertEqual(try alpha(beyond(title)), 0.5, accuracy: 0.1)

        try dragRow(pages: 0.5)
        XCTAssertEqual(try alpha(beyond(title)), 1, accuracy: 0.1)
        XCTAssertEqual(try alpha(selected), 0, accuracy: 0.05)
        XCTAssertEqual(nodes(labelled: overview).count, 1)
        XCTAssertEqual(nodes(labelled: "Mark watched").count, 1)
        XCTAssertEqual(nodes(labelled: "Rate").count, 1)
        XCTAssertTrue(nodes(labelled: nextTitle).isEmpty)
    }

    func test_shouldKeepTheSharedTextInPlaceGivenTheSelectionArrives() throws {
        let nextOverview = "Caitlyn doubles down on her hunt for Jinx. Ambessa accepts a fateful meeting."
        showText(crossFadeState(nextOverview: nextOverview))
        let top = try node("S02E02, Go to episode").accessibilityFrame.minY
        let bottom = try node(overview).accessibilityFrame.maxY
        let shared = CGRect(x: 0, y: top, width: 402, height: bottom - top)

        try dragRow(pages: 1)
        let before = try colours(shared)

        let loading = crossFadeState(selected: 3, episode: nil, nextOverview: nextOverview)
        model.state = loading
        settle(0.05)
        XCTAssertEqual(try colours(shared), before, "While the episode loads.")
        XCTAssertEqual(nodes(labelled: nextTitle).count, 1)

        model.state = crossFadeState(selected: 3, episode: loading.episodes[2].info, nextOverview: nextOverview)
        settle(0.05)
        XCTAssertEqual(try colours(shared), before, "As the episode arrives.")
        settle(1)
        XCTAssertEqual(try colours(shared), before, "At rest.")
        XCTAssertEqual(nodes(labelled: nextTitle).count, 1)
    }

    func test_shouldSendNothingGivenTheTextStandsInForTheEpisode() throws {
        var sent: [EpisodeDetailsScreenAction] = []
        model.state = crossFadeState(selected: 3, episode: nil)
        host(ModelList(model: model) { sent.append($0) }.appScreen())

        for label in ["S02E03, Go to episode", "Mark watched", "Rate"] {
            _ = try node(label).accessibilityActivate()
        }

        XCTAssertEqual(sent, [])
    }

    func test_shouldShowNoStandInTextGivenTheEpisodeFailsToLoad() {
        showText(.preview(loadError: "Failed", episodes: crossFadeState().episodes, episode: nil))

        XCTAssertTrue(nodes(labelled: title).isEmpty)
        XCTAssertTrue(nodes(labelled: "Mark watched").isEmpty)
    }

    func test_shouldChangeTheTextAtOnceInTheMiddleGivenReduceMotion() throws {
        showText(crossFadeState(), reduceMotion: true)
        let title = try node(title).accessibilityFrame
        let selected = try shownText(overview)

        try dragRow(pages: 0.4)
        XCTAssertEqual(try alpha(selected), 1, accuracy: 0.05)
        XCTAssertEqual(try alpha(beyond(title)), 0, accuracy: 0.05)

        try dragRow(pages: 0.2)
        XCTAssertEqual(try alpha(selected), 0, accuracy: 0.05)
        XCTAssertEqual(try alpha(beyond(title)), 1, accuracy: 0.05)
    }

    private func crossFadeState(
        selected: Int64 = 2,
        episode: EpisodeDetailsEpisode? = .preview(),
        longTitlePage: Int = 3,
        nextOverview: String? = nil,
        watchHistory: [EpisodeWatch] = [],
        canWatchAgain: Bool = false
    ) -> EpisodeDetailsScreen.State {
        let pages = (1 ... 5).map { id in
            EpisodePage(
                id: Int64(id),
                imageUrl: nil,
                info: .preview(
                    code: "S02E0\(id)",
                    title: id == 2 ? title : id == longTitlePage ? nextTitle : "Vi",
                    overview: id == 2 ? overview : nextOverview
                )
            )
        }
        return .preview(
            selectedEpisodeId: selected,
            episodes: pages,
            episode: episode,
            watchHistory: watchHistory,
            canWatchAgain: canWatchAgain,
            cast: [],
            crew: []
        )
    }

    private func useEveryControl() throws {
        _ = try node("Mark watched").accessibilityActivate()
        let hold = try XCTUnwrap(node("Mark watched").accessibilityCustomActions?.first { $0.name == "More" })
        if let handler = hold.actionHandler {
            _ = handler(hold)
        } else {
            _ = hold.target?.perform(hold.selector, with: hold)
        }
        _ = try node("Rate").accessibilityActivate()
        _ = try node("Watch again").accessibilityActivate()
    }

    private func beyond(_ title: CGRect) -> (frame: CGRect, brightness: Int) {
        (CGRect(x: title.maxX + 8, y: title.minY, width: 386 - title.maxX - 8, height: title.height), 248)
    }

    private func colours(_ frame: CGRect) throws -> [Pixels.Colour] {
        let pixels = try pixels()
        return (Int(frame.minY) ..< Int(frame.maxY)).flatMap { y in
            (Int(frame.minX) ..< Int(frame.maxX)).map { x in pixels[x, y] }
        }
    }

    private func assertFade(layout: LayoutDirection, file: StaticString = #filePath, line: UInt = #line) throws {
        showText(.preview(episodes: [1, 2, 3, 4].map { EpisodePage(id: $0, imageUrl: nil) }), layout: layout)
        let texts = try [shownText(title), shownText(overview)]

        for (pages, expected) in [(0.25, 0.5), (0.5, 0), (-0.75, 1)] as [(CGFloat, CGFloat)] {
            try dragRow(pages: pages)
            for text in texts {
                XCTAssertEqual(try alpha(text), expected, accuracy: 0.1, "After \(pages)", file: file, line: line)
            }
        }
    }

    private func shownText(_ label: String) throws -> (frame: CGRect, brightness: Int) {
        let frame = try node(label).accessibilityFrame
        return try (frame, brightness(frame))
    }

    private func alpha(_ text: (frame: CGRect, brightness: Int)) throws -> CGFloat {
        let background = try pixels()[4, Int(text.frame.midY)].red
        return try CGFloat(brightness(text.frame) - background) / CGFloat(text.brightness - background)
    }

    private func brightness(_ frame: CGRect) throws -> Int {
        let pixels = try pixels()
        return (Int(frame.minY) ..< Int(frame.maxY)).flatMap { y in
            (Int(frame.minX) ..< Int(frame.maxX)).map { x in pixels[x, y].red }
        }.max() ?? 0
    }

    private func showText(
        _ state: EpisodeDetailsScreen.State = .preview(),
        layout: LayoutDirection = .leftToRight,
        reduceMotion: Bool = false
    ) {
        model.state = state
        host(
            ModelList(model: model, onAction: { _ in })
                .appScreen()
                .environment(\.layoutDirection, layout)
                .environment(\._accessibilityReduceMotion, reduceMotion)
        )
    }

    private func showScreen(_ state: EpisodeDetailsScreen.State) {
        model.state = state
        host(ModelScreen(model: model), settling: 2)
    }

    private func png(_ colour: UIColor) throws -> Data {
        try Data(contentsOf: XCTUnwrap(URL(string: imageFile(colour))))
    }

    private func imageFile(_ colour: UIColor) throws -> String {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let size = CGSize(width: 320, height: 180)
        let data = UIGraphicsImageRenderer(size: size, format: format).pngData { context in
            colour.setFill()
            context.fill(CGRect(origin: .zero, size: size))
        }
        let file = FileManager.default.temporaryDirectory.appendingPathComponent("\(UUID().uuidString).png")
        try data.write(to: file)
        return file.absoluteString
    }

    private func screen(_ state: EpisodeDetailsScreen.State) -> EpisodeDetailsScreen {
        EpisodeDetailsScreen(state: state, toast: .constant(nil), onAction: { _ in })
    }

    private func showList(_ state: EpisodeDetailsScreen.State = .preview(), layout: LayoutDirection = .leftToRight) {
        model.state = state
        host(
            ModelList(model: model, onAction: { _ in })
                .blurImage(true)
                .environment(\.layoutDirection, layout)
        )
    }

    private func selectedImage() throws -> CGRect {
        try XCTUnwrap(blurredImageFrames().first { $0.minX < 201 && $0.maxX > 201 }, "No image in the centre.")
    }

    private func dragRow(pages: CGFloat) throws {
        let rows = scrollViews().filter { $0.contentSize.width > $0.bounds.width }
        let row = try XCTUnwrap(rows.min { $0.convert($0.bounds, to: nil).minY < $1.convert($1.bounds, to: nil).minY })
        let step = row.bounds.width - row.adjustedContentInset.left - row.adjustedContentInset.right + 8
        row.contentOffset.x += pages * step
        settle()
    }

    private func assertImages(scales: [CGFloat], file: StaticString = #filePath, line: UInt = #line) throws {
        let frames = blurredImageFrames()
        guard frames.count == scales.count else {
            return XCTFail("\(frames.count) images: \(frames)", file: file, line: line)
        }

        for (frame, scale) in zip(frames, scales) {
            XCTAssertEqual(frame.width, width * scale, accuracy: 0.5, "Width of \(frame)", file: file, line: line)
            XCTAssertEqual(frame.height, height * scale, accuracy: 0.5, "Height of \(frame)", file: file, line: line)
            XCTAssertEqual(frame.midY, frames[1].midY, accuracy: 0.5, "Centre of \(frame)", file: file, line: line)
        }
        let onScreen = frames.filter { $0.maxX > 0 && $0.minX < 402 }
        XCTAssertGreaterThanOrEqual(onScreen.count, 2, "Too few images on screen.", file: file, line: line)
        for (left, right) in zip(onScreen, onScreen.dropFirst()) {
            XCTAssertEqual(right.minX - left.maxX, 8, accuracy: 0.5, "Gap after \(left)", file: file, line: line)
        }
    }
}

private struct ModelScreen: View {
    @ObservedObject var model: ScreenModel

    var body: some View {
        EpisodeDetailsScreen(state: model.state, toast: .constant(nil), onAction: { _ in })
    }
}

private final class HeldImageLoader: DataLoading, Cancellable, @unchecked Sendable {
    private let images: [String: Data]
    private let held: String
    private var waiting: [() -> Void] = []
    private var isReleased = false
    private let lock = NSLock()

    init(images: [String: Data], held: String) {
        self.images = images
        self.held = held
    }

    func loadData(
        with request: URLRequest,
        didReceiveData: @escaping (Data, URLResponse) -> Void,
        completion: @escaping (Error?) -> Void
    ) -> any Cancellable {
        guard let url = request.url, let data = images[url.lastPathComponent] else {
            completion(URLError(.fileDoesNotExist))
            return self
        }
        let deliver = {
            didReceiveData(data, URLResponse(url: url, mimeType: "image/png", expectedContentLength: data.count, textEncodingName: nil))
            completion(nil)
        }
        lock.lock()
        let isHeld = url.lastPathComponent == held && !isReleased
        if isHeld {
            waiting.append(deliver)
        }
        lock.unlock()
        if !isHeld {
            deliver()
        }
        return self
    }

    func release() {
        lock.lock()
        isReleased = true
        let deliveries = waiting
        waiting = []
        lock.unlock()
        deliveries.forEach { $0() }
    }

    func cancel() {}
}
