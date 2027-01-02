import DesignSystem
import SwiftUI

struct GradientsPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        PageColumn {
            gradient("image", stops: TvManiacGradient.imageStops, fill: TvManiacGradient.image(theme.colors.scrim))
            gradient("posterWall", stops: TvManiacGradient.posterWallStops, fill: TvManiacGradient.posterWall(theme.colors.scrim))
            gradient("collage", stops: TvManiacGradient.collageStops, fill: TvManiacGradient.collage(theme.colors.scrim))
        }
    }

    private func gradient(_ name: String, stops: [TvManiacGradient.Stop], fill: LinearGradient) -> some View {
        EntryRow(name, value: stops.map { "\($0.opacity.label) at \($0.position.label)" }.joined(separator: "\n")) {
            SamplePicture(width: ImageDimens.posterWidth(.compact))
                .overlay(fill)
        }
    }
}

#Preview {
    ScrollView {
        GradientsPage()
    }
    .appPreview()
}
