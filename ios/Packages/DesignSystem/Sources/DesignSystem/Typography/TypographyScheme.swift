import SwiftUI

public struct TvManiacTextStyle {
    public let font: Font
    public let tracking: CGFloat
    public let lineSpacing: CGFloat
    public let capHeight: CGFloat
    public let size: CGFloat
    public let lineHeight: CGFloat
    public let weight: Int

    public init(
        font: Font,
        tracking: CGFloat,
        lineSpacing: CGFloat,
        capHeight: CGFloat,
        size: CGFloat,
        lineHeight: CGFloat,
        weight: Int
    ) {
        self.font = font
        self.tracking = tracking
        self.lineSpacing = lineSpacing
        self.capHeight = capHeight
        self.size = size
        self.lineHeight = lineHeight
        self.weight = weight
    }
}

public struct TvManiacTypographyScheme {
    private static var _shared: TvManiacTypographyScheme?

    public static var shared: TvManiacTypographyScheme {
        get {
            if let shared = _shared {
                return shared
            }
            #if DEBUG
                WorkSansFontRegistrar.registerIfNeeded()
                _shared = .workSans
                return _shared!
            #else
                fatalError("TvManiacTypographyScheme.configure() must be called before accessing typography")
            #endif
        }
        set {
            _shared = newValue
        }
    }

    public static func configure() {
        WorkSansFontRegistrar.registerIfNeeded()
        shared = .workSans
    }

    private static var scalePercent = 100

    public static func updateFontScale(percent: Int) {
        guard percent != scalePercent else { return }
        scalePercent = percent
        shared = percent == 100 ? .workSans : scaledWorkSans(scale: CGFloat(percent) / 100)
    }

    static let workSans = scaledWorkSans(scale: 1)

    private static func scaledWorkSans(scale: CGFloat) -> TvManiacTypographyScheme {
        TvManiacTypographyScheme(
            displayLarge: workSansStyle(TypographyTokens.displayLarge, scale: scale, relativeTo: .largeTitle),
            displayMedium: workSansStyle(TypographyTokens.displayMedium, scale: scale, relativeTo: .largeTitle),
            displaySmall: workSansStyle(TypographyTokens.displaySmall, scale: scale, relativeTo: .largeTitle),
            headlineLarge: workSansStyle(TypographyTokens.headlineLarge, scale: scale, relativeTo: .title),
            headlineMedium: workSansStyle(TypographyTokens.headlineMedium, scale: scale, relativeTo: .title),
            headlineSmall: workSansStyle(TypographyTokens.headlineSmall, scale: scale, relativeTo: .title2),
            titleLarge: workSansStyle(TypographyTokens.titleLarge, scale: scale, relativeTo: .title2),
            titleMedium: workSansStyle(TypographyTokens.titleMedium, scale: scale, relativeTo: .subheadline),
            titleSmall: workSansStyle(TypographyTokens.titleSmall, scale: scale, relativeTo: .subheadline),
            bodyLarge: workSansStyle(TypographyTokens.bodyLarge, scale: scale, relativeTo: .body),
            bodyMedium: workSansStyle(TypographyTokens.bodyMedium, scale: scale, relativeTo: .subheadline),
            bodySmall: workSansStyle(TypographyTokens.bodySmall, scale: scale, relativeTo: .caption),
            labelLarge: workSansStyle(TypographyTokens.labelLarge, scale: scale, relativeTo: .footnote),
            labelMedium: workSansStyle(TypographyTokens.labelMedium, scale: scale, relativeTo: .caption),
            labelSmall: workSansStyle(TypographyTokens.labelSmall, scale: scale, relativeTo: .caption2)
        )
    }

    public let displayLarge: TvManiacTextStyle
    public let displayMedium: TvManiacTextStyle
    public let displaySmall: TvManiacTextStyle
    public let headlineLarge: TvManiacTextStyle
    public let headlineMedium: TvManiacTextStyle
    public let headlineSmall: TvManiacTextStyle
    public let titleLarge: TvManiacTextStyle
    public let titleMedium: TvManiacTextStyle
    public let titleSmall: TvManiacTextStyle
    public let bodyLarge: TvManiacTextStyle
    public let bodyMedium: TvManiacTextStyle
    public let bodySmall: TvManiacTextStyle
    public let labelLarge: TvManiacTextStyle
    public let labelMedium: TvManiacTextStyle
    public let labelSmall: TvManiacTextStyle

    public init(
        displayLarge: TvManiacTextStyle,
        displayMedium: TvManiacTextStyle,
        displaySmall: TvManiacTextStyle,
        headlineLarge: TvManiacTextStyle,
        headlineMedium: TvManiacTextStyle,
        headlineSmall: TvManiacTextStyle,
        titleLarge: TvManiacTextStyle,
        titleMedium: TvManiacTextStyle,
        titleSmall: TvManiacTextStyle,
        bodyLarge: TvManiacTextStyle,
        bodyMedium: TvManiacTextStyle,
        bodySmall: TvManiacTextStyle,
        labelLarge: TvManiacTextStyle,
        labelMedium: TvManiacTextStyle,
        labelSmall: TvManiacTextStyle
    ) {
        self.displayLarge = displayLarge
        self.displayMedium = displayMedium
        self.displaySmall = displaySmall
        self.headlineLarge = headlineLarge
        self.headlineMedium = headlineMedium
        self.headlineSmall = headlineSmall
        self.titleLarge = titleLarge
        self.titleMedium = titleMedium
        self.titleSmall = titleSmall
        self.bodyLarge = bodyLarge
        self.bodyMedium = bodyMedium
        self.bodySmall = bodySmall
        self.labelLarge = labelLarge
        self.labelMedium = labelMedium
        self.labelSmall = labelSmall
    }

    private static func workSansStyle(
        _ token: TypographyToken,
        scale: CGFloat,
        relativeTo textStyle: Font.TextStyle
    ) -> TvManiacTextStyle {
        let size = token.fontSize * scale
        return TvManiacTextStyle(
            font: .workSans(WorkSans(weight: token.fontWeight), size: size, relativeTo: textStyle),
            tracking: token.letterSpacing,
            lineSpacing: max(0, token.lineHeight * scale - size * 1.2),
            capHeight: size * 0.66,
            size: size,
            lineHeight: token.lineHeight * scale,
            weight: token.fontWeight
        )
    }
}

public extension View {
    func textStyle(_ font: Font) -> some View {
        self.font(font)
    }

    func textStyle(_ style: TvManiacTextStyle) -> some View {
        font(style.font)
            .tracking(style.tracking)
            .lineSpacing(style.lineSpacing)
    }
}

#if DEBUG
    public extension TvManiacTypographyScheme {
        static func configureForTesting() {
            guard _shared == nil else { return }
            WorkSansFontRegistrar.registerIfNeeded()
            _shared = .workSans
        }
    }
#endif
