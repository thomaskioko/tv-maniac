import DesignSystem
import SwiftUI

struct OpacityPage: View {
    @Environment(\.appTheme) private var theme

    var body: some View {
        PageColumn {
            ForEach(steps, id: \.name) { name, opacity in
                EntryRow(name, value: opacity.label) {
                    SamplePicture(width: ImageDimens.compactThumbnailWidth(.compact))
                        .overlay(theme.colors.scrim.opacity(opacity))
                }
            }
        }
    }

    private let steps: [(name: String, opacity: Double)] = [
        ("faint", TvManiacOpacity.faint),
        ("light", TvManiacOpacity.light),
        ("half", TvManiacOpacity.half),
        ("muted", TvManiacOpacity.muted),
        ("strong", TvManiacOpacity.strong),
        ("heavy", TvManiacOpacity.heavy),
    ]
}

#Preview {
    ScrollView {
        OpacityPage()
    }
    .appPreview()
}
