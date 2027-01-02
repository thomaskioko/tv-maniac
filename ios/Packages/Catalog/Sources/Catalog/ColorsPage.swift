import DesignSystem
import SwiftUI

struct ColorsPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        VStack(alignment: .leading, spacing: theme.spacing.large) {
            section("Theme") {
                ForEach(themeColors, id: \.name) { colorRow($0.name, $0.color) }
            }
            section("Shared") {
                ForEach(sharedColors, id: \.name) { colorRow($0.name, $0.color) }
            }
            section("Status") {
                ForEach(statusColors, id: \.name) { colorRow($0.name, $0.color) }
            }
            section("Labels") {
                ForEach(labelColors, id: \.name) { labelRow($0.name, $0.colors) }
            }
            section("Chrome") {
                ForEach(chromeColors, id: \.name) { colorRow($0.name, $0.color) }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(theme.spacing.medium)
    }

    private var themeColors: [(name: String, color: Color)] {
        let colors = theme.colors
        return [
            ("primary", colors.primary),
            ("primaryContainer", colors.primaryContainer),
            ("onPrimary", colors.onPrimary),
            ("secondary", colors.secondary),
            ("onSecondary", colors.onSecondary),
            ("error", colors.error),
            ("onError", colors.onError),
            ("background", colors.background),
            ("onBackground", colors.onBackground),
            ("surface", colors.surface),
            ("onSurface", colors.onSurface),
            ("surfaceVariant", colors.surfaceVariant),
            ("onSurfaceVariant", colors.onSurfaceVariant),
            ("outline", colors.outline),
            ("accent", colors.accent),
            ("onAccent", colors.onAccent),
            ("buttonBackground", colors.buttonBackground),
            ("onButtonBackground", colors.onButtonBackground),
        ]
    }

    private var sharedColors: [(name: String, color: Color)] {
        let colors = theme.colors
        return [
            ("success", colors.success),
            ("onSuccess", colors.onSuccess),
            ("syncing", colors.syncing),
            ("grey", colors.grey),
            ("pageIndicator", colors.pageIndicator),
            ("shadow", colors.shadow),
            ("scrim", colors.scrim),
            ("onScrim", colors.onScrim),
        ]
    }

    private var statusColors: [(name: String, color: Color)] {
        [
            ("error", StatusColors.error),
            ("warning", StatusColors.warning),
            ("success", StatusColors.success),
            ("info", StatusColors.info),
            ("syncing", theme.colors.syncing),
            ("content", StatusColors.content),
        ]
    }

    private var labelColors: [(name: String, colors: LabelColors)] {
        [
            ("green", theme.colors.greenLabel),
            ("blue", theme.colors.blueLabel),
            ("orange", theme.colors.orangeLabel),
        ]
    }

    private var chromeColors: [(name: String, color: Color)] {
        [
            ("highlight", MetallicGradient.chromeStops[0]),
            ("base", MetallicGradient.chromeStops[1]),
            ("shade", MetallicGradient.chromeStops[3]),
        ]
    }

    private func section(_ title: String, @ViewBuilder rows: () -> some View) -> some View {
        VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
            Text(title)
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(theme.colors.onBackground)
                .accessibilityAddTraits(.isHeader)
            rows()
        }
    }

    private func colorRow(_ name: String, _ color: Color) -> some View {
        HStack(spacing: theme.spacing.small) {
            sample(Color.clear, fill: color)
            Text(name)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(theme.colors.onBackground)
            Spacer()
            value(color.hex)
        }
        .accessibilityElement(children: .combine)
    }

    private func labelRow(_ name: String, _ label: LabelColors) -> some View {
        HStack(spacing: theme.spacing.small) {
            sample(
                Text(name)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(label.content),
                fill: label.container
            )
            Spacer()
            value("\(label.container.hex) / \(label.content.hex)")
        }
        .accessibilityElement(children: .combine)
    }

    private func sample(_ content: some View, fill: Color) -> some View {
        let shape = RoundedRectangle(cornerRadius: theme.shapes.medium)
        return content
            .frame(width: theme.spacing.xxxLarge, height: theme.spacing.xLarge)
            .background(fill, in: shape)
            .overlay(shape.strokeBorder(theme.colors.onBackground))
    }

    private func value(_ text: String) -> some View {
        Text(text)
            .textStyle(theme.typography.labelMedium)
            .foregroundStyle(theme.colors.onBackground)
    }
}

private extension Color {
    var hex: String {
        let resolved = resolve(in: EnvironmentValues())
        let channels = [resolved.red, resolved.green, resolved.blue].map { Int(($0 * 255).rounded()) }
        return String(format: "#%02X%02X%02X", channels[0], channels[1], channels[2])
    }
}

#Preview {
    ScrollView {
        ColorsPage()
    }
    .appPreview()
}
