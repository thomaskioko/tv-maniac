import Components
import DesignSystem
import Models
import ShowDetailsUI
import SwiftUI
import TvManiacKit

struct ShowDetailsTrailersSection: View {
    private let presenter: ShowDetailsTrailersPresenter
    @StateValue private var state: ShowDetailsTrailersState
    @State private var toast: Toast?

    init(presenter: ShowDetailsTrailersPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    var body: some View {
        let trailers = Array(state.trailersList).map { $0.toSwift() }
        TrailerListView(
            title: state.title,
            seeAllLabel: String(.btn_see_all),
            trailers: trailers,
            openInYouTube: state.hasWebViewInstalled,
            onMoreClicked: {
                if let id = trailers.first?.showId {
                    presenter.dispatch(action: ShowDetailsWatchTrailerClicked(id: id))
                }
            },
            onError: { _ in
                toast = Toast(
                    type: .error,
                    title: String(.label_error),
                    message: String(.error_play_trailer),
                    duration: 3.5
                )
            }
        )
        .toastView(toast: $toast)
    }
}
