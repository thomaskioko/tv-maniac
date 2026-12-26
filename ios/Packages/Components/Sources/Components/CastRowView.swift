import DesignSystem
import SwiftUI

public struct CastRowView: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private let profileUrl: String?
    private let name: String
    private let details: [String]

    public init(profileUrl: String?, name: String, details: [String] = []) {
        self.profileUrl = profileUrl
        self.name = name
        self.details = details
    }

    public var body: some View {
        HStack(spacing: theme.spacing.small) {
            AvatarView(avatarUrl: profileUrl, size: DimensionConstants.photoSize)
                .accessibilityHidden(true)

            VStack(alignment: .leading, spacing: 0) {
                Text(name)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(theme.colors.onSurface)

                let shownDetails = details.filter { !$0.isEmpty }
                if !shownDetails.isEmpty {
                    metadataText(shownDetails, accent: theme.colors.accent)
                        .textStyle(theme.typography.bodySmall)
                        .foregroundStyle(theme.colors.onSurfaceVariant)
                }
            }
            .lineLimit(dynamicTypeSize.isAccessibilitySize ? nil : 1)
        }
        .frame(maxWidth: .infinity, minHeight: DimensionConstants.rowHeight, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}

private enum DimensionConstants {
    static let rowHeight: CGFloat = 56
    static let photoSize: CGFloat = 40
}

#Preview {
    VStack(spacing: TvManiacSpacingScheme.default.xxSmall) {
        CastRowView(profileUrl: nil, name: "Tom Hiddleston", details: ["Loki", "12 Episodes"])
        CastRowView(profileUrl: nil, name: "Kate Herron", details: ["Director"])
        CastRowView(profileUrl: nil, name: "Owen Wilson")
    }
    .padding()
    .appPreview()
}
