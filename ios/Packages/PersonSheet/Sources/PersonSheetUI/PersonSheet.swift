import Components
import DesignSystem
import SwiftUI

public struct PersonSheet: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.widthSizeClass) private var widthSizeClass

    private let state: State
    private let tags: Tags
    @Binding private var toast: Toast?
    private let onDismiss: () -> Void
    private let onShowClicked: (Int64) -> Void

    public init(
        state: State,
        tags: Tags = Tags(),
        toast: Binding<Toast?> = .constant(nil),
        onDismiss: @escaping () -> Void = {},
        onShowClicked: @escaping (Int64) -> Void = { _ in }
    ) {
        self.state = state
        self.tags = tags
        _toast = toast
        self.onDismiss = onDismiss
        self.onShowClicked = onShowClicked
    }

    public var body: some View {
        GeometryReader { proxy in
            if state.name.isEmpty {
                ZStack(alignment: .topTrailing) {
                    placeholder
                    closeButton
                }
            } else {
                content(size: proxy.size)
            }
        }
        .background(theme.colors.background)
        .screenTag(tags.sheet)
        .overlay {
            Color.clear
                .toastView(toast: $toast)
                .padding(.top, theme.spacing.xxxLarge)
        }
    }

    @ViewBuilder
    private var placeholder: some View {
        if state.isLoading {
            LoadingIndicatorView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        } else {
            Color.clear
        }
    }

    private var closeButton: some View {
        CircularButton(iconName: "xmark", width: theme.spacing.xxLarge, height: theme.spacing.xxLarge, action: onDismiss)
            .accessibilityLabel(state.closeLabel)
            .testTag(tags.closeButton)
            .padding(theme.spacing.small)
    }

    private func content(size: CGSize) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                photo(
                    width: size.width,
                    height: min(size.width / ImageType.cast.aspect, size.height * DimensionConstants.photoHeightFraction)
                )

                details
                    .padding(.horizontal, theme.spacing.medium)

                if !state.otherShows.isEmpty {
                    otherShows(cardTextWidth: size.width - theme.spacing.medium * 2)
                }
            }
            .padding(.bottom, theme.spacing.large)
        }
    }

    private func photo(width: CGFloat, height: CGFloat) -> some View {
        LazyResizableImage(
            url: state.profileUrl,
            imageType: .profile,
            size: CGSize(width: width, height: height),
            placeholderIcon: "person"
        )
        .scaledToFill()
        .frame(width: width, height: height, alignment: Alignment(horizontal: .center, vertical: .faceCrop))
        .clipped()
        .allowsHitTesting(false)
        .accessibilityHidden(true)
        .overlay(alignment: .topTrailing) { closeButton }
    }

    private var details: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
            Text(state.name)
                .textStyle(theme.typography.headlineSmall)
                .foregroundStyle(theme.colors.onSurface)
                .accessibilityAddTraits(.isHeader)
                .testTag(tags.name)

            let roleLine = [state.roleInShow, state.episodesInShow].compactMap { $0 }.filter { !$0.isEmpty }
            if !roleLine.isEmpty {
                metadataText(roleLine, accent: theme.colors.accent)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(theme.colors.onSurfaceVariant)
            }

            if let bornLine = state.bornLine {
                Text(bornLine)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(theme.colors.onSurfaceVariant)
            }

            OverviewBoxView(
                overview: state.biography,
                showMoreLabel: state.showMoreLabel,
                showLessLabel: state.showLessLabel,
                lineLimit: DimensionConstants.biographyLines
            )
            .testTag(tags.biography)
        }
    }

    @ViewBuilder
    private func otherShows(cardTextWidth: CGFloat) -> some View {
        Text(state.otherShowsTitle)
            .textStyle(theme.typography.titleMedium)
            .foregroundStyle(theme.colors.onSurface)
            .accessibilityAddTraits(.isHeader)
            .padding(.horizontal, theme.spacing.medium)
            .padding(.top, theme.spacing.small)

        ScrollView(.horizontal, showsIndicators: false) {
            showRow(cardTextWidth: cardTextWidth)
                .padding(.horizontal, theme.spacing.medium)
        }
        .screenTag(tags.otherShows)
    }

    @ViewBuilder
    private func showRow(cardTextWidth: CGFloat) -> some View {
        let cards = ForEach(state.otherShows) { show in
            showCard(show, textWidth: cardTextWidth)
        }

        if dynamicTypeSize.isAccessibilitySize {
            HStack(alignment: .top, spacing: theme.spacing.xSmall) { cards }
        } else {
            LazyHStack(alignment: .top, spacing: theme.spacing.xSmall) { cards }
        }
    }

    private func showCard(_ show: Show, textWidth: CGFloat) -> some View {
        let posterWidth = ImageType.poster.width(widthSizeClass)

        return Button(action: { onShowClicked(show.id) }) {
            VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
                PosterItemView(
                    title: nil,
                    posterUrl: show.posterUrl,
                    posterWidth: posterWidth,
                    aspectRatio: ImageType.poster.aspect
                )
                .accessibilityHidden(true)

                if dynamicTypeSize.isAccessibilitySize {
                    showText(title: show.title, role: show.role ?? "", reservesSpace: false)
                        .frame(width: textWidth, alignment: .leading)
                } else {
                    ZStack(alignment: .topLeading) {
                        showText(title: " ", role: " ", reservesSpace: true)
                            .hidden()
                        showText(title: show.title, role: show.role ?? "", reservesSpace: false)
                    }
                    .frame(width: posterWidth, alignment: .leading)
                }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .testTag(tags.show(show.id))
    }

    private func showText(title: String, role: String, reservesSpace: Bool) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(title)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(theme.colors.onSurface)
                .lineLimit(dynamicTypeSize.isAccessibilitySize ? Int.max : 2, reservesSpace: reservesSpace)

            if !role.isEmpty {
                Text(role)
                    .textStyle(theme.typography.bodySmall)
                    .foregroundStyle(theme.colors.onSurfaceVariant)
                    .lineLimit(dynamicTypeSize.isAccessibilitySize ? Int.max : 2, reservesSpace: reservesSpace)
            }
        }
        .multilineTextAlignment(.leading)
    }
}

