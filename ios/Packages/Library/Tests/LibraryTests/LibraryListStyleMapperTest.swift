import Models
import TvManiac
import TvManiacKit
import XCTest

class LibraryListStyleMapperTest: XCTestCase {
    func testGridLayoutMapsToGridStyle() {
        XCTAssertEqual(LibraryListStyle.grid.toSwift(), .grid)
    }

    func testListLayoutMapsToListStyle() {
        XCTAssertEqual(LibraryListStyle.list.toSwift(), .list)
    }

    func testCompactLayoutMapsToCompactStyle() {
        XCTAssertEqual(LibraryListStyle.compact.toSwift(), .compact)
    }

    func testDetailedLayoutMapsToDetailedStyle() {
        XCTAssertEqual(LibraryListStyle.detailed.toSwift(), .detailed)
    }

    func testGridStyleMapsToGridLayout() {
        XCTAssertEqual(SwiftListStyle.grid.toLibraryListStyle, LibraryListStyle.grid)
    }

    func testListStyleMapsToListLayout() {
        XCTAssertEqual(SwiftListStyle.list.toLibraryListStyle, LibraryListStyle.list)
    }

    func testCompactStyleMapsToCompactLayout() {
        XCTAssertEqual(SwiftListStyle.compact.toLibraryListStyle, LibraryListStyle.compact)
    }

    func testDetailedStyleMapsToDetailedLayout() {
        XCTAssertEqual(SwiftListStyle.detailed.toLibraryListStyle, LibraryListStyle.detailed)
    }
}
