import Components
import DesignSystem
@testable import OnboardingUI
import SwiftUI
import XCTest

final class PosterWallBehaviorTest: OnboardingHostTestCase {
    private let labels = OnboardingPreviewSamples.labels
    private let wallPoints = [CGPoint(x: 20, y: 70), CGPoint(x: 115, y: 70), CGPoint(x: 231, y: 70), CGPoint(x: 347, y: 70)]

    func test_should_show_the_posters_only_on_welcome_and_sign_in() throws {
        let plain = colors(of: PageModel(.welcome))
        let model = try PageModel(.welcome, posterUrls: SamplePosters.urls())
        show(model)
        XCTAssertTrue(wait { zip(plain, wallColors()).allSatisfy { $0 != $1 } })

        model.page = .theme
        settle(1)

        XCTAssertEqual(wallColors(), plain)

        model.page = .signIn
        XCTAssertTrue(wait { zip(plain, wallColors()).allSatisfy { $0 != $1 } })
    }

    func test_should_draw_nothing_given_no_posters() {
        host(ZStack { Color.black; PosterWall(posterUrls: []) }.ignoresSafeArea())

        XCTAssertEqual(Set(wallColors()), [[0, 0, 0, 255]])
    }

    func test_should_move_the_posters_only_given_motion_is_allowed() throws {
        for reduceMotion in [false, true] {
            try show(PageModel(.welcome, posterUrls: SamplePosters.urls()), reduceMotion: reduceMotion)
            settle(1)

            let before = wallColors()
            settle(1)

            XCTAssertEqual(zip(before, wallColors()).allSatisfy(==), reduceMotion, "Reduce Motion is \(reduceMotion).")
        }
    }

    func test_should_keep_each_poster_in_place_given_the_list_grows() throws {
        let urls = try SamplePosters.urls(count: 40)
        let model = PageModel(.welcome, posterUrls: Array(urls.prefix(20)))
        show(model)
        settle(1)
        let before = wallColors()

        model.posterUrls = urls
        settle(0.3)

        let changed = zip(before, wallColors()).filter { old, new in
            zip(old, new).contains { abs(Int($0) - Int($1)) >= 16 }
        }
        XCTAssertLessThanOrEqual(changed.count, 1, "Only a gap may reach one of the points: \(changed)")
    }

    func test_should_add_nothing_for_voice_over_given_posters() throws {
        show(PageModel(.welcome))
        let plain = nodes().count

        try show(PageModel(.welcome, posterUrls: SamplePosters.urls()))
        settle(0.5)

        XCTAssertEqual(nodes().count, plain)
    }

    func test_should_leave_the_touch_to_the_view_below_given_posters() throws {
        let urls = try SamplePosters.urls()
        host(
            ZStack {
                ScrollView { Color.red.frame(height: 2000) }
                PosterWall(posterUrls: urls)
            }
        )
        settle(0.5)

        for point in wallPoints {
            let touched = sequence(first: touchedView(at: point), next: { $0?.superview }).prefix { $0 != nil }
            XCTAssertTrue(touched.contains { $0 is UIScrollView }, "\(point)")
        }
    }

    func test_should_keep_the_text_and_the_button_at_the_same_height_given_posters() throws {
        let places = try [[], SamplePosters.urls()].map { urls in
            show(PageModel(.welcome, posterUrls: urls))
            return try [labels.appName, labels.headline, labels.getStarted].map { try node($0).accessibilityFrame }
        }

        XCTAssertEqual(places[0], places[1])
    }

    private func show(_ model: PageModel, reduceMotion: Bool = false) {
        host(PageHost(model: model).environment(\._accessibilityReduceMotion, reduceMotion))
    }

    private func colors(of model: PageModel) -> [[UInt8]] {
        show(model)
        return wallColors()
    }

    private func wallColors() -> [[UInt8]] {
        wallPoints.compactMap { try? color(at: $0) }
    }
}

private final class PageModel: ObservableObject {
    @Published var page: OnboardingScreenPage
    @Published var posterUrls: [String]

    init(_ page: OnboardingScreenPage, posterUrls: [String] = []) {
        self.page = page
        self.posterUrls = posterUrls
    }
}

private struct PageHost: View {
    @ObservedObject var model: PageModel

    var body: some View {
        OnboardingScreen(
            state: OnboardingPreviewSamples.state(model.page, posterUrls: model.posterUrls),
            labels: OnboardingPreviewSamples.labels,
            onAction: { _ in }
        )
        .appTheme(LightTheme())
    }
}
