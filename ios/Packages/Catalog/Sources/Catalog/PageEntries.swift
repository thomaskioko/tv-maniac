import DesignSystem
import SwiftUI

struct PageColumn<Content: View>: View {
    @Environment(\.appTheme) private var theme
    private let spacing: CGFloat?
    private let content: Content

    init(spacing: CGFloat? = nil, @ViewBuilder content: () -> Content) {
        self.spacing = spacing
        self.content = content()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: spacing ?? theme.spacing.xSmall) {
            content
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(theme.spacing.medium)
    }
}

struct PageSection<Content: View>: View {
    @Environment(\.appTheme) private var theme
    private let title: String
    private let content: Content

    init(_ title: String, @ViewBuilder content: () -> Content) {
        self.title = title
        self.content = content()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
            Text(title)
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(theme.colors.onBackground)
                .accessibilityAddTraits(.isHeader)
            content
        }
    }
}

struct EntryRow<Sample: View>: View {
    @Environment(\.appTheme) private var theme
    private let name: String
    private let value: String
    private let sample: Sample

    init(_ name: String, value: String, @ViewBuilder sample: () -> Sample = { EmptyView() }) {
        self.name = name
        self.value = value
        self.sample = sample()
    }

    var body: some View {
        HStack(spacing: theme.spacing.small) {
            sample
            Text(name)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(theme.colors.onBackground)
            Spacer()
            EntryValue(value)
        }
        .accessibilityElement(children: .combine)
    }
}

struct EntryValue: View {
    @Environment(\.appTheme) private var theme
    private let text: String

    init(_ text: String) {
        self.text = text
    }

    var body: some View {
        Text(text)
            .textStyle(theme.typography.labelMedium)
            .foregroundStyle(theme.colors.onBackground)
    }
}

extension BinaryFloatingPoint {
    var label: String {
        Double(self).formatted(.number.precision(.fractionLength(0 ... 2)).locale(Locale(identifier: "en_US_POSIX")))
    }

    var points: String {
        "\(label) pt"
    }
}

extension Color {
    var hex: String {
        let resolved = resolve(in: EnvironmentValues())
        let channels = [resolved.red, resolved.green, resolved.blue].map { Int(($0 * 255).rounded()) }
        return String(format: "#%02X%02X%02X", channels[0], channels[1], channels[2])
    }
}
