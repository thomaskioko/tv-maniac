import SwiftUI
import UIKit

public struct LabelColors: Equatable {
    public let container: Color
    public let content: Color

    public init(container: Color, content: Color) {
        self.container = container
        self.content = content
    }
}

public extension TvManiacColorScheme {
    var greenLabel: LabelColors {
        isLight
            ? LabelColors(container: Color(hex: "D7F2DF"), content: Color(hex: "0B6B2E"))
            : LabelColors(container: Color(hex: "1E4A2C"), content: Color(hex: "8BE3A4"))
    }

    var blueLabel: LabelColors {
        isLight
            ? LabelColors(container: Color(hex: "DCE8FF"), content: Color(hex: "1747B5"))
            : LabelColors(container: Color(hex: "233F70"), content: Color(hex: "A9C7FF"))
    }

    var orangeLabel: LabelColors {
        isLight
            ? LabelColors(container: Color(hex: "FFE6D1"), content: Color(hex: "8F3D00"))
            : LabelColors(container: Color(hex: "5A3413"), content: Color(hex: "FFC08A"))
    }

    private var isLight: Bool {
        var white: CGFloat = 0
        UIColor(background).getWhite(&white, alpha: nil)
        return white > 0.5
    }
}
