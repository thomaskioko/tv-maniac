import Components
import DesignSystem
@testable import OnboardingUI
import SnapshotTestingLib
import SwiftUI
import XCTest

class OnboardingScreenSnapshotTest: SnapshotTestCase {
    func test_Welcome() {
        assertScreen(OnboardingPreviewSamples.state(.welcome), testName: "test_Welcome")
    }

    func test_Welcome_Posters() throws {
        try assertScreen(
            OnboardingPreviewSamples.state(.welcome, posterUrls: SamplePosters.urls()),
            settles: true,
            testName: "test_Welcome_Posters"
        )
    }

    func test_SignIn_Posters() throws {
        try assertScreen(
            OnboardingPreviewSamples.state(.signIn, posterUrls: SamplePosters.urls()),
            settles: true,
            testName: "test_SignIn_Posters"
        )
    }

    func test_Theme() {
        assertScreen(OnboardingPreviewSamples.state(.theme, selectedTheme: .dark), testName: "test_Theme")
    }

    func test_Theme_Locked() {
        assertScreen(OnboardingPreviewSamples.state(.theme, themes: [.system, .light, .dark]), testName: "test_Theme_Locked")
    }

    func test_Theme_NotInTheList() {
        assertScreen(OnboardingPreviewSamples.state(.theme, selectedTheme: .snow), testName: "test_Theme_NotInTheList")
    }

    func test_Notifications() {
        assertScreen(OnboardingPreviewSamples.state(.notifications), testName: "test_Notifications")
    }

    func test_Notifications_Requesting() {
        assertScreen(
            OnboardingPreviewSamples.state(.notifications, isRequestingPermission: true),
            testName: "test_Notifications_Requesting"
        )
    }

    func test_CrashReports() {
        assertScreen(OnboardingPreviewSamples.state(.privacy), testName: "test_CrashReports")
    }

    func test_CrashReports_AppUsage() {
        assertScreen(OnboardingPreviewSamples.state(.privacy, showUsageSharing: true), testName: "test_CrashReports_AppUsage")
    }

    func test_SignIn() {
        assertScreen(OnboardingPreviewSamples.state(.signIn), testName: "test_SignIn")
    }

    func test_SignIn_TraktOnly() {
        assertScreen(
            OnboardingPreviewSamples.state(.signIn, providers: [OnboardingPreviewSamples.providers[0]]),
            testName: "test_SignIn_TraktOnly"
        )
    }

    func test_SignIn_SigningIn() {
        assertScreen(OnboardingPreviewSamples.state(.signIn, signingInProviderId: "TRAKT"), testName: "test_SignIn_SigningIn")
    }

    func test_SignIn_Error() {
        assertScreen(
            OnboardingPreviewSamples.state(
                .signIn,
                message: OnboardingScreenMessage(id: 1, text: "Sign-in failed. Please try again.")
            ),
            testName: "test_SignIn_Error"
        )
    }

    private func assertScreen(
        _ state: OnboardingScreen<OnboardingPreviewTheme>.State,
        settles: Bool = false,
        file: StaticString = #file,
        line: UInt = #line,
        testName: String
    ) {
        OnboardingScreen(state: state, labels: OnboardingPreviewSamples.labels, onAction: { _ in })
            .appPreview()
            .environment(\._accessibilityReduceMotion, true)
            .assertSnapshot(layout: .defaultDevice, settleSystemSearch: settles, file: file, line: line, testName: testName)
    }
}
