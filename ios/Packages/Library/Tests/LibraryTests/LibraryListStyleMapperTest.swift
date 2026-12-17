import Models
import TvManiac
import TvManiacKit
import XCTest

class LibraryListStyleMapperTest: XCTestCase {
    func test_should_map_to_grid_style_given_grid_layout() {
        XCTAssertEqual(LibraryListStyle.grid.toSwift(), .grid)
    }

    func test_should_map_to_list_style_given_list_layout() {
        XCTAssertEqual(LibraryListStyle.list.toSwift(), .list)
    }

    func test_should_map_to_compact_style_given_compact_layout() {
        XCTAssertEqual(LibraryListStyle.compact.toSwift(), .compact)
    }

    func test_should_map_to_detailed_style_given_detailed_layout() {
        XCTAssertEqual(LibraryListStyle.detailed.toSwift(), .detailed)
    }

    func test_should_map_to_grid_layout_given_grid_style() {
        XCTAssertEqual(SwiftListStyle.grid.toLibraryListStyle, LibraryListStyle.grid)
    }

    func test_should_map_to_list_layout_given_list_style() {
        XCTAssertEqual(SwiftListStyle.list.toLibraryListStyle, LibraryListStyle.list)
    }

    func test_should_map_to_compact_layout_given_compact_style() {
        XCTAssertEqual(SwiftListStyle.compact.toLibraryListStyle, LibraryListStyle.compact)
    }

    func test_should_map_to_detailed_layout_given_detailed_style() {
        XCTAssertEqual(SwiftListStyle.detailed.toLibraryListStyle, LibraryListStyle.detailed)
    }
}
