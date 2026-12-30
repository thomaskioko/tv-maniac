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
            MainButton(title: "Continue", action: {})
            LinkButton(title: "Not Now", action: {})
            MainButton(title: "Continue", action: {})
                .disabled(true)
        }
        .padding()
        .appPreview()
    }
#endif
