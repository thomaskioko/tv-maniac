import SwiftUI

public struct TvManiacShadowToken {
    public let color: Color
    public let radius: CGFloat
    public let x: CGFloat
    public let y: CGFloat

    public init(
        color: Color,
        radius: CGFloat,
        x: CGFloat = 0,
        y: CGFloat = 0
    ) {
        self.color = color
        self.radius = radius
        self.x = x
        self.y = y
    }

    public static let none = TvManiacShadowToken(color: .clear, radius: 0)
}

extension TvManiacShadowToken {
    init(_ token: ShadowToken) {
        self.init(color: Color(token: token.color), radius: token.radius, x: token.x, y: token.y)
    }
}

public struct TvManiacShadowScheme {
    public let small: TvManiacShadowToken
    public let medium: TvManiacShadowToken
    public let large: TvManiacShadowToken

    public init(
        small: TvManiacShadowToken,
        medium: TvManiacShadowToken,
        large: TvManiacShadowToken
    ) {
        self.small = small
        self.medium = medium
        self.large = large
    }
}

public extension TvManiacShadowScheme {
    static let `default` = TvManiacShadowScheme(
        small: TvManiacShadowToken(ShadowTokens.small),
        medium: TvManiacShadowToken(ShadowTokens.medium),
        large: TvManiacShadowToken(ShadowTokens.large)
    )
}

public extension View {
    func appShadow(_ token: TvManiacShadowToken) -> some View {
        shadow(color: token.color, radius: token.radius, x: token.x, y: token.y)
    }

    func appShadow(_ token: TvManiacShadowToken, color: Color) -> some View {
        shadow(color: color, radius: token.radius, x: token.x, y: token.y)
    }
}
