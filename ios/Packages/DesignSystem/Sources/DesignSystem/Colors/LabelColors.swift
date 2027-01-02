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
            ? LabelColors(container: Color(token: ColorTokens.labelGreenOnLightContainer), content: Color(token: ColorTokens.labelGreenOnLightContent))
            : LabelColors(container: Color(token: ColorTokens.labelGreenOnDarkContainer), content: Color(token: ColorTokens.labelGreenOnDarkContent))
    }

    var blueLabel: LabelColors {
        isLight
            ? LabelColors(container: Color(token: ColorTokens.labelBlueOnLightContainer), content: Color(token: ColorTokens.labelBlueOnLightContent))
            : LabelColors(container: Color(token: ColorTokens.labelBlueOnDarkContainer), content: Color(token: ColorTokens.labelBlueOnDarkContent))
    }

    var orangeLabel: LabelColors {
        isLight
            ? LabelColors(container: Color(token: ColorTokens.labelOrangeOnLightContainer), content: Color(token: ColorTokens.labelOrangeOnLightContent))
            : LabelColors(container: Color(token: ColorTokens.labelOrangeOnDarkContainer), content: Color(token: ColorTokens.labelOrangeOnDarkContent))
    }

    private var isLight: Bool {
        var white: CGFloat = 0
        UIColor(background).getWhite(&white, alpha: nil)
        return white > 0.5
    }
}
