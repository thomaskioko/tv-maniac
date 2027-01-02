import Components
import DesignSystem
import SwiftUI

struct SectionBrowseHeader: View {
    @Environment(\.appTheme) private var theme

    let title: String
    let subtitle: String
    let systemImage: String
    let imageUrl: String?
    let height: CGFloat

    var body: some View {
        GlassHeaderView(imageUrl: imageUrl, height: height) {
            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
                Image(systemName: systemImage)
                    .textStyle(theme.typography.headlineMedium)
                    .foregroundStyle(theme.colors.onBackground)
                    .accessibilityHidden(true)
                Text(title)
                    .textStyle(theme.typography.headlineMedium)
                    .fontWeight(.bold)
                    .foregroundStyle(theme.colors.onBackground)
                    .lineLimit(2)
                    .accessibilityAddTraits(.isHeader)
                Text(subtitle)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(theme.colors.onSurfaceVariant)
            }
            .padding(.horizontal, theme.spacing.medium)
            .padding(.vertical, theme.spacing.small)
            .frame(maxWidth: .infinity, minHeight: height, maxHeight: height, alignment: .bottomLeading)
        }
    }
}

#Preview {
    SectionBrowseHeader(
        title: "Trending Today",
        subtitle: "By genre",
        systemImage: "theatermasks",
        imageUrl: nil,
        height: 313
    )
    .appPreview()
}
