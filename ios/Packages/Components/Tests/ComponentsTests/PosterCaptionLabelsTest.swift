@testable import Components
import XCTest

final class PosterCaptionLabelsTest: XCTestCase {
    private let labels = PosterCaptionLabels(scoreFormat: { "Score \($0)" }, inLibrary: "In your library")

    func test_SpokenText_ReadsTheScoreAndTheLibraryState() {
        let score = 7.5.formatted(.number.precision(.fractionLength(1)))

        XCTAssertEqual(
            labels.spokenText(title: "Loki", score: 7.5, date: nil, isInLibrary: true),
            "Loki, Score \(score), In your library"
        )
    }

    func test_SpokenText_ReadsOnlyTheTitleOfAShowWithNoScore() {
        XCTAssertEqual(labels.spokenText(title: "Andor", score: nil, date: nil, isInLibrary: false), "Andor")
    }
}
