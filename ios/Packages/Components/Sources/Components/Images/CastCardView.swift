import DesignSystem
import SwiftUI

public struct CastCardView: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.widthSizeClass) private var widthSizeClass
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var cardWidth: CGFloat {
        ImageType.cast.width(widthSizeClass) * (wraps ? 1.5 : 1)
    }

    private var wraps: Bool {
        wrapsText && dynamicTypeSize.isAccessibilitySize
    }

    private var cardHeight: CGFloat {
        cardWidth / ImageType.cast.aspect
    }

    private let profileUrl: String?
    private let name: String
    private let characterName: String
    private let episodeCount: String?
    private let wrapsText: Bool
    private let action: () -> Void

    public init(
        profileUrl: String?,
        name: String,
        characterName: String,
        episodeCount: String? = nil,
        wrapsText: Bool = false,
        action: @escaping () -> Void = {}
    ) {
        self.profileUrl = profileUrl
        self.name = name
        self.characterName = characterName
        self.episodeCount = episodeCount
        self.wrapsText = wrapsText
        self.action = action
    }

    public var body: some View {
        ScaleableCard(action: action) {
            profileImage
                .accessibilityHidden(true)
        } footer: {
            details
        }
    }

    private var profileImage: some View {
        LazyResizableImage(
            url: profileUrl,
            imageType: .profile,
            size: CGSize(width: cardWidth, height: cardHeight),
            placeholderIcon: "person"
        )
        .aspectRatio(contentMode: .fill)
        .frame(width: cardWidth, height: cardHeight)
    }

    private var details: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(name)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(theme.colors.onSurface)

            Group {
                Text(characterName.isEmpty ? " " : characterName)
                    .accessibilityHidden(characterName.isEmpty)

                Text(episodeCount ?? " ")
                    .accessibilityHidden(episodeCount == nil)
            }
            .textStyle(theme.typography.bodySmall)
            .foregroundStyle(theme.colors.onSurfaceVariant)
        }
        .lineLimit(wraps ? nil : 1)
        .fixedSize(horizontal: false, vertical: wraps)
        .padding(.top, theme.spacing.xSmall)
        .frame(width: cardWidth, alignment: .leading)
    }
}

#Preview {
    HStack(alignment: .top) {
        CastCardView(
            profileUrl: nil,
            name: "Rosario Dawson",
            characterName: "Claire Temple",
            episodeCount: "30 Episodes"
        )
        CastCardView(
            profileUrl: "https://image.tmdb.org/t/p/w780/1mm7JGHIUX3GRRGXEV9QCzsI0ao.jpg",
            name: "Rosario Dawson",
            characterName: "Claire Temple"
        )
    }
}
