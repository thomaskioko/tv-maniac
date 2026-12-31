import Components
import DesignSystem
import Models
import SwiftUI

public struct SettingsScreen<Theme: ThemeItem>: View {
    public struct State {
        public let isLoading: Bool
        public let rootTitle: String
        public let currentPage: SettingsPageRoute
        public let rootSections: [SettingsRootSection]
        public let themeItem: SettingsThemeItem<Theme>
        public let imageQualityItem: SettingsImageQualityItem
        public let layoutToggles: [SettingsToggleItem]
        public let fontSizeItem: SettingsFontSizeItem
        public let discoverSectionsNavItem: SettingsNavigationItem
        public let discoverSectionToggles: [SettingsToggleItem]
        public let posterStyleNavItem: SettingsNavigationItem
        public let posterStyleItem: SettingsPosterStyleItem
        public let episodeCardStyleNavItem: SettingsNavigationItem
        public let episodeCardStyleItem: SettingsEpisodeCardStyleItem
        public let behaviorToggles: [SettingsToggleItem]
        public let notificationToggles: [SettingsToggleItem]
        public let privacyToggles: [SettingsToggleItem]
        public let privacyLinks: [SettingsNavigationItem]
        public let infoContent: SettingsInfoContent
        public let licenseSections: [SettingsLicenseSection]
        public let accountContent: SettingsAccountContent
        public let backupContent: SettingsBackupContent
        public let widgetAppearanceItem: SettingsWidgetAppearanceItem

        public init(
            isLoading: Bool,
            rootTitle: String,
            currentPage: SettingsPageRoute,
            rootSections: [SettingsRootSection],
            themeItem: SettingsThemeItem<Theme>,
            imageQualityItem: SettingsImageQualityItem,
            layoutToggles: [SettingsToggleItem],
            fontSizeItem: SettingsFontSizeItem,
            discoverSectionsNavItem: SettingsNavigationItem,
            discoverSectionToggles: [SettingsToggleItem],
            posterStyleNavItem: SettingsNavigationItem,
            posterStyleItem: SettingsPosterStyleItem,
            episodeCardStyleNavItem: SettingsNavigationItem,
            episodeCardStyleItem: SettingsEpisodeCardStyleItem,
            behaviorToggles: [SettingsToggleItem],
            notificationToggles: [SettingsToggleItem],
            privacyToggles: [SettingsToggleItem],
            privacyLinks: [SettingsNavigationItem],
            infoContent: SettingsInfoContent,
            licenseSections: [SettingsLicenseSection],
            accountContent: SettingsAccountContent,
            backupContent: SettingsBackupContent,
            widgetAppearanceItem: SettingsWidgetAppearanceItem
        ) {
            self.isLoading = isLoading
            self.rootTitle = rootTitle
            self.currentPage = currentPage
            self.rootSections = rootSections
            self.themeItem = themeItem
            self.imageQualityItem = imageQualityItem
            self.layoutToggles = layoutToggles
            self.fontSizeItem = fontSizeItem
            self.discoverSectionsNavItem = discoverSectionsNavItem
            self.discoverSectionToggles = discoverSectionToggles
            self.posterStyleNavItem = posterStyleNavItem
            self.posterStyleItem = posterStyleItem
            self.episodeCardStyleNavItem = episodeCardStyleNavItem
            self.episodeCardStyleItem = episodeCardStyleItem
            self.behaviorToggles = behaviorToggles
            self.notificationToggles = notificationToggles
            self.privacyToggles = privacyToggles
            self.privacyLinks = privacyLinks
            self.infoContent = infoContent
            self.licenseSections = licenseSections
            self.accountContent = accountContent
            self.backupContent = backupContent
            self.widgetAppearanceItem = widgetAppearanceItem
        }
    }

    @Environment(\.appTheme) private var appTheme
    @Environment(\.settingsTags) private var tags

    private let state: State
    private let onBack: () -> Void

    public init(
        state: State,
        onBack: @escaping () -> Void
    ) {
        self.state = state
        self.onBack = onBack
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                if state.isLoading {
                    SettingsLoadingUI()
                } else {
                    pageBody(for: state.currentPage)
                }
                Spacer().frame(height: appTheme.spacing.xLarge)
            }
            .padding(.horizontal, appTheme.spacing.medium)
        }
        .scrollContentBackground(.hidden)
        .background(appTheme.colors.background)
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(true)
        .swipeBackGesture(handledByPresenter: true, onSwipe: onBack)
        .navigationTitle(toolbarTitle(state.currentPage))
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button(action: onBack) {
                    Image(systemName: "chevron.left")
                }
                .tint(appTheme.colors.onSurface)
                .testTag(tags.backButton)
            }
        }
    }

    @ViewBuilder
    private func pageBody(for page: SettingsPageRoute) -> some View {
        switch page {
        case .root:
            SettingsRootContentView(sections: state.rootSections)
        case .appearance:
            AppearancePageView(themeItem: state.themeItem, imageQualityItem: state.imageQualityItem)
        case .behavior:
            SettingsTogglesPageView(toggles: state.behaviorToggles)
        case .notifications:
            SettingsTogglesPageView(toggles: state.notificationToggles)
        case .privacy:
            PrivacyPageView(toggles: state.privacyToggles, links: state.privacyLinks)
        case .info:
            InfoPageView(content: state.infoContent)
        case .licenses:
            LicensesPageView(sections: state.licenseSections)
        case .account:
            AccountPageView(content: state.accountContent)
        case .layout:
            LayoutPageView(
                toggles: state.layoutToggles,
                discoverSectionsItem: state.discoverSectionsNavItem,
                fontSizeItem: state.fontSizeItem,
                posterStyleItem: state.posterStyleNavItem,
                episodeCardStyleItem: state.episodeCardStyleNavItem
            )
        case .discoverSections:
            DiscoverSectionsPageView(toggles: state.discoverSectionToggles)
        case .posterStyle:
            PosterStylePageView(item: state.posterStyleItem)
        case .episodeCardStyle:
            EpisodeCardStylePageView(item: state.episodeCardStyleItem)
        case .widgetAppearance:
            WidgetAppearancePageView(item: state.widgetAppearanceItem)
        case .backup:
            BackupPageView(content: state.backupContent)
        }
    }

    private func toolbarTitle(_ page: SettingsPageRoute) -> String {
        page == .root ? state.rootTitle : title(for: page)
    }

    private func title(for route: SettingsPageRoute) -> String {
        if route == .discoverSections {
            return state.discoverSectionsNavItem.title
        }
        if route == .posterStyle {
            return state.posterStyleNavItem.title
        }
        if route == .episodeCardStyle {
            return state.episodeCardStyleNavItem.title
        }
        for section in state.rootSections {
            if let item = section.items.first(where: { $0.id == route.rawValue }) {
                return item.title
            }
        }
        return state.rootTitle
    }
}
