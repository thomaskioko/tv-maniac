import SwiftUI

public struct TvManiacColorScheme {
    public let primary: Color
    public let primaryContainer: Color
    public let onPrimary: Color
    public let secondary: Color
    public let onSecondary: Color
    public let error: Color
    public let onError: Color
    public let background: Color
    public let onBackground: Color
    public let surface: Color
    public let onSurface: Color
    public let surfaceVariant: Color
    public let onSurfaceVariant: Color
    public let outline: Color
    public let accent: Color
    public let onAccent: Color
    public let buttonBackground: Color
    public let onButtonBackground: Color
    public let pill: Color?
    public let onPill: Color?

    public init(
        primary: Color,
        primaryContainer: Color,
        onPrimary: Color,
        secondary: Color,
        onSecondary: Color,
        error: Color,
        onError: Color,
        background: Color,
        onBackground: Color,
        surface: Color,
        onSurface: Color,
        surfaceVariant: Color,
        onSurfaceVariant: Color,
        outline: Color,
        accent: Color,
        onAccent: Color,
        buttonBackground: Color,
        onButtonBackground: Color,
        pill: Color? = nil,
        onPill: Color? = nil
    ) {
        self.primary = primary
        self.primaryContainer = primaryContainer
        self.onPrimary = onPrimary
        self.secondary = secondary
        self.onSecondary = onSecondary
        self.error = error
        self.onError = onError
        self.background = background
        self.onBackground = onBackground
        self.surface = surface
        self.onSurface = onSurface
        self.surfaceVariant = surfaceVariant
        self.onSurfaceVariant = onSurfaceVariant
        self.outline = outline
        self.accent = accent
        self.onAccent = onAccent
        self.buttonBackground = buttonBackground
        self.onButtonBackground = onButtonBackground
        self.pill = pill
        self.onPill = onPill
    }
}

public extension TvManiacColorScheme {
    var success: Color {
        Color(token: ColorTokens.success)
    }

    var onSuccess: Color {
        Color(token: ColorTokens.onSuccess)
    }

    var syncing: Color {
        Color(token: ColorTokens.syncing)
    }

    var grey: Color {
        Color(token: ColorTokens.grey)
    }

    var scrim: Color {
        Color(token: ColorTokens.scrim)
    }

    var onScrim: Color {
        Color(token: ColorTokens.onScrim)
    }

    var shadow: Color {
        Color(token: ColorTokens.shadow)
    }

    var pageIndicator: Color {
        Color(token: ColorTokens.pageIndicator)
    }

    func backgroundGradient() -> [Color] {
        [
            background,
            background.opacity(0.9),
            background.opacity(0.8),
            background.opacity(0.7),
            Color.clear,
        ]
    }

    func imageGradient() -> LinearGradient {
        LinearGradient(
            colors: [
                scrim.opacity(0),
                scrim.opacity(0.383),
                scrim.opacity(0.707),
                scrim.opacity(0.924),
                scrim,
            ],
            startPoint: .top,
            endPoint: .bottom
        )
    }
}
