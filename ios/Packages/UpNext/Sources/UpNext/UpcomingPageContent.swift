import Components
import DesignSystem
import SwiftUI

public struct SwiftUpcomingGroup: Identifiable, Equatable {
    public var id: String {
        title
    }

    public let title: String
    public let shows: [SwiftUpcomingShow]

    public init(title: String, shows: [SwiftUpcomingShow]) {
        self.title = title
        self.shows = shows
    }
}

public struct SwiftUpcomingShow: Identifiable, Equatable {
    public var id: Int64 {
        showId
    }

    public let showId: Int64
    public let showName: String
    public let posterUrl: String?
    public let episodeText: String
    public let daysNumber: String?
    public let daysText: String
    public let contentDescription: String

    public init(
        showId: Int64,
        showName: String,
        posterUrl: String?,
        episodeText: String,
        daysNumber: String?,
        daysText: String,
        contentDescription: String
    ) {
        self.showId = showId
        self.showName = showName
        self.posterUrl = posterUrl
        self.episodeText = episodeText
        self.daysNumber = daysNumber
        self.daysText = daysText
        self.contentDescription = contentDescription
    }
}

public struct UpcomingPageContent: View {
    @Environment(\.appTheme) private var theme

    private let groups: [SwiftUpcomingGroup]
    private let isLoading: Bool
    private let emptyText: String
    private let listTag: String?
    private let emptyStateTag: String?
    private let groupTag: (String) -> String?
    private let showTag: (Int64) -> String?
    private let onShowClick: (Int64) -> Void

    public init(
        groups: [SwiftUpcomingGroup],
        isLoading: Bool,
        emptyText: String,
        listTag: String? = nil,
        emptyStateTag: String? = nil,
        groupTag: @escaping (String) -> String? = { _ in nil },
        showTag: @escaping (Int64) -> String? = { _ in nil },
        onShowClick: @escaping (Int64) -> Void
    ) {
        self.groups = groups
        self.isLoading = isLoading
        self.emptyText = emptyText
        self.listTag = listTag
        self.emptyStateTag = emptyStateTag
        self.groupTag = groupTag
        self.showTag = showTag
        self.onShowClick = onShowClick
    }

    public var body: some View {
        if isLoading {
            CenteredFullScreenView {
                LoadingIndicatorView()
            }
        } else if groups.isEmpty {
            ScrollView {
                EmptyStateView(systemName: "calendar", title: emptyText)
                    .containerRelativeFrame(.vertical)
            }
            .testTag(emptyStateTag)
        } else {
            list
        }
    }

    private var list: some View {
        ScrollView(showsIndicators: false) {
            LazyVStack(spacing: theme.spacing.small) {
                ForEach(groups) { group in
                    ChevronTitle(title: group.title)
                        .accessibilityElement(children: .combine)
                        .accessibilityAddTraits(.isHeader)
                        .testTag(groupTag(group.title))
                        .padding(.top, theme.spacing.small)

                    ForEach(group.shows) { show in
                        Button { onShowClick(show.showId) } label: {
                            UpcomingShowRow(show: show)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(show.contentDescription)
                        .testTag(showTag(show.showId))
                        .padding(.horizontal, theme.spacing.xSmall)
                    }
                }
            }
            .padding(.bottom, theme.spacing.medium)
        }
        .testTag(listTag)
    }
}

private struct UpcomingShowRow: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    let show: SwiftUpcomingShow

    var body: some View {
        HStack(spacing: theme.spacing.medium) {
            PosterItemView(
                title: nil,
                posterUrl: show.posterUrl,
                posterWidth: 60,
                aspectRatio: ImageType.poster.aspect
            )

            if dynamicTypeSize.isAccessibilitySize {
                VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                    texts
                    daysLeft
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            } else {
                texts
                    .frame(maxWidth: .infinity, alignment: .leading)
                daysLeft
                    .frame(minWidth: 48)
            }
        }
        .padding(.vertical, theme.spacing.xSmall)
        .padding(.horizontal, theme.spacing.small)
        .background(.appSurface, in: RoundedRectangle(cornerRadius: theme.shapes.medium))
        .contentShape(Rectangle())
    }

    private var texts: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            Text(show.showName)
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(.appOnSurface)
                .lineLimit(dynamicTypeSize.isAccessibilitySize ? nil : 2)
            Text(show.episodeText)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(.appOnSurfaceVariant)
        }
        .multilineTextAlignment(.leading)
    }

    private var daysLeft: some View {
        VStack(alignment: dynamicTypeSize.isAccessibilitySize ? .leading : .center, spacing: 0) {
            if let daysNumber = show.daysNumber {
                Text(daysNumber)
                    .textStyle(theme.typography.headlineSmall)
                    .foregroundStyle(.appOnSurface)
            }
            Text(show.daysText)
                .textStyle(theme.typography.labelMedium)
                .foregroundStyle(show.daysNumber == nil ? theme.colors.secondary : theme.colors.onSurfaceVariant)
        }
    }
}

#Preview {
    UpcomingPageContent(
        groups: [
            .init(
                title: "This Week",
                shows: [
                    .init(
                        showId: 1,
                        showName: "Severance",
                        posterUrl: nil,
                        episodeText: "S03E01 · Sat, Jan 2 · 21:00",
                        daysNumber: nil,
                        daysText: "Today",
                        contentDescription: "Severance"
                    ),
                ]
            ),
        ],
        isLoading: false,
        emptyText: "No upcoming episodes",
        onShowClick: { _ in }
    )
    .appPreview()
}
