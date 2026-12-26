import Components
import DesignSystem
import SnapshotTestingLib
import SwiftUI
@testable import WatchDateSelectionUI
import XCTest

class WatchDateSelectionContentTest: SnapshotTestCase {
    func test_WatchDateSelectionContent_Default() {
        let view = makeSheet()
        view.assertSnapshot(layout: .defaultDevice, testName: "WatchDateSelectionContent_Default")
    }

    func test_WatchDateSelectionContent_ReleaseDateDisabled() {
        let view = makeSheet(options: [justNow, disabledAirDate, unknownDate, pickDate])
        view.assertSnapshot(layout: .defaultDevice, testName: "WatchDateSelectionContent_ReleaseDateDisabled")
    }

    func test_WatchDateSelectionContent_PickedDate() {
        let view = makeSheet(options: [justNow, airDate, sameAsPrevious, unknownDate, pickedDate], selected: .picked)
        view.assertSnapshot(layout: .defaultDevice, testName: "WatchDateSelectionContent_PickedDate")
    }

    func test_WatchDateSelectionContent_EditWithDate() {
        let view = makeSheet(title: "Change watched date", currentWatchedAtLabel: "12 Jan 2026, 20:30")
        view.assertSnapshot(layout: .defaultDevice, testName: "WatchDateSelectionContent_EditWithDate")
    }

    func test_WatchDateSelectionContent_EditWithUnknownDate() {
        let view = makeSheet(title: "Change watched date", currentWatchedAtLabel: "A long time ago")
        view.assertSnapshot(layout: .defaultDevice, testName: "WatchDateSelectionContent_EditWithUnknownDate")
    }

    func test_WatchDateSelectionContent_Season() {
        let view = makeSheet(
            subtitle: "The Terminal List · 4 Episodes",
            options: [justNow, seasonAirDate, unknownDate, pickDate],
            confirmLabel: "Mark 4 episodes watched"
        )
        view.assertSnapshot(layout: .defaultDevice, testName: "WatchDateSelectionContent_Season")
    }

    func test_WatchDateSelectionContent_DatePicker() throws {
        let date = try XCTUnwrap(Calendar.current.date(from: DateComponents(year: 2025, month: 8, day: 12, hour: 19, minute: 45)))
        let view = makeSheet(pickerDate: date)
            .environment(\.locale, Locale(identifier: "en_GB"))
        view.assertSnapshot(layout: .defaultDevice, testName: "WatchDateSelectionContent_DatePicker")
    }

    func test_WatchDateSelectionContent_Error() {
        let view = makeSheet(toast: Toast(type: .error, title: "Error", message: "Something went wrong. Please try again."))
        view.assertSnapshot(layout: .defaultDevice, testName: "WatchDateSelectionContent_Error")
    }

    private func makeSheet(
        title: String = "When did you watch?",
        subtitle: String = "Slow Horses · S02E02",
        currentWatchedAtLabel: String? = nil,
        options: [WatchDateOptionRowModel]? = nil,
        selected: WatchDateOptionRowModel.Kind = .justNow,
        confirmLabel: String = "Mark watched",
        pickerDate: Date? = nil,
        toast: Toast? = nil
    ) -> some View {
        let content = WatchDateSelectionContent(
            title: title,
            subtitle: subtitle,
            currentWatchedAtLabel: currentWatchedAtLabel,
            options: options ?? [justNow, airDate, sameAsPrevious, unknownDate, pickDate],
            selected: selected,
            confirmLabel: confirmLabel,
            dismissLabel: "Dismiss",
            notSelectedLabel: "Not selected",
            pickerConfirmLabel: "OK",
            pickerCancelLabel: "Cancel",
            toast: .constant(toast),
            onOptionSelected: { _ in },
            onDatePicked: { _ in },
            onConfirm: {},
            onDismiss: {}
        )
        return (pickerDate.map(content.pickingDate) ?? content)
            .appPreview()
    }

    private let justNow = WatchDateOptionRowModel(kind: .justNow, label: "Just now", detail: "16 Aug 2026, 20:30")
    private let airDate = WatchDateOptionRowModel(kind: .releaseDate, label: "Air date", detail: "1 Apr 2022, 21:00")
    private let disabledAirDate = WatchDateOptionRowModel(kind: .releaseDate, label: "Air date", isEnabled: false)
    private let seasonAirDate = WatchDateOptionRowModel(kind: .releaseDate, label: "Air date")
    private let sameAsPrevious = WatchDateOptionRowModel(
        kind: .sameAsPrevious,
        label: "Same time as S02E01",
        detail: "15 Aug 2026, 22:10"
    )
    private let unknownDate = WatchDateOptionRowModel(kind: .unknown, label: "Very long time ago", detail: "I don't remember")
    private let pickDate = WatchDateOptionRowModel(kind: .picked, label: "Pick a date & time")
    private let pickedDate = WatchDateOptionRowModel(kind: .picked, label: "Pick a date & time", detail: "12 Aug 2026, 19:45")
}
