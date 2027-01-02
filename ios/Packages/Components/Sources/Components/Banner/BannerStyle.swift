import DesignSystem
import SwiftUI

public enum BannerStyle {
    case error
    case warning
    case success
    case info
}

public extension BannerStyle {
    func backgroundColor(theme: TvManiacTheme) -> Color {
        switch self {
        case .error: theme.colors.error
        case .warning: StatusColors.warning
        case .info: StatusColors.info
        case .success: StatusColors.success
        }
    }
}
