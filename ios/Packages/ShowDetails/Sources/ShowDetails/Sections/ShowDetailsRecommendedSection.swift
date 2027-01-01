import Components
import DesignSystem
import Models
import ShowDetailsUI
import SwiftUI
import TvManiacKit

struct ShowDetailsRecommendedSection: View {
    private let presenter: ShowDetailsRecommendedPresenter
    @StateValue private var state: ShowDetailsRecommendedState

    init(presenter: ShowDetailsRecommendedPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        HorizontalShowContentView(
            title: String(.title_recommended),
            cardStyle: .backdrop,
            items: Array(state.recommendedShows).map { $0.toSwift() },
            onClick: { id in
                presenter.dispatch(action: ShowDetailsRecommendedShowClicked(showId: id))
            }
        )
    }
}
