import DesignSystem
import SwiftUI

struct ButtonFooter: View {
    @Environment(\.appTheme) private var theme

    let text: String

    var body: some View {
        Text(text)
            .textStyle(theme.typography.bodySmall)
            .foregroundStyle(.appOnSurfaceVariant)
            .fixedSize(horizontal: false, vertical: true)
            .multilineTextAlignment(.center)
    }
}

struct MainButton: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.isEnabled) private var isEnabled

    private let title: String
    private let action: () -> Void

    init(title: String, action: @escaping () -> Void) {
        self.title = title
        self.action = action
    }

    var body: some View {
        Button(action: action) {
            Text(title)
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(.appOnSecondary)
                .padding(.horizontal, theme.spacing.large)
                .padding(.vertical, theme.spacing.small)
                .frame(maxWidth: .infinity, minHeight: 56)
                .background(.appSecondary, in: RoundedRectangle(cornerRadius: theme.shapes.large))
                .contentShape(RoundedRectangle(cornerRadius: theme.shapes.large))
        }
        .buttonStyle(.plain)
        .opacity(isEnabled ? 1 : 0.5)
    }
}

struct NextBar<Leading: View>: View {
    private let label: String
    private let tag: String?
    private let action: () -> Void
    private let leading: Leading

    init(
        label: String,
        tag: String?,
        action: @escaping () -> Void,
        @ViewBuilder leading: () -> Leading
    ) {
        self.label = label
        self.tag = tag
        self.action = action
        self.leading = leading()
    }

    var body: some View {
        HStack {
            leading
            Spacer()
            Button(action: action) {
                Image(systemName: "chevron.forward").resizable()
            }
            .buttonStyle(RoundButtonStyle(foreground: \.onSecondary, background: \.secondary))
            .accessibilityLabel(label)
            .testTag(tag)
        }
    }
}

struct BackButton: View {
    @Environment(\.onboardingTags) private var tags

    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: "chevron.backward").resizable()
        }
        .buttonStyle(RoundButtonStyle(foreground: \.onSurface, background: \.onSurface, backgroundOpacity: 0.12))
        .accessibilityLabel(label)
        .testTag(tags.backButton)
    }
}

private struct RoundButtonStyle: ButtonStyle {
    @Environment(\.appTheme) private var theme
    @Environment(\.isEnabled) private var isEnabled

    let foreground: KeyPath<TvManiacColorScheme, Color>
    let background: KeyPath<TvManiacColorScheme, Color>
    var backgroundOpacity: Double = 1

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaledToFit()
            .fontWeight(.semibold)
            .frame(width: 20, height: 20)
            .foregroundStyle(theme.colors[keyPath: foreground])
            .frame(width: 64, height: 64)
            .background(theme.colors[keyPath: background].opacity(backgroundOpacity), in: Circle())
            .contentShape(Circle())
            .opacity(isEnabled ? (configuration.isPressed ? 0.7 : 1) : 0.5)
    }
}

struct LinkButton: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.isEnabled) private var isEnabled

    private let title: String
    private let action: () -> Void

    init(title: String, action: @escaping () -> Void) {
        self.title = title
        self.action = action
    }

    var body: some View {
        Button(action: action) {
            Text(title)
                .textStyle(theme.typography.labelLarge)
                .foregroundStyle(.appSecondary)
                .padding(.horizontal, theme.spacing.small)
                .frame(minHeight: theme.spacing.xxLarge)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .opacity(isEnabled ? 1 : 0.5)
    }
}

#if DEBUG
    #Preview {
        VStack {
            MainButton(title: "Enable Notifications", action: {})
            LinkButton(title: "Not Now", action: {})
            NextBar(label: "Next", tag: nil, action: {}) { BackButton(label: "Back", action: {}) }
        }
        .padding()
        .appPreview()
    }
#endif
