import DesignSystem
@testable import EpisodeDetailUI
import SwiftUI
import UIKit
import XCTest

final class EpisodeLookContrastTest: XCTestCase {
    private let themes: [(String, TvManiacColorScheme)] = [("light", .light), ("dark", .dark)]

    func test_shouldKeepTextReadableOnTheBackgroundAndTheCardsGivenAWhiteOrABlackImage() {
        for (name, colors) in themes {
            for image in [Color.white, Color.black] {
                let background = blend(colors.background, EpisodeLook.pageCover, over: image)
                let card = blend(colors.surfaceVariant, EpisodeLook.cardFill, over: background)

                for text in [colors.onSurface, colors.onSurfaceVariant, colors.secondary] {
                    assertReadable(text, on: background, "\(name) background over \(image)")
                    assertReadable(text, on: card, "\(name) card over \(image)")
                }
            }
        }
    }

    func test_shouldKeepTheChosenPartOfThePickerReadable() {
        for (name, colors) in themes {
            let cell = blend(colors.onSurface, EpisodeLook.faintFill, over: colors.background)
            let chosen = blend(colors.accent, EpisodeLook.accentTint, over: cell)

            assertReadable(colors.accent, on: chosen, "\(name) chosen")
            assertReadable(colors.onSurfaceVariant, on: cell, "\(name) not chosen")
        }
    }

    private func blend(_ top: Color, _ opacity: Double, over bottom: Color) -> Color {
        let upper = components(top)
        let lower = components(bottom)
        let mixed = zip(upper, lower).map { opacity * $0 + (1 - opacity) * $1 }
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
