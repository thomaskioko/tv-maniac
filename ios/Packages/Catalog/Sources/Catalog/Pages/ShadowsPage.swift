import DesignSystem
import SwiftUI

struct ShadowsPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        PageColumn {
            shadow("small", theme.shadows.small)
            shadow("medium", theme.shadows.medium)
            shadow("large", theme.shadows.large)
        }
    }

    private func shadow(_ name: String, _ token: TvManiacShadowToken) -> some View {
        let opacity = Double(token.color.resolve(in: EnvironmentValues()).opacity)
        return EntryRow(
            name,
            value: "radius \(token.radius.points), x \(token.x.points), y \(token.y.points)\n\(token.color.hex) at \(opacity.label)"
        ) {
            RoundedRectangle(cornerRadius: theme.shapes.medium)
                .fill(theme.colors.surface)
                .frame(width: TvManiacControlSize.large, height: TvManiacControlSize.large)
                .appShadow(token)
                .padding(theme.spacing.small)
        }
    }
}

#Preview {
    ScrollView {
        ShadowsPage()
    }
    .appPreview()
}
