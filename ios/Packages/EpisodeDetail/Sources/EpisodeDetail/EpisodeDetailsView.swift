import Components
import DesignSystem
import EpisodeDetailUI
import SwiftUI
import TvManiac
import TvManiacKit

public struct EpisodeDetailsView: View {
    private let presenter: EpisodeDetailsPresenter
    @StateValue private var state: EpisodeDetailsState
    @State private var toast: Toast?

    public init(presenter: EpisodeDetailsPresenter) {
        self.presenter = presenter
        _state = .init(presenter.stateValue)
    }

    public var body: some View {
        EpisodeDetailsScreen(state: screenState, tags: tags, toast: $toast, onAction: dispatch)
            .screenTag(EpisodeDetailsTestTags.shared.SCREEN_TEST_TAG)
            .showToast($toast, for: state.message) { id in
                presenter.dispatch(action: EpisodeDetailsActionMessageShown(id: id))
            }
            .alert(
                state.removeWatchConfirmation?.title ?? "",
                isPresented: Binding(
                    get: { state.removeWatchConfirmation != nil },
                    set: { isPresented in
                        if !isPresented {
                            presenter.dispatch(action: EpisodeDetailsActionRemoveWatchDismissed())
                        }
                    }
                )
            ) {
                if let confirmation = state.removeWatchConfirmation {
                    Button(confirmation.confirmLabel, role: .destructive) {
                        presenter.dispatch(action: EpisodeDetailsActionRemoveWatchConfirmed())
                    }
                    Button(confirmation.dismissLabel, role: .cancel) {
                        presenter.dispatch(action: EpisodeDetailsActionRemoveWatchDismissed())
                    }
                }
            } message: {
                Text(state.removeWatchConfirmation?.message ?? "")
            }
    }

    private var screenState: EpisodeDetailsScreen.State {
        EpisodeDetailsScreen.State(
            isLoading: state.isLoading,
            loadError: state.loadError,
            showName: state.showName,
            selectedEpisodeId: state.selectedEpisodeId,
            episodes: state.episodes.map { EpisodePage(id: $0.id, imageUrl: $0.imageUrl) },
            episode: state.episode.map { episode in
                EpisodeDetailsEpisode(
                    code: episode.code,
                    title: episode.title,
                    rating: episode.rating as? Double,
                    airDate: episode.airDate,
                    runtime: episode.runtime,
                    overview: episode.overview,
                    isWatched: episode.isWatched,
                    userRating: episode.userRating as? Int,
                    isUpdating: episode.isUpdating,
                    watchedDescription: String(.label_episode_watched_without_name, parameter: episode.code)
                )
            },
            watchHistory: state.watchHistory.map {
                EpisodeWatch(id: $0.id, label: $0.label, date: $0.date, canChangeDate: $0.canChangeDate)
            },
            canWatchAgain: state.canWatchAgain,
            cast: state.cast.map(credit),
            crew: state.crew.map(credit),
            seasonLink: state.seasonLink,
            adjacentSeason: state.adjacentSeason?.label,
            labels: EpisodeDetailUI.EpisodeDetailsLabels(
                back: state.labels.back,
                toggleWatched: state.labels.toggleWatched,
                rate: state.labels.rate,
                votes: state.labels.votes,
                watchHistory: state.labels.watchHistory,
                watchAgain: state.labels.watchAgain,
                changeDate: state.labels.changeDate,
                removeFromHistory: state.labels.removeFromHistory,
                more: state.labels.more,
                about: state.labels.about,
                cast: state.labels.cast,
                crew: state.labels.crew,
                retry: state.labels.retry
            )
        )
    }

    private var tags: EpisodeDetailsTags {
        let tags = EpisodeDetailsTestTags.shared
        return EpisodeDetailsTags(
            backButton: tags.BACK_BUTTON_TEST_TAG,
            showTitle: tags.SHOW_TITLE_TEST_TAG,
            imageRow: tags.IMAGE_PAGER_TEST_TAG,
            title: tags.TITLE_TEST_TAG,
            checkButton: tags.CHECK_BUTTON_TEST_TAG,
            watchMenuButton: { tags.watchMenuButton(watchId: $0) }
        )
    }

    private func credit(_ model: EpisodeCreditModel) -> EpisodeCredit {
        EpisodeCredit(id: model.id, name: model.name, role: model.role, profileUrl: model.profileUrl)
    }

    private func dispatch(_ action: EpisodeDetailsScreenAction) {
        presenter.dispatch(action: kotlinAction(for: action))
    }

    private func kotlinAction(for action: EpisodeDetailsScreenAction) -> EpisodeDetailsAction {
        switch action {
        case .back: EpisodeDetailsActionBackClicked()
        case .showTapped: EpisodeDetailsActionShowClicked()
        case let .episodeSelected(id): EpisodeDetailsActionEpisodeSelected(id: id)
        case .checkTapped: EpisodeDetailsActionCheckClicked()
        case .checkHeld: EpisodeDetailsActionCheckHeld()
        case .rateTapped: EpisodeDetailsActionRatingClicked()
        case .changeDate: EpisodeDetailsActionChangeDateClicked()
        case .removeWatch: EpisodeDetailsActionRemoveWatchClicked()
        case .watchAgain: EpisodeDetailsActionWatchAgainClicked()
        case let .personTapped(id): EpisodeDetailsActionPersonClicked(id: id)
        case .seasonTapped: EpisodeDetailsActionSeasonClicked()
        case .adjacentSeasonTapped: EpisodeDetailsActionAdjacentSeasonClicked()
        case .retry: EpisodeDetailsActionRetryClicked()
        }
    }
}
