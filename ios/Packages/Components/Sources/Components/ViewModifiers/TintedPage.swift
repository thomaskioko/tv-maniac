import DesignSystem
import SwiftUI

public typealias PickPageColors = @Sendable (_ pixels: [Int32], _ isDark: Bool) -> PageColors?

public extension View {
    func tintedPage(imageUrl: String?, pickColors: @escaping PickPageColors) -> some View {
        modifier(TintedPage(imageUrl: imageUrl, pickColors: pickColors))
    }
}

private struct TintedPage: ViewModifier {
    @Environment(\.appTheme) private var theme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var loaded: Tint?

    let imageUrl: String?
    let pickColors: PickPageColors

    func body(content: Content) -> some View {
        let key = imageUrl.map { TintKey(imageUrl: $0, isDark: isDark) }
        let colors = key.flatMap(shownColors)
        let fades = !reduceMotion && key != nil && loaded?.key == key

        content
            .animation(fades ? .easeInOut(duration: fadeDuration) : nil) { page in
                page.modifier(PageColorsMix(theme: theme, tint: colors))
            }
            .task(id: key) { await load(key) }
    }

    private var isDark: Bool {
        let background = theme.colors.background.resolve(in: EnvironmentValues())
        return 0.2126 * background.linearRed + 0.7152 * background.linearGreen + 0.0722 * background.linearBlue <= 0.5
    }

    private func shownColors(for key: TintKey) -> PageColors? {
        if let saved = savedTints.object(forKey: key.cacheKey) {
            return saved.colors
        }
        return loaded?.key.isDark == key.isDark ? loaded?.colors : nil
    }

    private func load(_ key: TintKey?) async {
        guard let key else {
            loaded = nil
            return
        }
        if loaded?.key.isDark != key.isDark {
            loaded = nil
        }
        var colors = savedTints.object(forKey: key.cacheKey)?.colors
        if colors == nil, let request = PagePixels.request(for: key.imageUrl) {
            colors = await PagePixels.colors(for: request, isDark: key.isDark, pickColors: pickColors)
        }
        guard !Task.isCancelled else { return }
        if let colors {
            savedTints.setObject(SavedTint(colors), forKey: key.cacheKey)
        }
        loaded = Tint(key: key, colors: colors)
    }
}

private struct PageColorsMix: ViewModifier, Animatable {
    let theme: TvManiacTheme
    let tint: PageColors?
    var animatableData: PageChannels

    init(theme: TvManiacTheme, tint: PageColors?) {
        self.theme = theme
        self.tint = tint
        animatableData = tint?.channels ?? theme.pageChannels
    }

    func body(content: Content) -> some View {
        let isTheme = tint == nil && animatableData == theme.pageChannels
        content.appTheme(isTheme ? theme : theme.withPageColors(PageColors(animatableData)))
    }
}

private typealias Channels = AnimatablePair<Double, AnimatablePair<Double, Double>>
private typealias PageChannels = AnimatablePair<Channels, AnimatablePair<Channels, Channels>>

private extension Color {
    var channels: Channels {
        let color = resolve(in: EnvironmentValues())
        return Channels(Double(color.red), AnimatablePair(Double(color.green), Double(color.blue)))
    }

    init(_ channels: Channels) {
        self.init(.sRGB, red: channels.first, green: channels.second.first, blue: channels.second.second)
    }
}

private extension PageColors {
    var channels: PageChannels {
        PageChannels(background.channels, AnimatablePair(surface.channels, surfaceVariant.channels))
    }

    init(_ channels: PageChannels) {
        self.init(
            background: Color(channels.first),
            surface: Color(channels.second.first),
            surfaceVariant: Color(channels.second.second)
        )
    }
}

private extension TvManiacTheme {
    var pageChannels: PageChannels {
        PageColors(background: colors.background, surface: colors.surface, surfaceVariant: colors.surfaceVariant).channels
    }
}

private let fadeDuration: Double = 0.3

private struct TintKey: Hashable {
    let imageUrl: String
    let isDark: Bool

    var cacheKey: NSString {
        "\(isDark) \(imageUrl)" as NSString
    }
}

private struct Tint {
    let key: TintKey
    let colors: PageColors?
}

private final class SavedTint {
    let colors: PageColors

    init(_ colors: PageColors) {
        self.colors = colors
    }
}

@MainActor
private let savedTints: NSCache<NSString, SavedTint> = {
    let cache = NSCache<NSString, SavedTint>()
    cache.countLimit = 32
    return cache
}()
