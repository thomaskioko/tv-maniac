import SettingsUI
import TvManiac

extension SettingsTags {
    static var kotlin: SettingsTags {
        let tags = SettingsTestTags.shared
        return SettingsTags(
            backButton: tags.BACK_BUTTON_TEST_TAG,
            infoVersion: tags.INFO_VERSION_TEXT_TEST_TAG,
            infoChangeLogRow: tags.INFO_CHANGE_LOG_ROW_TEST_TAG,
            backupLocationRow: tags.AUTO_BACKUP_LOCATION_ROW_TEST_TAG,
            backupFileNameRow: tags.BACKUP_FILE_NAME_ROW_TEST_TAG,
            autoBackupToggle: tags.AUTO_BACKUP_TOGGLE_TEST_TAG,
            autoBackupNowRow: tags.AUTO_BACKUP_NOW_ROW_TEST_TAG,
            episodeCardStyleRow: tags.EPISODE_CARD_STYLE_ROW_TEST_TAG,
            rootRow: { route in
                switch route {
                case .appearance: tags.GENERAL_APPEARANCE_ROW_TEST_TAG
                case .layout: tags.GENERAL_LAYOUT_ROW_TEST_TAG
                case .behavior: tags.GENERAL_BEHAVIOR_ROW_TEST_TAG
                case .notifications: tags.GENERAL_NOTIFICATIONS_ROW_TEST_TAG
                case .privacy: tags.GENERAL_PRIVACY_ROW_TEST_TAG
                case .info: tags.ABOUT_INFO_ROW_TEST_TAG
                case .licenses: tags.ABOUT_LICENSES_ROW_TEST_TAG
                case .account: tags.ACCOUNT_TRAKT_ROW_TEST_TAG
                default: nil
                }
            },
            toggle: { id in
                switch id {
                case "quick-rate": tags.QUICK_RATE_TOGGLE_TEST_TAG
                case "whats-new": tags.WHATS_NEW_TOGGLE_TEST_TAG
                default: nil
                }
            },
            imageQualityChip: { tags.imageQualityChip(name: $0) },
            autoBackupScheduleChip: { tags.autoBackupScheduleChip(name: $0) },
            episodeCardStyleChip: { tags.episodeCardStyleChip(name: $0) }
        )
    }
}
