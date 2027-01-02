import DesignSystem
import SwiftUI

public struct ThemePreviewSwatch: View {
    @Environment(\.appTheme) private var theme
    let backgroundColor: Color
    let accentColor: Color
    let onAccentColor: Color
    let displayName: String
    let isSelected: Bool
    let isSystemTheme: Bool
    let onSelect: () -> Void

    public init(
        backgroundColor: Color,
        accentColor: Color,
        onAccentColor: Color,
        displayName: String,
        isSelected: Bool,
        isSystemTheme: Bool = false,
        onSelect: @escaping () -> Void
    ) {
        self.backgroundColor = backgroundColor
        self.accentColor = accentColor
        self.onAccentColor = onAccentColor
        self.displayName = displayName
        self.isSelected = isSelected
        self.isSystemTheme = isSystemTheme
        self.onSelect = onSelect
    }

    public var body: some View {
        Button(action: onSelect) {
            VStack(spacing: theme.spacing.xxSmall) {
                ZStack(alignment: .bottomTrailing) {
                    if isSystemTheme {
                        SystemThemeSwatch(isSelected: isSelected)
                            .frame(width: TvManiacControlSize.large, height: TvManiacControlSize.large)
                    } else {
                        Circle()
                            .fill(backgroundColor)
                            .frame(width: TvManiacControlSize.large, height: TvManiacControlSize.large)
                            .overlay(
                                Circle()
                                    .fill(accentColor)
                                    .frame(width: TvManiacIconSize.large, height: TvManiacIconSize.large)
                            )
                            .overlay(
                                Circle()
                                    .stroke(
                                        isSelected ? accentColor : theme.colors.outline,
                                        lineWidth: isSelected ? 3 : TvManiacBorder.regular
                                    )
                            )
                    }

                    if isSelected {
                        Circle()
                            .fill(isSystemTheme ? theme.colors.accent : accentColor)
                            .frame(width: TvManiacIconSize.medium, height: TvManiacIconSize.medium)
                            .overlay(
                                Image(systemName: "checkmark")
                                    .textStyle(theme.typography.labelMedium)
                                    .foregroundStyle(isSystemTheme ? theme.colors.onScrim : onAccentColor)
                            )
                            .offset(x: 4, y: 4)
                    }
                }
                .frame(width: 64, height: 64)

                Text(displayName)
                    .textStyle(theme.typography.labelSmall)
                    .lineLimit(1)
                    .foregroundStyle(isSelected ? theme.colors.onSurfaceVariant : theme.colors.onSurface)
            }
            .padding(theme.spacing.xSmall)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

struct SystemThemeSwatch: View {
    @Environment(\.appTheme) private var theme

    let isSelected: Bool

    var body: some View {
        Canvas { context, size in
            let lightPath = Path { path in
                path.move(to: CGPoint(x: 0, y: 0))
                path.addLine(to: CGPoint(x: size.width, y: 0))
                path.addLine(to: CGPoint(x: 0, y: size.height))
                path.closeSubpath()
            }

            let darkPath = Path { path in
                path.move(to: CGPoint(x: size.width, y: 0))
                path.addLine(to: CGPoint(x: size.width, y: size.height))
                path.addLine(to: CGPoint(x: 0, y: size.height))
                path.closeSubpath()
            }

            context.fill(lightPath, with: .color(TvManiacColorScheme.light.background))
            context.fill(darkPath, with: .color(TvManiacColorScheme.dark.background))

            let lightAccentCenter = CGPoint(x: size.width * 0.35, y: size.height * 0.35)
            let darkAccentCenter = CGPoint(x: size.width * 0.65, y: size.height * 0.65)
            let accentRadius = size.width * 0.15

            context.fill(
                Circle().path(in: CGRect(
                    x: lightAccentCenter.x - accentRadius,
                    y: lightAccentCenter.y - accentRadius,
                    width: accentRadius * 2,
                    height: accentRadius * 2
                )),
                with: .color(TvManiacColorScheme.light.secondary)
            )

            context.fill(
                Circle().path(in: CGRect(
                    x: darkAccentCenter.x - accentRadius,
                    y: darkAccentCenter.y - accentRadius,
                    width: accentRadius * 2,
                    height: accentRadius * 2
                )),
                with: .color(TvManiacColorScheme.dark.secondary)
            )
        }
        .clipShape(Circle())
        .overlay(
            Circle()
                .stroke(
                    isSelected ? theme.colors.accent : theme.colors.outline,
                    lineWidth: isSelected ? 3 : TvManiacBorder.regular
                )
        )
    }
}

#Preview {
    VStack(spacing: TvManiacSpacingScheme.default.large) {
        HStack(spacing: TvManiacSpacingScheme.default.medium) {
            ThemePreviewSwatch(
                backgroundColor: TvManiacColorScheme.light.background,
                accentColor: TvManiacColorScheme.light.secondary,
                onAccentColor: TvManiacColorScheme.light.onSecondary,
                displayName: "System",
                isSelected: true,
                isSystemTheme: true,
                onSelect: {}
            )

            ThemePreviewSwatch(
                backgroundColor: TvManiacColorScheme.light.background,
                accentColor: TvManiacColorScheme.light.secondary,
                onAccentColor: TvManiacColorScheme.light.onSecondary,
                displayName: "Light",
                isSelected: false,
                onSelect: {}
            )

            ThemePreviewSwatch(
                backgroundColor: TvManiacColorScheme.dark.background,
                accentColor: TvManiacColorScheme.dark.secondary,
                onAccentColor: TvManiacColorScheme.dark.onSecondary,
                displayName: "Dark",
                isSelected: true,
                onSelect: {}
            )
        }

        HStack(spacing: TvManiacSpacingScheme.default.medium) {
            ThemePreviewSwatch(
                backgroundColor: TvManiacColorScheme.terminal.background,
                accentColor: TvManiacColorScheme.terminal.secondary,
                onAccentColor: TvManiacColorScheme.terminal.onSecondary,
                displayName: "Terminal",
                isSelected: false,
                onSelect: {}
            )

            ThemePreviewSwatch(
                backgroundColor: TvManiacColorScheme.autumn.background,
                accentColor: TvManiacColorScheme.autumn.secondary,
                onAccentColor: TvManiacColorScheme.autumn.onSecondary,
                displayName: "Autumn",
                isSelected: false,
                onSelect: {}
            )

            ThemePreviewSwatch(
                backgroundColor: TvManiacColorScheme.aqua.background,
                accentColor: TvManiacColorScheme.aqua.secondary,
                onAccentColor: TvManiacColorScheme.aqua.onSecondary,
                displayName: "Aqua",
                isSelected: true,
                onSelect: {}
            )
        }
    }
    .padding()
    .background(.appBackground)
}

#Preview("Free and Premium") {
    HStack(spacing: TvManiacSpacingScheme.default.medium) {
        ThemePreviewSwatch(
            backgroundColor: TvManiacColorScheme.light.background,
            accentColor: TvManiacColorScheme.light.secondary,
            onAccentColor: TvManiacColorScheme.light.onSecondary,
            displayName: "Light",
            isSelected: true,
            onSelect: {}
        )

        ThemePreviewSwatch(
            backgroundColor: TvManiacColorScheme.terminal.background,
            accentColor: TvManiacColorScheme.terminal.secondary,
            onAccentColor: TvManiacColorScheme.terminal.onSecondary,
            displayName: "Terminal",
            isSelected: false,
            onSelect: {}
        )
    }
    .padding()
    .background(.appBackground)
}
