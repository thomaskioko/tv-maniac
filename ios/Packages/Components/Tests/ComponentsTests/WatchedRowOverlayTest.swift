@testable import Components
import XCTest

class WatchedRowOverlayTest: XCTestCase {
    func test_WatchedRowOverlay_FadesForThreeHundredMilliseconds() {
        XCTAssertEqual(WatchedRowOverlay.fade(reduceMotion: false), .easeInOut(duration: 0.3))
    }

    func test_WatchedRowOverlay_HasNoFadeWithReducedMotion() {
        XCTAssertNil(WatchedRowOverlay.fade(reduceMotion: true))
    }
}
