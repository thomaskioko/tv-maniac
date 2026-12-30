@testable import EpisodeDetailUI
import SwiftUI
import XCTest

final class EpisodeDetailsLogicTest: XCTestCase {
    private let pages = [1, 2, 3].map { EpisodePage(id: $0, imageUrl: nil) }

    func test_shouldSendTheEpisodeOnceGivenTheRowRestsOnAnotherOne() {
        var position = EpisodeRowPosition(restedId: 1)

        XCTAssertEqual(position.rest(on: 2, selected: 1), 2)
        XCTAssertNil(position.rest(on: 2, selected: 1))
    }

    func test_shouldSendNothingGivenTheRowRestsOnTheSelectedEpisode() {
        var position = EpisodeRowPosition(restedId: 1)

        XCTAssertNil(position.rest(on: 1, selected: 1))
        XCTAssertNil(position.rest(on: nil, selected: 1))
    }

    func test_shouldSendAgainGivenTheRowReturnsToTheFirstEpisode() {
        var position = EpisodeRowPosition(restedId: 1)

        _ = position.rest(on: 2, selected: 1)

        XCTAssertEqual(position.rest(on: 1, selected: 2), 1)
    }

    func test_shouldMoveAndSendNothingGivenTheSelectionChangesOutside() {
        var position = EpisodeRowPosition(restedId: 1)

        XCTAssertTrue(position.follow(3))
        XCTAssertNil(position.rest(on: 3, selected: 3))
    }

    func test_shouldStayGivenTheSelectionCatchesUpWithTheRow() {
        var position = EpisodeRowPosition(restedId: 1)

        _ = position.rest(on: 2, selected: 1)

        XCTAssertFalse(position.follow(2))
    }

    func test_shouldFindTheNeighborGivenOneExists() {
        XCTAssertEqual(pages.neighbor(of: 2, offset: 1), 3)
        XCTAssertEqual(pages.neighbor(of: 2, offset: -1), 1)
    }

    func test_shouldFindNoNeighborGivenTheFirstOrTheLastEpisode() {
        XCTAssertNil(pages.neighbor(of: 3, offset: 1))
        XCTAssertNil(pages.neighbor(of: 1, offset: -1))
        XCTAssertNil(pages.neighbor(of: 9, offset: 1))
    }

    func test_shouldMoveOnePageGivenAHardSwipeFarBeyondTheNeighbor() {
        XCTAssertEqual(swipedPage(from: 330, to: 1650, velocity: 5), 2)
        XCTAssertEqual(swipedPage(from: 990, to: -400, velocity: -5), 2)
    }

    func test_shouldMoveOnePageGivenAShortQuickSwipe() {
        XCTAssertEqual(swipedPage(from: 330, to: 360, velocity: 0.5), 2)
        XCTAssertEqual(swipedPage(from: 330, to: 300, velocity: -0.5), 0)
    }

    func test_shouldTakeTheNearestPageGivenASlowDragThatStops() {
        XCTAssertEqual(swipedPage(from: 0, to: 376, velocity: 0), 1)
        XCTAssertEqual(swipedPage(from: 330, to: 400, velocity: 0), 1)
        XCTAssertEqual(swipedPage(from: 330, to: 100, velocity: 0), 0)
        XCTAssertEqual(swipedPage(from: 330, to: 1300, velocity: 0), 2)
    }

    func test_shouldComeBackGivenADragThatIsThrownBack() {
        XCTAssertEqual(swipedPage(from: 330, to: 400, velocity: -0.5), 1)
    }

    func test_shouldStayInTheSeasonGivenASwipePastTheFirstOrTheLastPage() {
        XCTAssertEqual(swipedPage(from: 0, to: -400, velocity: -2), 0)
        XCTAssertEqual(swipedPage(from: 1980, to: 2400, velocity: 2), 6)
    }

    func test_shouldCountFromTheNearestPageGivenASwipeBeforeTheRowRests() {
        XCTAssertEqual(swipedPage(from: 450, to: 1400, velocity: 3), 2)
        XCTAssertEqual(swipedPage(from: 550, to: 1400, velocity: 3), 3)
    }

