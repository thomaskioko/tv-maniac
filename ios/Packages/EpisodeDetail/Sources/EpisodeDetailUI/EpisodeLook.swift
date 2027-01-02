import DesignSystem
import SwiftUI

enum EpisodeLook {
    static let cardFill = 0.5
    static let faintFill = 0.06
    static let faintBorder = 0.12
    static let capsuleBorder = 0.24
    static let accentTint = 0.1
    static let sideImageScale: CGFloat = 0.88

    static func pageCover(for theme: TvManiacTheme) -> Color {
        theme is DarkTheme ? theme.colors.scrim.opacity(0.72) : theme.colors.background.opacity(0.86)
    }

    static func mutedText(for theme: TvManiacTheme) -> Color {
        switch theme {
        case is DarkTheme: theme.colors.onSurfaceVariant.opacity(0.72)
        case is LightTheme: theme.colors.onSurfaceVariant.opacity(0.86)
        default: theme.colors.onSurfaceVariant
        }
    }
}

struct EpisodeIconTile: View {
    @Environment(\.appTheme) private var theme

    let systemName: String
    let fill: Color

    var body: some View {
        Image(systemName: systemName)
            .textStyle(theme.typography.titleMedium)
            .foregroundStyle(theme.colors.accent)
            .padding(theme.spacing.xSmall)
            .frame(minWidth: 40, minHeight: 40)
            .background(fill, in: RoundedRectangle(cornerRadius: theme.shapes.medium))
            .accessibilityHidden(true)
    }
}

private struct EpisodeCardStyle: ViewModifier {
    @Environment(\.appTheme) private var theme

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: theme.shapes.large)

        content
            .background(theme.colors.surfaceVariant.opacity(EpisodeLook.cardFill), in: shape)
            .overlay(shape.strokeBorder(theme.colors.onSurface.opacity(EpisodeLook.faintBorder), lineWidth: 1))
    }
}

extension View {
    func episodeCard() -> some View {
        modifier(EpisodeCardStyle())
    }
}

#if DEBUG
    #Preview {
        EpisodeIconTile(systemName: "clock", fill: TvManiacColorScheme.light.grey)
    }
#endif
