import DesignSystem
import SwiftUI

struct EpisodeSectionTitle: View {
    @Environment(\.appTheme) private var theme

    let title: String

    var body: some View {
        Text(title)
            .textStyle(theme.typography.titleMedium)
            .foregroundStyle(.appOnSurface)
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityAddTraits(.isHeader)
    }
}

#if DEBUG
    #Preview {
        EpisodeSectionTitle(title: EpisodeDetailsLabels.preview.watchHistory)
    }
#endif
