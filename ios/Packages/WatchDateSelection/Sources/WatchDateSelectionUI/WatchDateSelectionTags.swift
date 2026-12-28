import SwiftUI

public struct WatchDateSelectionTags {
    let close: String?
    let confirm: String?
    let datePicker: String?
    let pickerCancel: String?
    let pickerConfirm: String?
    let option: (WatchDateOptionRowModel.Kind) -> String?

    public init(
        close: String?,
        confirm: String?,
        datePicker: String?,
        pickerCancel: String?,
        pickerConfirm: String?,
        option: @escaping (WatchDateOptionRowModel.Kind) -> String?
    ) {
        self.close = close
        self.confirm = confirm
        self.datePicker = datePicker
        self.pickerCancel = pickerCancel
        self.pickerConfirm = pickerConfirm
        self.option = option
    }

    static let none = WatchDateSelectionTags(
        close: nil,
        confirm: nil,
        datePicker: nil,
        pickerCancel: nil,
        pickerConfirm: nil,
        option: { _ in nil }
    )
}

public extension EnvironmentValues {
    @Entry var watchDateSelectionTags: WatchDateSelectionTags = .none
}
