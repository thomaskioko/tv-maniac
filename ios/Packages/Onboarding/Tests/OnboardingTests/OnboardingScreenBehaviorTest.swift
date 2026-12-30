import Components
import DesignSystem
@testable import OnboardingUI
import SwiftUI
import XCTest

private typealias Screen = OnboardingScreen<OnboardingPreviewTheme>

final class OnboardingScreenBehaviorTest: OnboardingHostTestCase {
    private let labels = OnboardingPreviewSamples.labels
    private let buttonPoint = CGPoint(x: 325, y: 796)

    func test_should_report_each_button_given_a_tap() throws {
        let cases: [(Screen.State, String, Screen.Action)] = [
            (OnboardingPreviewSamples.state(.welcome), labels.next, .getStartedClicked),
            (OnboardingPreviewSamples.state(.welcome), labels.skip, .skipClicked),
            (OnboardingPreviewSamples.state(.theme), labels.back, .backClicked),
            (OnboardingPreviewSamples.state(.notifications), labels.back, .backClicked),
            (OnboardingPreviewSamples.state(.privacy), labels.back, .backClicked),
            (OnboardingPreviewSamples.state(.signIn), labels.back, .backClicked),
            (OnboardingPreviewSamples.state(.theme), "Aqua", .themeSelected(.aqua)),
            (OnboardingPreviewSamples.state(.theme), labels.next, .themeContinueClicked),
            (OnboardingPreviewSamples.state(.notifications), labels.enableNotifications, .enableNotificationsClicked),
            (OnboardingPreviewSamples.state(.notifications), labels.skipNotifications, .skipNotificationsClicked),
            (OnboardingPreviewSamples.state(.notifications), labels.next, .skipNotificationsClicked),
            (OnboardingPreviewSamples.state(.privacy), labels.privacyPolicy, .privacyPolicyClicked),
            (OnboardingPreviewSamples.state(.privacy), labels.next, .privacyContinueClicked),
            (OnboardingPreviewSamples.state(.signIn), "Continue with Trakt", .providerClicked(id: "TRAKT")),
            (OnboardingPreviewSamples.state(.signIn), "Continue with Simkl", .providerClicked(id: "SIMKL")),
            (OnboardingPreviewSamples.state(.signIn), labels.skipSignIn, .skipSignInClicked),
            (OnboardingPreviewSamples.state(.signIn), labels.next, .skipSignInClicked),
        ]

        for (state, label, action) in cases {
            let model = show(state)
            try tap(label)
            XCTAssertEqual(model.actions, [action], "\(label) on \(state.currentPage)")
        }
    }

    func test_should_report_the_new_value_given_a_tap_on_a_switch() {
        let model = show(OnboardingPreviewSamples.state(.privacy, showUsageSharing: true))

        XCTAssertEqual(switches().map(\.isOn), [true, false])
        for toggle in switches() {
            toggle.setOn(!toggle.isOn, animated: false)
            for target in toggle.allTargets {
                for action in toggle.actions(forTarget: target, forControlEvent: .valueChanged) ?? [] {
                    _ = (target as NSObject).perform(Selector(action), with: toggle)
                }
            }
        }
        settle(0.05)

        XCTAssertEqual(model.actions, [.crashReportsToggled(false), .usageSharingToggled(true)])
    }

    func test_should_report_nothing_given_a_sign_in_runs() throws {
        let model = show(OnboardingPreviewSamples.state(.signIn, signingInProviderId: "TRAKT"))

        for label in ["Continue with Trakt", "Continue with Simkl", labels.skipSignIn, labels.next, labels.back] {
            try XCTAssertTrue(node(label).accessibilityTraits.contains(.notEnabled), label)
            try tap(label)
        }

        XCTAssertTrue(model.actions.isEmpty)
    }

    func test_should_report_nothing_given_the_system_asks_for_the_permission() throws {
        let model = show(OnboardingPreviewSamples.state(.notifications, isRequestingPermission: true))

        try tap(labels.enableNotifications)
        try tap(labels.skipNotifications)
        try tap(labels.next)
        try tap(labels.back)

        XCTAssertTrue(model.actions.isEmpty)
    }

