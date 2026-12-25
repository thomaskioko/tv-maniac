import Components
import DesignSystem
import Models
import ShowDetailsUI
import SwiftUI
import TvManiacKit

struct ShowDetailsCastSection: View {
    private let presenter: ShowDetailsCastPresenter
    @StateValue private var state: ShowDetailsCastState

    init(presenter: ShowDetailsCastPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        CastListView(
            title: String(.title_casts),
            casts: Array(state.castsList).map { $0.toSwift() }
        )
    }
}
