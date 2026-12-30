import RootUI
import SwiftUI
import XCTest

@MainActor
final class SplashViewTest: XCTestCase {
    func test_should_show_the_content_after_the_logo_given_the_launch_check_ended_first() {
        let model = SplashModel(isFetching: false)
        let window = show(SplashHost(model: model))
        defer { window.isHidden = true }

        run(seconds: 0.3)
        XCTAssertFalse(model.isContentShown)

        XCTAssertTrue(waitForContent(model))
    }

    func test_should_wait_for_the_launch_check_given_the_logo_time_ended_first() {
        let model = SplashModel(isFetching: true)
        let window = show(SplashHost(model: model))
        defer { window.isHidden = true }

        run(seconds: 1)
        XCTAssertFalse(model.isContentShown)

        model.isFetching = false
        XCTAssertTrue(waitForContent(model))
    }

    func test_should_wait_for_the_logo_given_the_launch_check_ends_while_the_logo_shows() {
        let model = SplashModel(isFetching: true)
        let window = show(SplashHost(model: model))
        defer { window.isHidden = true }

        run(seconds: 0.2)
        model.isFetching = false
        run(seconds: 0.1)
        XCTAssertFalse(model.isContentShown)

        XCTAssertTrue(waitForContent(model))
    }

    private func waitForContent(_ model: SplashModel) -> Bool {
        let end = Date(timeIntervalSinceNow: 5)
        while !model.isContentShown, Date() < end {
            run(seconds: 0.02)
        }
        return model.isContentShown
    }
}

private final class SplashModel: ObservableObject {
    @Published var isFetching: Bool
    var isContentShown = false

    init(isFetching: Bool) {
        self.isFetching = isFetching
    }
}

private struct SplashHost: View {
    @ObservedObject var model: SplashModel

    var body: some View {
        SplashView(isFetching: model.isFetching) {
            Color.clear.onAppear { model.isContentShown = true }
        }
    }
}
