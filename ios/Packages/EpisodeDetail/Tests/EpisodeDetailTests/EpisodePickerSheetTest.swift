import DesignSystem
@testable import EpisodeDetailUI
import SwiftUI
import XCTest

final class EpisodePickerSheetTest: AccessibilityHostTestCase {
    private var sent: [EpisodeDetailsScreenAction] = []
    private var chosen: [Int64] = []

    func test_shouldReadTheNumberAndTitleOfACellOnceAndMarkOnlyTheCurrentOneGivenTheNumbersStyle() {
        showCells(style: .numbers)

        XCTAssertEqual(buttonLabels(), (1 ... 9).map { "Episode \($0), Title \($0)" })
        XCTAssertEqual(selectedLabels(), ["Episode 4, Title 4"])
        XCTAssertTrue(nodes(labelled: "4").isEmpty)
    }

    func test_shouldReadAnImageCellOnceByItsNumberAndTitleGivenTheImagesStyle() {
        showCells(style: .images)

        XCTAssertEqual(buttonLabels(), (1 ... 9).map { "Episode \($0), Title \($0)" })
        XCTAssertEqual(selectedLabels(), ["Episode 4, Title 4"])
        XCTAssertTrue(nodes(labelled: "Episode 4").isEmpty)
    }

    func test_shouldChooseTheEpisodeGivenItsCellIsActivated() throws {
        showCells(style: .numbers)

        XCTAssertTrue(try node("Episode 7, Title 7").accessibilityActivate())

        XCTAssertEqual(chosen, [7])
    }

    func test_shouldGiveEachCellATargetOf44Points() {
        for style in EpisodePickerMode.allCases {
            showCells(style: style)

            buttons().forEach { assertTarget($0) }
            XCTAssertEqual(buttons().count, 9)
        }
    }

    func test_shouldShowNumberCells44PointsHighAndWiderThanHigh() {
        showCells(style: .numbers)

        for cell in buttons() {
            XCTAssertEqual(cell.accessibilityFrame.height, 44, accuracy: 0.5)
            XCTAssertGreaterThan(cell.accessibilityFrame.width, 56)
        }
        XCTAssertEqual(buttons().count, 9)
    }

    func test_shouldShowTheNumberOnTheImageGivenTheImagesStyle() {
        showCells(style: .images)

        for cell in buttons() {
            XCTAssertEqual(cell.accessibilityFrame.height, cell.accessibilityFrame.width * 9 / 16, accuracy: 0.5)
        }
        XCTAssertEqual(buttons().count, 9)
    }

    func test_shouldShowFiveNumbersAndTwoImagesInARowGivenAPhone() throws {
        for (style, columns) in [(EpisodePickerMode.numbers, 5), (.images, 2)] {
            showGrid(style: style, width: 402)

            XCTAssertEqual(try cellsInTheFirstRow(), columns, "\(style)")
        }
    }

    func test_shouldShowMoreColumnsGivenAWideScreen() throws {
        for (style, columns) in [(EpisodePickerMode.numbers, 10), (.images, 4)] {
            showGrid(style: style, width: 700, isWide: true)

            XCTAssertEqual(try cellsInTheFirstRow(), columns, "\(style)")
        }
    }

    func test_shouldPutTheFirstEpisodeAtTheRightGivenARightToLeftLayout() throws {
        host(cells(style: .numbers).environment(\.layoutDirection, .rightToLeft))

        let first = try node("Episode 1, Title 1").accessibilityFrame
        let second = try node("Episode 2, Title 2").accessibilityFrame
        XCTAssertGreaterThan(first.minX, second.minX)
    }

    func test_shouldStartTheGridAtTheCurrentEpisodeGivenASeasonOf150Episodes() throws {
        for style in EpisodePickerMode.allCases {
            for current in [1, 120, 150] {
                showGrid(style: style, episodes: .preview(count: 150, current: current))

                try assertVisible(index: current - 1, of: 150, columns: style == .numbers ? 5 : 2)
            }
        }
    }

    func test_shouldStartAtTheCurrentEpisodeAgainGivenTheStyleChanges() throws {
        let model = PickerModel(.preview(episodes: .preview(count: 150, current: 120)))
        host(PickerHost(model: model, onAction: { _ in }), height: 500, settling: 1)

        model.picker = .preview(style: .images, episodes: .preview(count: 150, current: 120))
        settle(1)

        try assertVisible(index: 119, of: 150, columns: 2)
    }

    func test_shouldStartAtTheCurrentEpisodeGivenAnotherSeasonLoads() throws {
        let model = PickerModel(.preview(episodes: [], isLoading: true))
        host(PickerHost(model: model, onAction: { _ in }), height: 500, settling: 1)

        model.picker = .preview(episodes: .preview(count: 150, current: 90))
        settle(1)

        try assertVisible(index: 89, of: 150, columns: 5)
    }

