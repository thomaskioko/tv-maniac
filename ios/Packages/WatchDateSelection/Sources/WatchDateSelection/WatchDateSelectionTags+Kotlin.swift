import TvManiac
import WatchDateSelectionUI

extension WatchDateSelectionTags {
    static var kotlin: WatchDateSelectionTags {
        let tags = WatchDateSelectionTestTags.shared
        return WatchDateSelectionTags(
            close: tags.CLOSE,
            confirm: tags.CONFIRM,
            datePicker: tags.DATE_PICKER,
            pickerCancel: tags.PICKER_CANCEL,
            pickerConfirm: tags.PICKER_CONFIRM,
            option: { kind in
                switch kind {
                case .justNow: tags.JUST_NOW
                case .releaseDate: tags.RELEASE_DATE
                case .sameAsPrevious: tags.SAME_AS_PREVIOUS
                case .unknown: tags.UNKNOWN_DATE
                case .picked: tags.OTHER_DATE
                }
            }
        )
    }
}
