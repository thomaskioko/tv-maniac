import SwiftUI

enum CatalogPage: String, CaseIterable, Identifiable {
    case colors = "Colors"
    case typography = "Typography"
    case spacing = "Spacing"
    case shapes = "Shapes"
    case sizes = "Sizes"
    case opacity = "Opacity"
    case motion = "Motion"
    case gradients = "Gradients"
    case shadows = "Shadows"
    case posterCard = "Poster Card"

    var id: Self {
        self
    }

    @ViewBuilder
    var content: some View {
        switch self {
        case .colors: ColorsPage()
        case .typography: TypographyPage()
        case .spacing: SpacingPage()
        case .shapes: ShapesPage()
        case .sizes: SizesPage()
        case .opacity: OpacityPage()
        case .motion: MotionPage()
        case .gradients: GradientsPage()
        case .shadows: ShadowsPage()
        case .posterCard: PosterCardPage()
        }
    }
}
