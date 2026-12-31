import SettingsUI
import TvManiac

// MARK: - SettingsPage Mapping

public extension SettingsPage {
    func toRoute() -> SettingsPageRoute {
        if self == SettingsPage.appearance {
            return .appearance
        }
        if self == SettingsPage.behavior {
            return .behavior
        }
        if self == SettingsPage.notifications {
            return .notifications
        }
        if self == SettingsPage.privacy {
            return .privacy
        }
        if self == SettingsPage.info {
            return .info
        }
        if self == SettingsPage.licenses {
            return .licenses
        }
        if self == SettingsPage.account {
            return .account
        }
        if self == SettingsPage.layout {
            return .layout
        }
        if self == SettingsPage.discoverSections {
            return .discoverSections
        }
        if self == SettingsPage.posterStyle {
            return .posterStyle
        }
        if self == SettingsPage.episodeCardStyle {
            return .episodeCardStyle
        }
        if self == SettingsPage.backup {
            return .backup
        }
        if self == SettingsPage.widgetAppearance {
            return .widgetAppearance
        }
        return .root
    }
}

// MARK: - BackupRestoreSummary Mapping

public extension BackupRestoreSummary {
    func toContent() -> SettingsBackupSummaryContent {
        SettingsBackupSummaryContent(
            title: title,
            showsRestored: showsRestored,
            episodesRestored: episodesRestored,
            showsSkipped: showsSkipped,
            skippedShows: skippedShows.map { $0 },
            rewatchNotice: rewatchNotice
        )
    }
}

public extension SettingsSyncProvider {
    var logoAssetName: String {
        if self == SettingsSyncProvider.simkl {
            return "SimklMono"
        }
        return "TraktMono"
    }
}
