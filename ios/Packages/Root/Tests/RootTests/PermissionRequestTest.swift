import RootUI
import SwiftUI
import XCTest

@MainActor
final class PermissionRequestTest: XCTestCase {
    func test_should_ask_once_given_the_request_is_there_at_the_first_draw() {
        let model = PermissionModel(isRequested: true)
        let window = show(PermissionHost(model: model))
        defer { window.isHidden = true }

        run(seconds: 0.2)

        XCTAssertEqual(model.requestCount, 1)
    }

    func test_should_ask_nothing_given_no_request() {
        let model = PermissionModel()
        let window = show(PermissionHost(model: model))
        defer { window.isHidden = true }

        run(seconds: 0.2)

        XCTAssertEqual(model.requestCount, 0)
    }

    func test_should_wait_for_the_rationale_to_close_given_it_shows() {
        let model = PermissionModel(isRequested: true, isRationaleShown: true)
        let window = show(PermissionHost(model: model))
        defer { window.isHidden = true }
        run(seconds: 0.2)
        XCTAssertEqual(model.requestCount, 0)

        model.isRationaleShown = false
        run(seconds: 0.2)

        XCTAssertEqual(model.requestCount, 1)
    }

    func test_should_not_ask_again_given_the_rationale_changes_during_a_request() {
        let model = PermissionModel()
        let window = show(PermissionHost(model: model))
        defer { window.isHidden = true }
        run(seconds: 0.2)
        model.isRequested = true
        run(seconds: 0.2)

        model.isRationaleShown = true
        run(seconds: 0.2)
        model.isRationaleShown = false
        run(seconds: 0.2)

        XCTAssertEqual(model.requestCount, 1)
    }

    func test_should_ask_again_given_a_second_request() {
        let model = PermissionModel(isRequested: true)
        let window = show(PermissionHost(model: model))
        defer { window.isHidden = true }
        run(seconds: 0.2)

        model.isRequested = false
        run(seconds: 0.2)
        model.isRequested = true
        run(seconds: 0.2)

        XCTAssertEqual(model.requestCount, 2)
    }
}

private final class PermissionModel: ObservableObject {
    @Published var isRequested: Bool
    @Published var isRationaleShown: Bool
    var requestCount = 0

    init(isRequested: Bool = false, isRationaleShown: Bool = false) {
        self.isRequested = isRequested
        self.isRationaleShown = isRationaleShown
    }
}

private struct PermissionHost: View {
    @ObservedObject var model: PermissionModel

    var body: some View {
        Color.clear.requestPermission(
            isRequested: model.isRequested,
            isRationaleShown: model.isRationaleShown,
            onRequest: { model.requestCount += 1 }
        )
    }
}
