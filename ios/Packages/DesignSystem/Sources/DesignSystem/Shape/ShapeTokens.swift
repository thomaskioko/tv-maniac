import SwiftUI

public struct TvManiacShapeScheme {
    public let small: CGFloat
    public let medium: CGFloat
    public let large: CGFloat
    public let extraLarge: CGFloat

    public init(
        small: CGFloat,
        medium: CGFloat,
        large: CGFloat,
        extraLarge: CGFloat
    ) {
        self.small = small
        self.medium = medium
        self.large = large
        self.extraLarge = extraLarge
    }
}

public extension TvManiacShapeScheme {
    static let full: CGFloat = RadiusTokens.full

    static let `default` = TvManiacShapeScheme(
        small: RadiusTokens.small,
        medium: RadiusTokens.medium,
        large: RadiusTokens.large,
        extraLarge: RadiusTokens.extraLarge
    )
}
