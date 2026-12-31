import Components
import DesignSystem
import SwiftUI

struct LayoutPageView: View {
    @Environment(\.appTheme) private var appTheme
    @Environment(\.settingsTags) private var tags
    private let toggles: [SettingsToggleItem]
    private let discoverSectionsItem: SettingsNavigationItem
    private let fontSizeItem: SettingsFontSizeItem
    private let posterStyleItem: SettingsNavigationItem
    private let episodeCardStyleItem: SettingsNavigationItem

    init(
        toggles: [SettingsToggleItem],
        discoverSectionsItem: SettingsNavigationItem,
        fontSizeItem: SettingsFontSizeItem,
        posterStyleItem: SettingsNavigationItem,
        episodeCardStyleItem: SettingsNavigationItem
    ) {
        self.toggles = toggles
        self.discoverSectionsItem = discoverSectionsItem
        self.fontSizeItem = fontSizeItem
        self.posterStyleItem = posterStyleItem
        self.episodeCardStyleItem = episodeCardStyleItem
    }

    var body: some View {
        VStack(alignment: .leading, spacing: appTheme.spacing.medium) {
            SettingsTogglesPageView(toggles: toggles)
            SettingsCard {
                SettingsNavigationRow(discoverSectionsItem)
                SettingsRowDivider()
                SettingsNavigationRow(posterStyleItem)
                SettingsRowDivider()
                SettingsNavigationRow(episodeCardStyleItem)
                    .testTag(tags.episodeCardStyleRow)
            }
            SettingsCard {
                SettingsFontSizeRow(fontSizeItem)
            }
        }
    }
}

#if DEBUG
    #Preview {
        LayoutPageView(
            toggles: SettingsPreviewSamples.layoutToggles,
            discoverSectionsItem: SettingsPreviewSamples.discoverSectionsNavItem,
            fontSizeItem: SettingsPreviewSamples.fontSizeItem,
            posterStyleItem: SettingsPreviewSamples.posterStyleNavItem,
            episodeCardStyleItem: SettingsPreviewSamples.episodeCardStyleNavItem
        )
        .padding()
        .appPreview()
    }
#endif
