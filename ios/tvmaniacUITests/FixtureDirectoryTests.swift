import XCTest

final class FixtureDirectoryTests: XCTestCase {
    func testFindsTheFixturesNextToAnAbsoluteSourcePath() {
        let directory = XCUIApplication.fixtureDirectory(
            sourceFile: "/repo/ios/tvmaniacUITests/XCUIApplicationExtensions.swift",
            environment: ["TEST_SRCDIR": "/runfiles"]
        )

        XCTAssertEqual(directory, "/repo/core/integration/stubs/src/commonMain/resources")
    }

    func testFindsTheFixturesInTheMainRunfilesForARelativeSourcePath() {
        let directory = XCUIApplication.fixtureDirectory(
            sourceFile: "ios/tvmaniacUITests/XCUIApplicationExtensions.swift",
            environment: ["TEST_SRCDIR": "/runfiles"]
        )

        XCTAssertEqual(directory, "/runfiles/_main/core/integration/stubs/src/commonMain/resources")
    }
}
