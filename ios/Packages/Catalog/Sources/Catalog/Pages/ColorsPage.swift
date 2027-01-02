import DesignSystem
import SwiftUI

struct ColorsPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        PageColumn(spacing: theme.spacing.large) {
            PageSection("Theme") {
                ForEach(themeColors, id: \.name) { colorRow($0.name, $0.color) }
            }
            PageSection("Shared") {
                ForEach(sharedColors, id: \.name) { colorRow($0.name, $0.color) }
            }
            PageSection("Status") {
                ForEach(statusColors, id: \.name) { colorRow($0.name, $0.color) }
            }
            PageSection("Labels") {
                ForEach(labelColors, id: \.name) { labelRow($0.name, $0.colors) }
            }
            PageSection("Chrome") {
                ForEach(chromeColors, id: \.name) { colorRow($0.name, $0.color) }
            }
        }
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

    private func colorRow(_ name: String, _ color: Color) -> some View {
        EntryRow(name, value: color.hex) {
            sample(Color.clear, fill: color)
        }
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
            EntryValue("\(label.container.hex) / \(label.content.hex)")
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
}

#Preview {
    ScrollView {
        ColorsPage()
    }
    .appPreview()
}
