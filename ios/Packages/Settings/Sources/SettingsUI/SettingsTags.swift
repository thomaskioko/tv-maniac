import SwiftUI

public struct SettingsTags {
    let backButton: String?
    let infoVersion: String?
    let infoChangeLogRow: String?
    let backupLocationRow: String?
    let backupFileNameRow: String?
    let autoBackupToggle: String?
    let autoBackupNowRow: String?
    let episodeCardStyleRow: String?
    let rootRow: (SettingsPageRoute) -> String?
    let toggle: (String) -> String?
    let imageQualityChip: (String) -> String?
    let autoBackupScheduleChip: (String) -> String?
    let episodeCardStyleChip: (String) -> String?

    public init(
        backButton: String?,
        infoVersion: String?,
        infoChangeLogRow: String?,
        backupLocationRow: String?,
        backupFileNameRow: String?,
        autoBackupToggle: String?,
        autoBackupNowRow: String?,
        episodeCardStyleRow: String?,
        rootRow: @escaping (SettingsPageRoute) -> String?,
        toggle: @escaping (String) -> String?,
        imageQualityChip: @escaping (String) -> String?,
        autoBackupScheduleChip: @escaping (String) -> String?,
        episodeCardStyleChip: @escaping (String) -> String?
    ) {
        self.backButton = backButton
        self.infoVersion = infoVersion
        self.infoChangeLogRow = infoChangeLogRow
        self.backupLocationRow = backupLocationRow
        self.backupFileNameRow = backupFileNameRow
        self.autoBackupToggle = autoBackupToggle
        self.autoBackupNowRow = autoBackupNowRow
        self.episodeCardStyleRow = episodeCardStyleRow
        self.rootRow = rootRow
        self.toggle = toggle
        self.imageQualityChip = imageQualityChip
        self.autoBackupScheduleChip = autoBackupScheduleChip
        self.episodeCardStyleChip = episodeCardStyleChip
    }

    static let none = SettingsTags(
        backButton: nil,
        infoVersion: nil,
        infoChangeLogRow: nil,
        backupLocationRow: nil,
        backupFileNameRow: nil,
        autoBackupToggle: nil,
        autoBackupNowRow: nil,
        episodeCardStyleRow: nil,
        rootRow: { _ in nil },
        toggle: { _ in nil },
        imageQualityChip: { _ in nil },
        autoBackupScheduleChip: { _ in nil },
        episodeCardStyleChip: { _ in nil }
    )
}

public extension EnvironmentValues {
    @Entry var settingsTags: SettingsTags = .none
}
