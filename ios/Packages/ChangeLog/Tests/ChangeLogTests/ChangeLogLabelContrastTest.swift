@testable import ChangeLogUI
import DesignSystem
import SwiftUI
import UIKit
import XCTest

final class ChangeLogLabelContrastTest: XCTestCase {
    private let lightThemes: [(String, TvManiacTheme)] = [("light", LightTheme()), ("autumn", AutumnTheme())]
    private let darkThemes: [(String, TvManiacTheme)] = [
        ("dark", DarkTheme()),
        ("terminal", TerminalTheme()),
        ("aqua", AquaTheme()),
        ("amber", AmberTheme()),
        ("snow", SnowTheme()),
        ("crimson", CrimsonTheme()),
    ]
    private let kinds: [ChangeLogScreen.Kind] = [.new, .improved, .fixed]

    func test_should_give_each_label_a_readable_text_given_any_theme() {
        for (name, theme) in lightThemes + darkThemes {
            for kind in kinds {
                let label = kind.labelColors(in: theme.colors)
                let values = [luminance(label.content), luminance(label.container)].sorted()
                let ratio = (values[1] + 0.05) / (values[0] + 0.05)
                XCTAssertGreaterThanOrEqual(ratio, 4.5, "\(kind) in \(name) has \(ratio).")
            }
        }
    }

    func test_should_give_the_labels_pale_colors_only_given_a_light_background() {
        for kind in kinds {
            for (name, theme) in lightThemes {
                XCTAssertGreaterThan(luminance(kind.labelColors(in: theme.colors).container), 0.5, "\(kind) in \(name)")
            }
            for (name, theme) in darkThemes {
                XCTAssertLessThan(luminance(kind.labelColors(in: theme.colors).container), 0.5, "\(kind) in \(name)")
            }
        }
    }

    private func luminance(_ color: Color) -> Double {
        var red: CGFloat = 0
        var green: CGFloat = 0
        var blue: CGFloat = 0
        UIColor(color).getRed(&red, green: &green, blue: &blue, alpha: nil)
        let linear = [red, green, blue].map(Double.init).map { $0 <= 0.04045 ? $0 / 12.92 : pow(($0 + 0.055) / 1.055, 2.4) }
        return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2]
    }
}
