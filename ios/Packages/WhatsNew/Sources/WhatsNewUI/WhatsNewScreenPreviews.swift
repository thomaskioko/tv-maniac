import Components
import DesignSystem
import SwiftUI

private let previewHighlights: [WhatsNewScreen.Highlight] = [
    .init(id: 0, title: "Meet the cast", subtitle: "Tap a person to see their other shows."),
    .init(id: 1, title: "Episode shortcuts", subtitle: "Hold an episode to see what you can do."),
    .init(id: 2, title: "Home widget", subtitle: "Add the widget to see your next episode."),
    .init(id: 3, title: "Your lists", subtitle: "Open the library to sort your lists."),
]

private let previewHint = "You can turn this off in Settings > Behavior."

private func previewScreen(highlightCount: Int, settingsHint: String = "") -> some View {
    WhatsNewScreen(
        state: WhatsNewScreen.State(
            title: "What's New",
            version: "Version 0.2.0",
            highlights: Array(previewHighlights.prefix(highlightCount)),
            continueLabel: "Continue",
            settingsHint: settingsHint,
            closeLabel: "Dismiss"
        )
    )
    .appPreview()
}

#Preview("One highlight") {
    previewScreen(highlightCount: 1)
}

#Preview("One highlight with hint") {
    previewScreen(highlightCount: 1, settingsHint: previewHint)
}

#Preview("Four highlights") {
    previewScreen(highlightCount: 4)
}

#Preview("Four highlights with hint") {
    previewScreen(highlightCount: 4, settingsHint: previewHint)
}
