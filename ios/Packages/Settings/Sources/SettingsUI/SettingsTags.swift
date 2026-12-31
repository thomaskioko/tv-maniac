import SwiftUI

public struct SettingsTags {
    let backButton: String?
    let infoVersion: String?
    let infoWhatsNewRow: String?
    let backupLocationRow: String?
    let backupFileNameRow: String?
    let autoBackupToggle: String?
    let autoBackupNowRow: String?
    let rootRow: (SettingsPageRoute) -> String?
    let toggle: (String) -> String?
    let imageQualityChip: (String) -> String?
    let autoBackupScheduleChip: (String) -> String?

    public init(
        backButton: String?,
        infoVersion: String?,
        infoWhatsNewRow: String?,
        backupLocationRow: String?,
        backupFileNameRow: String?,
        autoBackupToggle: String?,
        autoBackupNowRow: String?,
        rootRow: @escaping (SettingsPageRoute) -> String?,
        toggle: @escaping (String) -> String?,
        imageQualityChip: @escaping (String) -> String?,
        autoBackupScheduleChip: @escaping (String) -> String?
    ) {
        self.backButton = backButton
        self.infoVersion = infoVersion
        self.infoWhatsNewRow = infoWhatsNewRow
        self.backupLocationRow = backupLocationRow
        self.backupFileNameRow = backupFileNameRow
        self.autoBackupToggle = autoBackupToggle
        self.autoBackupNowRow = autoBackupNowRow
        self.rootRow = rootRow
        self.toggle = toggle
        self.imageQualityChip = imageQualityChip
        self.autoBackupScheduleChip = autoBackupScheduleChip
    }

    static let none = SettingsTags(
        backButton: nil,
        infoVersion: nil,
        infoWhatsNewRow: nil,
        backupLocationRow: nil,
        backupFileNameRow: nil,
        autoBackupToggle: nil,
        autoBackupNowRow: nil,
        rootRow: { _ in nil },
        toggle: { _ in nil },
        imageQualityChip: { _ in nil },
        autoBackupScheduleChip: { _ in nil }
    )
}

public extension EnvironmentValues {
    @Entry var settingsTags: SettingsTags = .none
}
