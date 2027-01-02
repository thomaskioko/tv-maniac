import DesignSystem
import SwiftUI

struct ShapesPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        PageColumn {
            ForEach(shapes, id: \.name) { name, radius in
                EntryRow(name, value: radius.points) {
                    RoundedRectangle(cornerRadius: radius)
                        .fill(theme.colors.accent)
                        .frame(width: TvManiacControlSize.large, height: TvManiacControlSize.large)
                }
            }
        }
    }

    private var shapes: [(name: String, radius: CGFloat)] {
        let shapes = theme.shapes
        return [
            ("small", shapes.small),
            ("medium", shapes.medium),
            ("large", shapes.large),
            ("extraLarge", shapes.extraLarge),
            ("full", TvManiacShapeScheme.full),
        ]
    }
}

#Preview {
    ScrollView {
        ShapesPage()
    }
    .appPreview()
}
