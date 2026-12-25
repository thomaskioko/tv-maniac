import DesignSystem
import SwiftUI

public struct EpisodeRowMenuItem: Identifiable {
    public let id: String
    public let label: String
    public let isDestructive: Bool
    public let startsGroup: Bool
    public let action: () -> Void

    public init(
        id: String,
        label: String,
        isDestructive: Bool = false,
        startsGroup: Bool = false,
        action: @escaping () -> Void = {}
    ) {
        self.id = id
        self.label = label
        self.isDestructive = isDestructive
        self.startsGroup = startsGroup
        self.action = action
    }
}

public extension View {
    func episodeRowMenu(_ items: [EpisodeRowMenuItem], @ViewBuilder preview: () -> some View) -> some View {
        modifier(EpisodeRowMenu(items: items, preview: preview()))
    }
}

private struct EpisodeRowMenu<Preview: View>: ViewModifier {
    @Environment(\.appTheme) private var theme

    let items: [EpisodeRowMenuItem]
    let preview: Preview

    func body(content: Content) -> some View {
        if items.isEmpty {
            content
        } else {
            content.contextMenu {
                ForEach(Array(items.groups.enumerated()), id: \.offset) { _, group in
                    Section {
                        ForEach(group) { item in
                            Button(item.label, role: item.isDestructive ? .destructive : nil, action: item.action)
                        }
                    }
                }
            } preview: {
                preview.environment(\.appTheme, theme)
            }
        }
    }
}

extension [EpisodeRowMenuItem] {
    var groups: [[EpisodeRowMenuItem]] {
        reduce(into: []) { groups, item in
            if item.startsGroup || groups.isEmpty {
                groups.append([item])
            } else {
                groups[groups.count - 1].append(item)
            }
        }
    }
}

#Preview {
    let items = [
        EpisodeRowMenuItem(id: "MarkWatched", label: "Mark watched"),
        EpisodeRowMenuItem(id: "MarkSeason", label: "Mark season watched"),
        EpisodeRowMenuItem(id: "OpenShow", label: "Open show", startsGroup: true),
        EpisodeRowMenuItem(id: "StopTracking", label: "Stop Tracking", isDestructive: true, startsGroup: true),
    ]
    let row = Text("Hold this row")
        .frame(maxWidth: .infinity)
        .padding(TvManiacSpacingScheme.default.large)

    return row
        .contentShape(Rectangle())
        .episodeRowMenu(items) { row }
        .appPreview()
}