    func test_shouldBlurEveryImageButTheWatchedCurrentOneGivenHideSpoilers() {
        host(cells(style: .images, selectedEpisodeId: 4, isSelectedWatched: true).blurImage(true))

        XCTAssertEqual(blurredImageCentres().count, 8)

        host(cells(style: .images, selectedEpisodeId: 4, isSelectedWatched: false).blurImage(true))

        XCTAssertEqual(blurredImageCentres().count, 9)
    }

    func test_shouldSendTheMatchingActionGivenEachControlOfTheSheetIsActivated() throws {
        showSheet(.preview())

        for label in ["Dismiss", "Season 2, 9 episodes", "Images", "Numbers"] {
            XCTAssertTrue(try node(label).accessibilityActivate(), "\(label) did not activate.")
        }

        XCTAssertEqual(
            sent,
            [.pickerDismissed, .seasonListOpened, .pickerStyleSelected(.images), .pickerStyleSelected(.numbers)]
        )
    }

    func test_shouldMarkOnlyTheShownStyleAsSelected() throws {
        showSheet(.preview(style: .images))

        XCTAssertTrue(try node("Images").accessibilityTraits.contains(.selected))
        XCTAssertFalse(try node("Numbers").accessibilityTraits.contains(.selected))
    }

    func test_shouldLeaveTheSameGapOnEachSideOfTheChosenStyle() throws {
        for style in EpisodePickerMode.allCases {
            showSwitch(style)
            let numbers = try node("Numbers").accessibilityFrame
            let images = try node("Images").accessibilityFrame
            let track = numbers.union(images)
            let chosen = style == .numbers ? numbers : images
            let pixels = try pixels()
            let isTinted = { (x: Int, y: Int) in pixels[x, y].red > pixels[x, y].blue + 8 }
            let across = (Int(track.minX) ..< Int(track.maxX)).filter { isTinted($0, Int(track.midY)) }
            let down = (Int(track.minY) ..< Int(track.maxY)).filter { isTinted(Int(chosen.minX) + 30, $0) }
            let left = try CGFloat(XCTUnwrap(across.first)) - chosen.minX
            let right = try chosen.maxX - CGFloat(XCTUnwrap(across.last)) - 1
            let top = try CGFloat(XCTUnwrap(down.first)) - track.minY
            let bottom = try track.maxY - CGFloat(XCTUnwrap(down.last)) - 1

            for gap in [left, right, top, bottom] {
                XCTAssertEqual(gap, 2, accuracy: 1, "\(style): \(left), \(right), \(top), \(bottom)")
            }
            XCTAssertEqual(left, right, "\(style)")
            XCTAssertEqual(top, bottom, "\(style)")
            XCTAssertEqual(left, top, "\(style)")
        }
    }

    func test_shouldDrawAFaintBorderAroundTheStyleSwitch() throws {
        showSwitch(.numbers)
        let images = try node("Images").accessibilityFrame

        let edge = try pixels()[Int(images.midX), Int(images.minY)]
        let inside = try pixels()[Int(images.midX), Int(images.minY) + 4]

        XCTAssertGreaterThan(edge.red, inside.red + 10, "\(edge) \(inside)")
    }

    func test_shouldGoBackFromTheSeasonListGivenItIsShown() throws {
        showSheet(.preview(isChoosingSeason: true))

        XCTAssertTrue(try node("Choose season").accessibilityTraits.contains(.header))
        XCTAssertTrue(nodes(labelled: "Images").isEmpty)
        XCTAssertTrue(try node("Navigate back").accessibilityActivate())
        XCTAssertTrue(try node("Dismiss").accessibilityActivate())

        XCTAssertEqual(sent, [.seasonListClosed, .pickerDismissed])
    }

    func test_shouldListTheSeasonsAndMarkTheSelectedOne() throws {
        host(EpisodePickerSeasonRows(seasons: .preview, tags: EpisodeDetailsTags(), onAction: { [unowned self] in sent.append($0) }))

        XCTAssertEqual(buttonLabels(), ["Specials, 24 episodes", "Season 1, 9 episodes", "Season 2, 9 episodes"])
        XCTAssertEqual(selectedLabels(), ["Season 2, 9 episodes"])
        buttons().forEach { assertTarget($0) }
        XCTAssertTrue(try node("Specials, 24 episodes").accessibilityActivate())

        XCTAssertEqual(sent, [.pickerSeasonSelected(0)])
    }

    func test_shouldGiveEachControlOfTheSheetATargetOf44Points() {
        showSheet(.preview())

        XCTAssertEqual(buttons().compactMap(\.accessibilityLabel), ["Dismiss", "Season 2, 9 episodes", "Numbers", "Images"])
        buttons().forEach { assertTarget($0) }
    }

    func test_shouldRetryGivenTheSeasonDidNotLoad() throws {
        var retries = 0
        host(EpisodePickerStatus(error: "Failed", labels: .preview, tags: EpisodeDetailsTags(), onRetry: { retries += 1 }))

        _ = try node("Failed")
        try assertTarget(node("Retry"))
        XCTAssertTrue(try node("Retry").accessibilityActivate())

        XCTAssertEqual(retries, 1)
    }