private enum DimensionConstants {
    static let photoHeightFraction: CGFloat = 0.65
    static let biographyLines = 6
    static let cropAboveFraction: CGFloat = 0.25
}

private extension VerticalAlignment {
    enum FaceCrop: AlignmentID {
        static func defaultValue(in dimensions: ViewDimensions) -> CGFloat {
            dimensions.height * DimensionConstants.cropAboveFraction
        }
    }

    static let faceCrop = VerticalAlignment(FaceCrop.self)
}

public extension PersonSheet {
    struct Show: Identifiable, Equatable {
        public let id: Int64
        public let title: String
        public let posterUrl: String?
        public let role: String?

        public init(id: Int64, title: String, posterUrl: String?, role: String?) {
            self.id = id
            self.title = title
            self.posterUrl = posterUrl
            self.role = role
        }
    }

    struct State: Equatable {
        public let name: String
        public let profileUrl: String?
        public let roleInShow: String?
        public let episodesInShow: String?
        public let bornLine: String?
        public let biography: String?
        public let otherShows: [Show]
        public let otherShowsTitle: String
        public let closeLabel: String
        public let showMoreLabel: String
        public let showLessLabel: String
        public let isLoading: Bool

        public init(
            name: String = "",
            profileUrl: String? = nil,
            roleInShow: String? = nil,
            episodesInShow: String? = nil,
            bornLine: String? = nil,
            biography: String? = nil,
            otherShows: [Show] = [],
            otherShowsTitle: String = "",
            closeLabel: String,
            showMoreLabel: String = "",
            showLessLabel: String = "",
            isLoading: Bool
        ) {
            self.name = name
            self.profileUrl = profileUrl
            self.roleInShow = roleInShow
            self.episodesInShow = episodesInShow
            self.bornLine = bornLine
            self.biography = biography
            self.otherShows = otherShows
            self.otherShowsTitle = otherShowsTitle
            self.closeLabel = closeLabel
            self.showMoreLabel = showMoreLabel
            self.showLessLabel = showLessLabel
            self.isLoading = isLoading
        }
    }

    struct Tags {
        public let sheet: String?
        public let closeButton: String?
        public let name: String?
        public let biography: String?
        public let otherShows: String?
        public let show: (Int64) -> String?

        public init(
            sheet: String? = nil,
            closeButton: String? = nil,
            name: String? = nil,
            biography: String? = nil,
            otherShows: String? = nil,
            show: @escaping (Int64) -> String? = { _ in nil }
        ) {
            self.sheet = sheet
            self.closeButton = closeButton
            self.name = name
            self.biography = biography
            self.otherShows = otherShows
            self.show = show
        }
    }
}
