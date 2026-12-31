import DesignSystem
import SwiftUI

private let previewState = ChangeLogScreen.State(
    title: "Change log",
    backLabel: "Back",
    releases: [
        .init(id: 0, version: "0.2.0", date: "Dec 30, 2026", latestLabel: "Latest", changes: [
            .init(id: 0, kind: .new, kindLabel: "New", title: "Meet the cast", subtitle: "Tap a person to see their other shows."),
            .init(
                id: 1,
                kind: .fixed,
                kindLabel: "Fixed",
                title: "Home widget",
                subtitle: "The widget shows your next episode again."
            ),
        ]),
        .init(id: 1, version: "0.1.2", date: "Nov 14, 2026", changes: [
            .init(
                id: 0,
                kind: .improved,
                kindLabel: "Improved",
                title: "Faster lists",
                subtitle: "Your lists open sooner and keep their place."
            ),
        ]),
    ]
)

#Preview("Two versions") {
    NavigationStack {
        ChangeLogScreen(state: previewState)
    }
    .appPreview()
}
