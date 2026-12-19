import Resourced
import XCTest

final class ImageTests: XCTestCase {
    func testBundle() {
        XCTAssertNotNil(Resourced.bundle)
    }
}
