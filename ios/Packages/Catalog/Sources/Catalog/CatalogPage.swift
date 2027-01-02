import SwiftUI

enum CatalogPage: String, CaseIterable, Identifiable {
    case colors = "Colors"

    var id: Self {
        self
    }

    @ViewBuilder
    var content: some View {
        switch self {
        case .colors: ColorsPage()
        }
    }
}
