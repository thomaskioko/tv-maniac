import MyShowsUI
import TvManiac
import TvManiacKit

extension MyShowsSortOption {
    func toSwift() -> MyShowsSortOptionsSheet.Option {
        .init(id: name, label: label)
    }

    private var label: String {
        if self == MyShowsSortOption.addedasc {
            return String(.label_library_sort_added_asc)
        }
        if self == MyShowsSortOption.releaseddesc {
            return String(.label_library_sort_released_desc)
        }
        if self == MyShowsSortOption.releasedasc {
            return String(.label_library_sort_released_asc)
        }
        if self == MyShowsSortOption.titleasc {
            return String(.label_library_sort_title_asc)
        }
        if self == MyShowsSortOption.titledesc {
            return String(.label_library_sort_title_desc)
        }
        return String(.label_library_sort_added_desc)
    }
}
