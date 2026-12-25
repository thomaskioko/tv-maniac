import SwiftUI

public struct ScaleableCard<Content: View>: View {
    @Environment(\.appTheme) private var theme

    private let shape: (any Shape)?
    private let shadow: TvManiacShadowToken?
    private let action: () -> Void
    private let content: Content

    public init(
        shape: (any Shape)? = nil,
        shadow: TvManiacShadowToken? = nil,
        action: @escaping () -> Void = {},
        @ViewBuilder content: () -> Content
    ) {
        self.shape = shape
        self.shadow = shadow
        self.action = action
        self.content = content()
    }

    public var body: some View {
        Button(action: action) {
            content
                .clipShape(resolvedShape)
                .appShadow(resolvedShadow)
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
            color: theme.colors.outline.opacity(0.3),
            radius: theme.shadows.large.radius,
            x: theme.shadows.large.x,
            y: theme.shadows.large.y
        )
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
        }
        .padding()
        .appPreview()
    }
#endif