    func test_shouldSayTheSeasonHasNotAiredGivenItHasNoEpisodes() throws {
        host(EpisodePickerStatus(error: nil, labels: .preview, tags: EpisodeDetailsTags(), onRetry: {}))

        _ = try node("This season has not aired yet.")
        XCTAssertTrue(buttons().isEmpty)
    }

    private func buttons() -> [NSObject] {
        nodes().filter { $0.accessibilityTraits.contains(.button) }
    }

    private func buttonLabels() -> [String] {
        buttons().compactMap(\.accessibilityLabel)
    }

    private func selectedLabels() -> [String] {
        buttons().filter { $0.accessibilityTraits.contains(.selected) }.compactMap(\.accessibilityLabel)
    }

    private func assertTarget(_ control: NSObject, file: StaticString = #filePath, line: UInt = #line) {
        let size = control.accessibilityFrame.size
        XCTAssertTrue(
            size.width >= 43.9 && size.height >= 43.9,
            "\(control.accessibilityLabel ?? "?") is \(size).",
            file: file,
            line: line
        )
    }

    private func cells(style: EpisodePickerMode, selectedEpisodeId: Int64 = 4, isSelectedWatched: Bool = false) -> some View {
        EpisodePickerCells(
            episodes: .preview(),
            style: style,
            columns: style == .numbers ? 5 : 2,
            tags: EpisodeDetailsTags(),
            selectedEpisodeId: selectedEpisodeId,
            isSelectedWatched: isSelectedWatched,
            onSelected: { [unowned self] in chosen.append($0) }
        )
    }

    private func showCells(style: EpisodePickerMode) {
        host(cells(style: style))
    }

    private func showGrid(
        style: EpisodePickerMode,
        episodes: [PickerEpisode] = .preview(count: 40, current: 1),
        width: CGFloat = 402,
        isWide: Bool = false
    ) {
        host(
            EpisodePickerGrid(
                episodes: episodes,
                style: style,
                tags: EpisodeDetailsTags(),
                selectedEpisodeId: 1,
                isSelectedWatched: false,
                isWide: isWide,
                header: EmptyView(),
                onSelected: { _ in }
            )
            .frame(width: width, height: 300)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading),
            height: 800,
            settling: 1
        )
        resize(width: width)
    }

    private func showSwitch(_ style: EpisodePickerMode) {
        host(sheet(.preview(style: style)).appScreen())
    }

    private func showSheet(_ picker: EpisodePicker) {
        host(sheet(picker))
    }

    private func sheet(_ picker: EpisodePicker) -> EpisodePickerSheet {
        EpisodePickerSheet(
            picker: picker,
            labels: .preview,
            tags: EpisodeDetailsTags(),
            selectedEpisodeId: 4,
            isSelectedWatched: false,
            isWide: false,
            onAction: { [unowned self] in sent.append($0) }
        )
    }

    private func grid() throws -> UIScrollView {
        try XCTUnwrap(scrollViews().first { $0.contentSize.height > 0 }, "No grid.")
    }

    private func cellsInTheFirstRow() throws -> Int {
        let grid = try grid()
        let cell = try XCTUnwrap(cellSize(of: grid))
        return Int(((grid.bounds.width - 2 * 16 + 8) / (cell + 8)).rounded())
    }

    private func cellSize(of grid: UIScrollView) -> CGFloat? {
        let widths = layers(grid.layer).map(\.bounds.size).filter { $0.width > 40 && $0.width < grid.bounds.width - 40 }
        return widths.map(\.width).max()
    }

    private func layers(_ layer: CALayer) -> [CALayer] {
        [layer] + (layer.sublayers ?? []).flatMap(layers)
    }

    private func assertVisible(index: Int, of count: Int, columns: Int, file: StaticString = #filePath, line: UInt = #line) throws {
        let grid = try grid()
        let rows = (count + columns - 1) / columns
        let padding: CGFloat = 8
        let rowStride = (grid.contentSize.height - 2 * padding + 8) / CGFloat(rows)
        let top = padding + CGFloat(index / columns) * rowStride
        let visible = grid.contentOffset.y + grid.adjustedContentInset.top
        XCTAssertTrue(
            top >= visible - 1 && top + rowStride - 8 <= visible + grid.bounds.height + 1,
            "Episode \(index + 1) is at \(top) and the grid shows \(visible) to \(visible + grid.bounds.height).",
            file: file,
            line: line
        )
    }
}

final class PickerModel: ObservableObject {
    @Published var picker: EpisodePicker

    init(_ picker: EpisodePicker) {
        self.picker = picker
    }
}

struct PickerHost: View {
    @ObservedObject var model: PickerModel
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        EpisodePickerSheet(
            picker: model.picker,
            labels: .preview,
            tags: EpisodeDetailsTags(),
            selectedEpisodeId: 1,
            isSelectedWatched: false,
            isWide: false,
            onAction: onAction
        )
    }
}