    func test_should_block_touch_until_the_slide_ends_given_a_new_page() throws {
        for reduceMotion in [false, true] {
            let model = show(OnboardingPreviewSamples.state(.welcome), reduceMotion: reduceMotion)

            model.state = OnboardingPreviewSamples.state(.theme)
            settle(0.02)
            try tap(labels.next)
            XCTAssertTrue(model.actions.isEmpty, "Reduce Motion is \(reduceMotion).")

            XCTAssertTrue(becomesOpen(labels.next, model, .themeContinueClicked), "Reduce Motion is \(reduceMotion).")
        }
    }

    func test_should_take_no_touch_until_the_slide_ends_given_a_page_that_scrolls() {
        let model = show(OnboardingPreviewSamples.state(.privacy), height: 480)
        XCTAssertTrue(isTouchInScrollView())

        model.state = OnboardingPreviewSamples.state(.theme)
        settle(0.02)
        XCTAssertFalse(isTouchInScrollView())

        XCTAssertTrue(wait { isTouchInScrollView() })
    }

    func test_should_move_the_title_and_the_button_together_given_a_slide() throws {
        show(OnboardingPreviewSamples.state(.theme))
        let distance = try node(labels.next).accessibilityFrame.midX - node(labels.themeTitle).accessibilityFrame.midX
        let model = show(OnboardingPreviewSamples.state(.welcome))

        model.state = OnboardingPreviewSamples.state(.theme)
        settle(0.1)
        let title = try node(labels.themeTitle)
        let button = try node(labels.next)

        let titleBefore = title.accessibilityFrame.midX
        let buttonDuring = button.accessibilityFrame.midX - distance
        let titleAfter = title.accessibilityFrame.midX

        XCTAssertLessThanOrEqual(buttonDuring, titleBefore + 1)
        XCTAssertGreaterThanOrEqual(buttonDuring, titleAfter - 1)
    }

    func test_should_slide_in_from_the_other_side_given_the_page_before() throws {
        let model = show(OnboardingPreviewSamples.state(.theme))
        let center = try node(labels.themeTitle).accessibilityFrame.midX

        model.state = OnboardingPreviewSamples.state(.privacy)
        settle(0.1)
        XCTAssertGreaterThan(try node(labels.privacyTitle).accessibilityFrame.midX, center + 20)
        settle(0.5)

        model.state = OnboardingPreviewSamples.state(.theme)
        settle(0.1)
        XCTAssertLessThan(try node(labels.themeTitle).accessibilityFrame.midX, center - 20)
    }

    func test_should_open_the_last_page_given_an_interrupted_slide() {
        let model = show(OnboardingPreviewSamples.state(.welcome))

        model.state = OnboardingPreviewSamples.state(.theme)
        settle(0.1)
        model.state = OnboardingPreviewSamples.state(.notifications)
        settle(0.1)

        XCTAssertTrue(becomesOpen(labels.skipNotifications, model, .skipNotificationsClicked))
        XCTAssertTrue(nodes(labelled: labels.themeTitle).isEmpty)
    }

    func test_should_open_the_first_page_given_a_quick_back() {
        let model = show(OnboardingPreviewSamples.state(.theme))

        model.state = OnboardingPreviewSamples.state(.notifications)
        settle(0.1)
        model.state = OnboardingPreviewSamples.state(.theme)

        XCTAssertTrue(becomesOpen(labels.next, model, .themeContinueClicked))
        XCTAssertTrue(nodes(labelled: labels.notificationsTitle).isEmpty)
    }

    func test_should_open_the_new_page_given_a_change_with_no_animation() {
        let model = show(OnboardingPreviewSamples.state(.welcome))

        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) { model.state = OnboardingPreviewSamples.state(.theme) }
        settle(0.02)

