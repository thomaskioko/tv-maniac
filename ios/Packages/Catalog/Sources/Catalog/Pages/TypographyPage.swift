import DesignSystem
import SwiftUI

struct TypographyPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        PageColumn {
            ForEach(styles, id: \.name) { name, style in
                VStack(alignment: .leading, spacing: theme.spacing.none) {
                    Text(name)
                        .textStyle(style)
                    Text(
                        "\(style.size.points), line \(style.lineHeight.points), "
                            + "spacing \(style.tracking.points), weight \(style.weight)"
                    )
                    .textStyle(theme.typography.bodySmall)
                }
                .foregroundStyle(theme.colors.onBackground)
                .accessibilityElement(children: .combine)
            }
        }
    }

    private var styles: [(name: String, style: TvManiacTextStyle)] {
        let typography = theme.typography
        return [
            ("displayLarge", typography.displayLarge),
            ("displayMedium", typography.displayMedium),
            ("displaySmall", typography.displaySmall),
            ("headlineLarge", typography.headlineLarge),
            ("headlineMedium", typography.headlineMedium),
            ("headlineSmall", typography.headlineSmall),
            ("titleLarge", typography.titleLarge),
            ("titleMedium", typography.titleMedium),
            ("titleSmall", typography.titleSmall),
            ("bodyLarge", typography.bodyLarge),
            ("bodyMedium", typography.bodyMedium),
            ("bodySmall", typography.bodySmall),
            ("labelLarge", typography.labelLarge),
            ("labelMedium", typography.labelMedium),
            ("labelSmall", typography.labelSmall),
        ]
    }
}

#Preview {
    ScrollView {
        TypographyPage()
    }
    .appPreview()
}
