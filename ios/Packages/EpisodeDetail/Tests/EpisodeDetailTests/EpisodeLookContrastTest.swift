import DesignSystem
@testable import EpisodeDetailUI
import SwiftUI
import UIKit
import XCTest

final class EpisodeLookContrastTest: XCTestCase {
    private let themes: [(String, TvManiacTheme)] = [("light", LightTheme()), ("dark", DarkTheme())]

    func test_shouldKeepTextReadableOnTheBackgroundAndTheCardsGivenAWhiteOrABlackImage() {
        for (name, theme) in themes {
            let colors = theme.colors
            for image in [Color.white, Color.black] {
                let background = blend(EpisodeLook.pageCover(for: theme), over: image)
                let card = blend(colors.surfaceVariant.opacity(EpisodeLook.cardFill), over: background)

                for text in [colors.onSurface, colors.onSurfaceVariant, colors.secondary, EpisodeLook.mutedText(for: theme)] {
                    assertReadable(blend(text, over: background), on: background, "\(name) background over \(image)")
                    assertReadable(blend(text, over: card), on: card, "\(name) card over \(image)")
                }
            }
        }
    }

    func test_shouldKeepTheChosenPartOfThePickerReadable() {
        for (name, theme) in themes {
            let colors = theme.colors
            let cell = blend(colors.onSurface.opacity(EpisodeLook.faintFill), over: colors.background)
            let chosen = blend(colors.accent.opacity(EpisodeLook.accentTint), over: cell)

            assertReadable(colors.accent, on: chosen, "\(name) chosen")
            assertReadable(colors.onSurfaceVariant, on: cell, "\(name) not chosen")
        }
    }

    private func blend(_ top: Color, over bottom: Color) -> Color {
        var alpha: CGFloat = 0
        UIColor(top).getRed(nil, green: nil, blue: nil, alpha: &alpha)
        let mixed = zip(components(top), components(bottom)).map { Double(alpha) * $0 + (1 - Double(alpha)) * $1 }
        return Color(red: mixed[0], green: mixed[1], blue: mixed[2])
    }

    private func components(_ color: Color) -> [Double] {
        var red: CGFloat = 0
        var green: CGFloat = 0
        var blue: CGFloat = 0
        UIColor(color).getRed(&red, green: &green, blue: &blue, alpha: nil)
        return [red, green, blue].map(Double.init)
    }

    private func luminance(_ color: Color) -> Double {
        let linear = components(color).map { $0 <= 0.04045 ? $0 / 12.92 : pow(($0 + 0.055) / 1.055, 2.4) }
        return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2]
    }

    private func assertReadable(_ text: Color, on background: Color, _ place: String, file: StaticString = #filePath, line: UInt = #line) {
        let values = [luminance(text), luminance(background)].sorted()
        let ratio = (values[1] + 0.05) / (values[0] + 0.05)
        XCTAssertGreaterThanOrEqual(ratio, 4.5, "\(text) on \(place) has \(ratio).", file: file, line: line)
    }
}
