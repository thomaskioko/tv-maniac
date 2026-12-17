@testable import SnapshotTestingLib
import XCTest

final class SnapshotDirectoryTests: XCTestCase {
    private let sourceFile = "ios/Packages/Components/Tests/ComponentsTests/ChipViewTest.swift"

    func testUsesTheDefaultFolderForAnAbsoluteSourcePath() {
        let environment = ["SNAPSHOT_SOURCE_ROOT": "/source", "TEST_SRCDIR": "/runfiles"]

        XCTAssertNil(snapshotDirectory(sourceFile: "/repo/\(sourceFile)", environment: environment))
    }

    func testUsesTheSourceRootForARelativeSourcePath() {
        let environment = ["SNAPSHOT_SOURCE_ROOT": "/source", "TEST_SRCDIR": "/runfiles"]

        XCTAssertEqual(
            snapshotDirectory(sourceFile: sourceFile, environment: environment),
            "/source/ios/Packages/Components/Tests/ComponentsTests/__Snapshots__/ChipViewTest"
        )
    }

    func testUsesTheMainRunfilesForARelativeSourcePathWithoutASourceRoot() {
        XCTAssertEqual(
            snapshotDirectory(sourceFile: sourceFile, environment: ["TEST_SRCDIR": "/runfiles"]),
            "/runfiles/_main/ios/Packages/Components/Tests/ComponentsTests/__Snapshots__/ChipViewTest"
        )
    }

    func testUsesTheDefaultFolderForARelativeSourcePathWithoutARoot() {
        XCTAssertNil(snapshotDirectory(sourceFile: sourceFile, environment: [:]))
    }
}
