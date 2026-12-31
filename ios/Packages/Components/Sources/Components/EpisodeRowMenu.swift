import DesignSystem
import SwiftUI

public struct EpisodeRowMenuItem: Identifiable {
    public let id: String
    public let label: String
    public let isDestructive: Bool
    public let startsGroup: Bool
    public let testTag: String?
    public let action: () -> Void

    public init(
        id: String,
        label: String,
        isDestructive: Bool = false,
        startsGroup: Bool = false,
        testTag: String? = nil,
        action: @escaping () -> Void = {}
    ) {
        self.id = id
        self.label = label
        self.isDestructive = isDestructive
        self.startsGroup = startsGroup
        self.testTag = testTag
        self.action = action
    }
}

public extension View {
    func episodeRowMenu(_ items: [EpisodeRowMenuItem], @ViewBuilder preview: () -> some View) -> some View {
        modifier(EpisodeRowMenu(items: items, preview: preview()))
    }

    func episodeRowMenuWidth() -> some View {
        modifier(EpisodeRowMenuWidth())
    }
}

private extension EnvironmentValues {
    @Entry var episodeRowMenuWidth: CGFloat?
}

private struct EpisodeRowMenuWidth: ViewModifier {
    @State private var width: CGFloat?

    func body(content: Content) -> some View {
        content
            .onGeometryChange(for: CGFloat.self, of: \.size.width) { width = $0 }
            .environment(\.episodeRowMenuWidth, width)
    }
}

private struct EpisodeRowMenu<Preview: View>: ViewModifier {
    @Environment(\.appTheme) private var theme
    @Environment(\.blurImage) private var blurImage
    @Environment(\.episodeRowMenuWidth) private var width

    let items: [EpisodeRowMenuItem]
    let preview: Preview

    func body(content: Content) -> some View {
        if items.isEmpty {
            content
        } else {
            content.contextMenu {
                EpisodeRowMenuButtons(items: items)
            } preview: {
                EpisodeRowMenuPreview(theme: theme, blurImage: blurImage, width: width, content: preview)
            }
        }
    }
}

struct EpisodeRowMenuButtons: View {
    let items: [EpisodeRowMenuItem]

    var body: some View {
        ForEach(Array(items.groups.enumerated()), id: \.offset) { index, group in
            if index > 0 {
                Divider()
            }
            ForEach(group) { item in
                Button(item.label, role: item.isDestructive ? .destructive : nil, action: item.action)
                    .testTag(item.testTag)
            }
        }
    }
}

struct EpisodeRowMenuPreview<Content: View>: View {
    let theme: TvManiacTheme
    let blurImage: Bool
    let width: CGFloat?
    let content: Content

    var body: some View {
        content
            .frame(width: width)
            .environment(\.appTheme, theme)
            .blurImage(blurImage)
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
