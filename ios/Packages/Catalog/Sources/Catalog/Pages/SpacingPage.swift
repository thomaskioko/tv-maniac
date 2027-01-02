import DesignSystem
import SwiftUI

struct SpacingPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        PageColumn {
            ForEach(steps, id: \.name) { name, space in
                EntryRow(name, value: space.points) {
                    Rectangle()
                        .fill(theme.colors.accent)
                        .frame(width: space, height: TvManiacIconSize.medium)
                }
            }
        }
    }

    private var steps: [(name: String, space: CGFloat)] {
        let spacing = theme.spacing
        return [
            ("none", spacing.none),
            ("xxxSmall", spacing.xxxSmall),
            ("xxSmall", spacing.xxSmall),
            ("xSmall", spacing.xSmall),
            ("small", spacing.small),
            ("medium", spacing.medium),
            ("large", spacing.large),
            ("xLarge", spacing.xLarge),
            ("xxLarge", spacing.xxLarge),
            ("xxxLarge", spacing.xxxLarge),
        ]
    }
}

#Preview {
    ScrollView {
        SpacingPage()
    }
    .appPreview()
}