    func test_shouldShowTheFullErrorGivenNothingIsSavedAndTheLoadFailed() {
        let content = episodeDetailsContent(hasPages: false, hasEpisode: false, isLoading: false, loadError: "Failed")

        XCTAssertEqual(content, .failed("Failed"))
    }

    func test_shouldShowTheLoadingViewGivenNothingIsSaved() {
        XCTAssertEqual(episodeDetailsContent(hasPages: false, hasEpisode: false, isLoading: false, loadError: nil), .loading)
        XCTAssertEqual(episodeDetailsContent(hasPages: false, hasEpisode: true, isLoading: true, loadError: nil), .loading)
    }

    func test_shouldShowTheContentGivenSomethingIsSaved() {
        XCTAssertEqual(episodeDetailsContent(hasPages: true, hasEpisode: false, isLoading: true, loadError: "Failed"), .loaded)
        XCTAssertEqual(episodeDetailsContent(hasPages: false, hasEpisode: true, isLoading: false, loadError: "Failed"), .loaded)
    }

    func test_shouldShowOnlyTheImageOfTheSelectedEpisodeGivenItIsWatched() {
        XCTAssertTrue(showsImage(pageId: 2, selectedEpisodeId: 2, isSelectedWatched: true))
        XCTAssertFalse(showsImage(pageId: 2, selectedEpisodeId: 2, isSelectedWatched: false))
        XCTAssertFalse(showsImage(pageId: 1, selectedEpisodeId: 2, isSelectedWatched: true))
    }

    func test_shouldWriteOneLineForEachJobGivenAPersonWithTwoJobs() {
        let crew = [
            EpisodeCredit(id: 20, name: "Arnaud Delord", role: "Director", profileUrl: nil),
            EpisodeCredit(id: 21, name: "Pascal Charrue", role: "Director", profileUrl: nil),
            EpisodeCredit(id: 22, name: "Amanda Overton", role: "Writer", profileUrl: nil),
            EpisodeCredit(id: 21, name: "Pascal Charrue", role: "Writer", profileUrl: nil),
        ]

        XCTAssertEqual(crewLines(crew), [
            "Director: Arnaud Delord, Pascal Charrue",
            "Writer: Amanda Overton, Pascal Charrue",
        ])
    }

    func test_shouldWriteTheScoreWithTheSeparatorOfTheDevice() {
        XCTAssertEqual(scoreText(rating: 9, votes: "37780 votes", locale: Locale(identifier: "en_US")), "9.0 (37780 votes)")
        XCTAssertEqual(scoreText(rating: 8.5, votes: nil, locale: Locale(identifier: "de_DE")), "8,5")
    }

    func test_shouldFadeTheTextFor200MillisecondsGivenMotionIsNotReduced() {
        XCTAssertEqual(episodeTextAnimation(reduceMotion: false), .easeInOut(duration: 0.2))
    }

    func test_shouldNotFadeTheTextGivenReducedMotion() {
        XCTAssertNil(episodeTextAnimation(reduceMotion: true))
    }

    private func swipedPage(from start: CGFloat, to target: CGFloat, velocity: CGFloat) -> Int {
        pageAfterSwipe(from: start, to: target, velocity: velocity, pageStep: 330, pageCount: 7)
    }

    func test_shouldFitFiveNumbersAndTwoImagesGivenAPhone() {
        XCTAssertEqual(pickerColumns(width: 370, spacing: 8, style: .numbers, isWide: false), 5)
        XCTAssertEqual(pickerColumns(width: 370, spacing: 8, style: .images, isWide: false), 2)
    }

    func test_shouldFitMoreColumnsGivenAWideScreen() {
        XCTAssertEqual(pickerColumns(width: 668, spacing: 8, style: .numbers, isWide: true), 10)
        XCTAssertEqual(pickerColumns(width: 668, spacing: 8, style: .images, isWide: true), 4)
    }

    func test_shouldKeepEachCellAtItsSmallestSizeGivenANarrowWidth() {
        XCTAssertEqual(pickerColumns(width: 248, spacing: 8, style: .numbers, isWide: false), 4)
        XCTAssertEqual(pickerColumns(width: 100, spacing: 8, style: .images, isWide: false), 1)
    }
}
