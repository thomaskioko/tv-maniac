@testable import Components
import XCTest

final class PosterCaptionLabelsTest: XCTestCase {
    private let labels = PosterCaptionLabels(
        scoreFormat: { "Score \($0)" },
        dateFormat: { "Starts \($0)" },
        inLibrary: "In your library"
    )

    func test_SpokenText_ReadsTheScoreAndTheLibraryState() {
        let score = 7.5.formatted(.number.precision(.fractionLength(1)))

        XCTAssertEqual(
            labels.spokenText(title: "Loki", score: 7.5, date: nil, isInLibrary: true),
            "Loki, Score \(score), In your library"
        )
    }

    func test_SpokenText_ReadsTheStartDateOfAShowThatStartsSoon() {
        XCTAssertEqual(labels.spokenText(title: "Lanterns", score: nil, date: "Jan 15", isInLibrary: false), "Lanterns, Starts Jan 15")
    }

    func test_SpokenText_ReadsOnlyTheTitleOfAShowWithNoScore() {
        XCTAssertEqual(labels.spokenText(title: "Andor", score: nil, date: nil, isInLibrary: false), "Andor")
    }
}
