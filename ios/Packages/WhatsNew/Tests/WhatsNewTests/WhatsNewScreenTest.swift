import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
import WhatsNewUI
import XCTest

class WhatsNewScreenTest: SnapshotTestCase {
    private let highlights: [WhatsNewScreen.Highlight] = [
        .init(id: 0, title: "Meet the cast", subtitle: "Tap a person to see their other shows."),
        .init(id: 1, title: "Episode shortcuts", subtitle: "Hold an episode to see what you can do."),
        .init(id: 2, title: "Home widget", subtitle: "Add the widget to see your next episode."),
        .init(id: 3, title: "Your lists", subtitle: "Open the library to sort your lists."),
    ]

    private let hint = "You can turn this off in Settings > Behavior."

    func test_WhatsNewScreen_OneHighlight() {
        screen(state(highlights: Array(highlights.prefix(1))))
            .assertSnapshot(testName: "WhatsNewScreen_OneHighlight")
    }

    func test_WhatsNewScreen_OneHighlightWithHint() {
        screen(state(highlights: Array(highlights.prefix(1)), settingsHint: hint))
            .assertSnapshot(testName: "WhatsNewScreen_OneHighlightWithHint")
    }

    func test_WhatsNewScreen_FourHighlights() {
        screen(state(highlights: highlights))
            .assertSnapshot(testName: "WhatsNewScreen_FourHighlights")
    }

    func test_WhatsNewScreen_FourHighlightsWithHint() {
        screen(state(highlights: highlights, settingsHint: hint))
            .assertSnapshot(testName: "WhatsNewScreen_FourHighlightsWithHint")
    }

    func test_WhatsNewScreen_German() {
        screen(germanState())
            .assertSnapshot(testName: "WhatsNewScreen_German")
    }

    func test_WhatsNewScreen_GermanAccessibilitySize() {
        screen(germanState())
            .environment(\.dynamicTypeSize, .accessibility5)
            .assertSnapshot(testName: "WhatsNewScreen_GermanAccessibilitySize")
    }

    func test_WhatsNewScreen_AccessibilitySizeWithHint() {
        screen(state(highlights: [.init(id: 0, title: "Cast", subtitle: "Tap a name.")], settingsHint: hint))
            .environment(\.dynamicTypeSize, .accessibility5)
            .assertSnapshot(testName: "WhatsNewScreen_AccessibilitySizeWithHint")
    }

    func test_WhatsNewScreen_iPad() {
        screen(state(highlights: highlights, settingsHint: hint))
            .assertSnapshot(layout: .fixed(width: 834, height: 1194), testName: "WhatsNewScreen_iPad")
    }

    private func germanState() -> WhatsNewScreen.State {
        WhatsNewScreen.State(
            title: "Neuigkeiten",
            version: "Version 0.2.0",
            highlights: highlights,
            continueLabel: "Weiter",
            settingsHint: "Du kannst das unter Einstellungen > Verhalten ausschalten.",
            closeLabel: "Schließen"
        )
    }

    private func state(highlights: [WhatsNewScreen.Highlight], settingsHint: String = "") -> WhatsNewScreen.State {
        WhatsNewScreen.State(
            title: "What's New",
            version: "Version 0.2.0",
            highlights: highlights,
            continueLabel: "Continue",
            settingsHint: settingsHint,
            closeLabel: "Dismiss"
        )
    }

    private func screen(_ state: WhatsNewScreen.State) -> some View {
        WhatsNewScreen(state: state)
            .appPreview()
    }
}
