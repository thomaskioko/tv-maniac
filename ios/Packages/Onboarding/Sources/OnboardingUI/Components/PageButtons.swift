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

struct NextBar<Link: View>: View {
    static var height: CGFloat {
        64
    }

    @Environment(\.appTheme) private var theme
    @Environment(\.isEnabled) private var isEnabled

    private let label: String
    private let tag: String?
    private let action: () -> Void
    private let link: Link

    init(
        label: String,
        tag: String?,
        action: @escaping () -> Void,
        @ViewBuilder link: () -> Link = { EmptyView() }
    ) {
        self.label = label
        self.tag = tag
        self.action = action
        self.link = link()
    }

    var body: some View {
        HStack(spacing: theme.spacing.small) {
            link
            Spacer(minLength: theme.spacing.none)
            Button(action: action) {
                Image(systemName: "chevron.forward")
                    .resizable()
                    .scaledToFit()
                    .fontWeight(.semibold)
                    .frame(width: 20, height: 20)
                    .foregroundStyle(.appOnSecondary)
                    .frame(width: Self.height, height: Self.height)
                    .background(.appSecondary, in: Circle())
                    .contentShape(Circle())
            }
            .buttonStyle(.plain)
            .opacity(isEnabled ? 1 : 0.5)
            .accessibilityLabel(label)
            .testTag(tag)
        }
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
            NextBar(label: "Next", tag: nil, action: {}) {
                LinkButton(title: "Not Now", action: {})
            }
            NextBar(label: "Next", tag: nil, action: {})
                .disabled(true)
        }
        .padding()
        .appPreview()
    }
#endif
