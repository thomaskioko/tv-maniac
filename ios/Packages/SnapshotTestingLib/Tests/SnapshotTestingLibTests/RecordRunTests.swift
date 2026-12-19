@testable import SnapshotTestingLib
import XCTest

final class RecordRunTests: XCTestCase {
    func testShouldRecordGivenTheRecordVariableIsAll() {
        XCTAssertTrue(isRecordRun(environment: ["SNAPSHOT_TESTING_RECORD": "all"]))
    }

    func testShouldNotRecordGivenNoRecordVariable() {
        XCTAssertFalse(isRecordRun(environment: [:]))
    }

    func testShouldNotRecordGivenTheRecordVariableIsNever() {
        XCTAssertFalse(isRecordRun(environment: ["SNAPSHOT_TESTING_RECORD": "never"]))
    }

    func testShouldNotRecordGivenTheRecordVariableIsMissing() {
        XCTAssertFalse(isRecordRun(environment: ["SNAPSHOT_TESTING_RECORD": "missing"]))
    }
}
