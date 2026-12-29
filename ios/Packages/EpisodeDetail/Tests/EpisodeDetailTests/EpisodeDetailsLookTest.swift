@testable import EpisodeDetailUI
import SwiftUI
import XCTest

final class EpisodeDetailsLookTest: AccessibilityHostTestCase {
    private let model = ScreenModel()

    private let width: CGFloat = 354
    private let height: CGFloat = 354 * 9 / 16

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
        let row = try XCTUnwrap(scrollViews().min { $0.convert($0.bounds, to: nil).minY < $1.convert($1.bounds, to: nil).minY })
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
