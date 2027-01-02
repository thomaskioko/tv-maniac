import SwiftUI

public struct ScaleableCard<Content: View, Footer: View>: View {
    @Environment(\.appTheme) private var theme

    private let shape: (any Shape)?
    private let shadow: TvManiacShadowToken?
    private let action: () -> Void
    private let content: Content
    private let footer: Footer

    public init(
        shape: (any Shape)? = nil,
        shadow: TvManiacShadowToken? = nil,
        action: @escaping () -> Void = {},
        @ViewBuilder content: () -> Content,
        @ViewBuilder footer: () -> Footer
    ) {
        self.shape = shape
        self.shadow = shadow
        self.action = action
        self.content = content()
        self.footer = footer()
    }

    public var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 0) {
                content
                    .clipShape(resolvedShape)
                    .appShadow(resolvedShadow)

                footer
                    .contentShape(Rectangle())
            }
        }
        .buttonStyle(PressScaleButtonStyle())
    }

    private var resolvedShape: AnyShape {
        if let shape {
            return AnyShape(shape)
        }
        return AnyShape(RoundedRectangle(cornerRadius: theme.shapes.small, style: .continuous))
    }

    private var resolvedShadow: TvManiacShadowToken {
        shadow ?? TvManiacShadowToken(
            color: theme.colors.outline.opacity(TvManiacOpacity.light),
            radius: theme.shadows.large.radius,
            x: theme.shadows.large.x,
            y: theme.shadows.large.y
        )
    }
}

public extension ScaleableCard where Footer == EmptyView {
    init(
        shape: (any Shape)? = nil,
        shadow: TvManiacShadowToken? = nil,
        action: @escaping () -> Void = {},
        @ViewBuilder content: () -> Content
    ) {
        self.init(shape: shape, shadow: shadow, action: action, content: content, footer: { EmptyView() })
    }
}

#if DEBUG
    #Preview {
        VStack {
            ScaleableCard {
                Text("Loki")
                    .padding()
                    .background(.appSurface)
            }

            ScaleableCard(shape: Capsule(), shadow: TvManiacShadowToken.none) {
                Text("Loki")
                    .padding()
                    .background(.appSurface)
            }

            ScaleableCard {
                Text("Loki")
                    .padding()
                    .background(.appSurface)
            } footer: {
                Text("Season 1")
            }
        }
        .padding()
        .appPreview()
    }
#endif
