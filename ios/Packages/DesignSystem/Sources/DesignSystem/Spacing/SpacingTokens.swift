import SwiftUI

public struct TvManiacSpacingScheme {
    public let none: CGFloat
    public let xxxSmall: CGFloat
    public let xxSmall: CGFloat
    public let xSmall: CGFloat
    public let small: CGFloat
    public let medium: CGFloat
    public let large: CGFloat
    public let xLarge: CGFloat
    public let xxLarge: CGFloat
    public let xxxLarge: CGFloat

    public init(
        none: CGFloat,
        xxxSmall: CGFloat,
        xxSmall: CGFloat,
        xSmall: CGFloat,
        small: CGFloat,
        medium: CGFloat,
        large: CGFloat,
        xLarge: CGFloat,
        xxLarge: CGFloat,
        xxxLarge: CGFloat
    ) {
        self.none = none
        self.xxxSmall = xxxSmall
        self.xxSmall = xxSmall
        self.xSmall = xSmall
        self.small = small
        self.medium = medium
        self.large = large
        self.xLarge = xLarge
        self.xxLarge = xxLarge
        self.xxxLarge = xxxLarge
    }
}

public extension TvManiacSpacingScheme {
    static let `default` = TvManiacSpacingScheme(
        none: SpacingTokens.none,
        xxxSmall: SpacingTokens.xxxSmall,
        xxSmall: SpacingTokens.xxSmall,
        xSmall: SpacingTokens.xSmall,
        small: SpacingTokens.small,
        medium: SpacingTokens.medium,
        large: SpacingTokens.large,
        xLarge: SpacingTokens.xLarge,
        xxLarge: SpacingTokens.xxLarge,
        xxxLarge: SpacingTokens.xxxLarge
    )
}