        XCTAssertTrue(becomesOpen(labels.next, model, .themeContinueClicked))
    }

    func test_should_hide_only_the_leaving_page_from_voice_over_given_a_slide() {
        for reduceMotion in [false, true] {
            let model = show(OnboardingPreviewSamples.state(.welcome), reduceMotion: reduceMotion)

            model.state = OnboardingPreviewSamples.state(.theme)
            settle(0.05)

            XCTAssertTrue(nodes(labelled: labels.headline).isEmpty, "Reduce Motion is \(reduceMotion).")
            XCTAssertFalse(nodes(labelled: labels.themeTitle).isEmpty, "Reduce Motion is \(reduceMotion).")
        }
    }

    func test_should_show_the_message_only_on_the_sign_in_page() {
        let message = OnboardingScreenMessage(id: 1, text: "Sign-in failed.")
        let model = show(OnboardingPreviewSamples.state(.signIn, message: message))
        XCTAssertFalse(nodes(labelled: message.text).isEmpty)

        model.state = OnboardingPreviewSamples.state(.privacy, message: message)
        settle(0.02)

        XCTAssertTrue(nodes(labelled: message.text).isEmpty)
    }

    func test_should_report_the_message_as_shown_given_time_passes() {
        let message = OnboardingScreenMessage(id: 7, text: "Sign-in failed.")
        let model = show(OnboardingPreviewSamples.state(.signIn, message: message))

        XCTAssertTrue(wait { !model.actions.isEmpty })
        XCTAssertEqual(model.actions, [.messageShown(id: 7)])
    }

    func test_should_show_the_page_without_a_step_given_the_page_is_not_in_the_list() throws {
        show(OnboardingPreviewSamples.state(.signIn, pages: [.welcome, .theme]))

        _ = try node(labels.signInTitle)
        XCTAssertTrue(nodes().allSatisfy { $0.accessibilityLabel?.hasPrefix("Step") != true })
    }

    func test_should_read_the_step_once_given_a_page_after_welcome() {
        show(OnboardingPreviewSamples.state(.notifications))

        XCTAssertEqual(nodes(labelled: "Step 2 of 4").count, 1)
    }

    func test_should_select_the_theme_of_the_state() throws {
        show(OnboardingPreviewSamples.state(.theme, selectedTheme: .dark))
        XCTAssertEqual(try selectedThemes(), ["Dark"])

        show(OnboardingPreviewSamples.state(.theme, selectedTheme: .snow))
        XCTAssertEqual(try selectedThemes(), [])
    }

    func test_should_keep_the_title_at_the_same_height_between_welcome_and_sign_in() throws {
        let titles: [(OnboardingScreenPage, String)] = [
            (.theme, labels.themeTitle),
            (.notifications, labels.notificationsTitle),
            (.privacy, labels.privacyTitle),
        ]

        let tops = try titles.map { page, title in
            show(OnboardingPreviewSamples.state(page))
            return try node(title).accessibilityFrame.minY
        }

        for ((page, _), top) in zip(titles, tops) {
            XCTAssertEqual(top, tops[0], accuracy: 0.5, "\(page)")
        }
    }

    func test_should_leave_the_top_half_to_the_posters_on_the_first_and_the_last_page() throws {
        for (page, title) in [(OnboardingScreenPage.welcome, labels.headline), (.signIn, labels.signInTitle)] {
            show(OnboardingPreviewSamples.state(page))

            XCTAssertGreaterThan(try node(title).accessibilityFrame.minY, 874 / 2, "\(page)")
        }
    }

    func test_should_keep_the_next_button_at_the_same_height_on_every_page() throws {
        let bottoms = try OnboardingScreenPage.allCases.map { page in
            show(OnboardingPreviewSamples.state(page))
            return try node(labels.next).accessibilityFrame.maxY
        }

        for (page, bottom) in zip(OnboardingScreenPage.allCases, bottoms) {
            XCTAssertEqual(bottom, bottoms[0], accuracy: 0.5, "\(page)")
        }
    }

    func test_should_show_the_note_below_the_buttons_on_the_notifications_page() throws {
        show(OnboardingPreviewSamples.state(.notifications))

        let enable = try node(labels.enableNotifications).accessibilityFrame
        let skip = try node(labels.skipNotifications).accessibilityFrame
        let note = try node(labels.notificationsFooter).accessibilityFrame

        XCTAssertLessThanOrEqual(enable.maxY, skip.minY)
        XCTAssertLessThanOrEqual(skip.maxY, note.minY + 1)
    }

    func test_should_show_the_privacy_policy_above_the_next_button() throws {
        show(OnboardingPreviewSamples.state(.privacy))

        XCTAssertLessThan(try node(labels.privacyPolicy).accessibilityFrame.maxY, try node(labels.next).accessibilityFrame.minY)
    }

    func test_should_not_scroll_given_the_notifications_page_on_an_iphone_13() {
        show(OnboardingPreviewSamples.state(.notifications), height: 844)

        XCTAssertTrue(scrollViews().isEmpty)
    }

    func test_should_scroll_the_content_above_the_buttons_given_a_small_screen() throws {
        for page in OnboardingScreenPage.allCases {
            show(OnboardingPreviewSamples.state(page))
            XCTAssertTrue(scrollViews().isEmpty, "\(page)")

            show(OnboardingPreviewSamples.state(page), height: 360)
            let scrollView = try XCTUnwrap(scrollViews().first, "\(page)")
            XCTAssertGreaterThan(scrollView.contentSize.height, scrollView.bounds.height, "\(page)")
            XCTAssertLessThan(scrollView.convert(scrollView.bounds, to: nil).maxY, 360 - 64, "\(page)")
        }
    }

    func test_should_keep_the_next_button_on_the_screen_and_scroll_the_rest_given_large_text() throws {
        for (height, room) in [(CGFloat(874), CGFloat(200)), (667, 100)] {
            for page in OnboardingScreenPage.allCases {
                let model = ScreenModel(OnboardingPreviewSamples.state(page))
                host(ScreenHost(model: model).environment(\.dynamicTypeSize, .accessibility5), height: height)

                XCTAssertLessThanOrEqual(try node(labels.next).accessibilityFrame.maxY, height, "\(page)")
                if page == .welcome, scrollViews().isEmpty {
                    XCTAssertGreaterThanOrEqual(try node(labels.appName).accessibilityFrame.minY, 0, "\(height)")
                } else {
                    XCTAssertGreaterThan(try XCTUnwrap(scrollViews().first, "\(page)").bounds.height, room, "\(page) \(height)")
                }
            }
        }
    }

    func test_should_change_the_colours_at_once_given_reduce_motion() throws {
        let model = show(OnboardingPreviewSamples.state(.theme, selectedTheme: .light), reduceMotion: true)

        model.state = OnboardingPreviewSamples.state(.theme, selectedTheme: .dark)
        settle(0.02)
        let first = try color(at: buttonPoint)
        settle(0.4)

        XCTAssertEqual(first, try color(at: buttonPoint))
    }

    func test_should_fade_to_the_new_colours_given_a_new_theme() throws {
        let model = show(OnboardingPreviewSamples.state(.theme, selectedTheme: .light))

        for point in [CGPoint(x: 5, y: 860), buttonPoint] {
            let isFading = try (0 ..< 5).contains { _ in try showsAColourBetweenTwoThemes(at: point, model) }
            XCTAssertTrue(isFading, "Point \(point)")
        }
    }

    @discardableResult
    private func show(_ state: Screen.State, reduceMotion: Bool = false, height: CGFloat = 874) -> ScreenModel {
        let model = ScreenModel(state)
        host(ScreenHost(model: model).environment(\._accessibilityReduceMotion, reduceMotion), height: height)
        return model
    }

    private func becomesOpen(_ label: String, _ model: ScreenModel, _ action: Screen.Action) -> Bool {
        wait {
            _ = nodes(labelled: label).first?.accessibilityActivate()
            settle(0.05)
            return !model.actions.isEmpty
        } && model.actions.allSatisfy { $0 == action }
    }

    private func showsAColourBetweenTwoThemes(at point: CGPoint, _ model: ScreenModel) throws -> Bool {
        let start = try color(at: point)
        let isDark = model.state.selectedTheme == .dark
        model.state = OnboardingPreviewSamples.state(.theme, selectedTheme: isDark ? .light : .dark)

        var frames: [[UInt8]] = []
        let end = Date(timeIntervalSinceNow: 0.6)
        while Date() < end {
            settle(0.01)
            try frames.append(color(at: point))
        }
        XCTAssertNotEqual(start, frames.last)
        return frames.contains { $0 != start && $0 != frames.last }
    }

    private func isTouchInScrollView() -> Bool {
        let touched = touchedView(at: CGPoint(x: 195, y: 300))
        return sequence(first: touched, next: { $0?.superview }).prefix { $0 != nil }.contains { $0 is UIScrollView }
    }

    private func selectedThemes() throws -> [String] {
        nodes()
            .filter { $0.accessibilityTraits.contains(.button) && $0.accessibilityTraits.contains(.selected) }
            .compactMap(\.accessibilityLabel)
    }
}

private final class ScreenModel: ObservableObject {
    @Published var state: Screen.State
    var actions: [Screen.Action] = []

    init(_ state: Screen.State) {
        self.state = state
    }
}

private struct ScreenHost: View {
    @ObservedObject var model: ScreenModel

    var body: some View {
        OnboardingScreen(state: model.state, labels: OnboardingPreviewSamples.labels) { model.actions.append($0) }
            .appTheme(model.state.selectedTheme == .dark ? DarkTheme() : LightTheme())
    }
}
