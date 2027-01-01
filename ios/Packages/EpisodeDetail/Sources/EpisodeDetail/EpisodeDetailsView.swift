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
                    .testTag(EpisodeDetailsTestTags.shared.REMOVE_WATCH_CONFIRM_BUTTON_TEST_TAG)
                    Button(confirmation.dismissLabel, role: .cancel) {
                        presenter.dispatch(action: EpisodeDetailsActionRemoveWatchDismissed())
                    }
                    .testTag(EpisodeDetailsTestTags.shared.REMOVE_WATCH_DISMISS_BUTTON_TEST_TAG)
                }
            } message: {
                Text(state.removeWatchConfirmation?.message ?? "")
            }
    }

    private var screenState: EpisodeDetailsScreen.State {
        EpisodeDetailsScreen.State(
            isLoading: state.isLoading,
            isRefreshing: state.isRefreshing,
            loadError: state.loadError,
            showName: state.showName,
            selectedEpisodeId: state.selectedEpisodeId,
            episodes: state.episodes.map { EpisodePage(id: $0.id, imageUrl: $0.imageUrl, info: $0.info.map(episode)) },
            episode: state.episode.map(episode),
            watchHistory: state.watchHistory.map {
                EpisodeWatch(id: $0.id, label: $0.label, date: $0.date, canChangeDate: $0.canChangeDate)
            },
            canWatchAgain: state.canWatchAgain,
            cast: state.cast.map(credit),
            crew: state.crew.map(credit),
            seasonLink: state.seasonLink,
            adjacentSeason: state.adjacentSeason?.label,
            picker: state.picker.map(picker),
            labels: EpisodeDetailUI.EpisodeDetailsLabels(
                back: state.labels.back,
                refreshing: state.labels.refreshing,
                rate: state.labels.rate,
                watchHistory: state.labels.watchHistory,
                watchAgain: state.labels.watchAgain,
                changeDate: state.labels.changeDate,
                removeFromHistory: state.labels.removeFromHistory,
                more: state.labels.more,
                about: state.labels.about,
                cast: state.labels.cast,
                crew: state.labels.crew,
                retry: state.labels.retry,
                previousEpisode: state.labels.previousEpisode,
                nextEpisode: state.labels.nextEpisode,
                goToEpisode: state.labels.goToEpisode,
                chooseSeason: state.labels.chooseSeason,
                numbers: state.labels.numbers,
                images: state.labels.images,
                close: state.labels.close,
                seasonUnaired: state.labels.seasonUnaired,
                watched: state.labels.watched
            )
        )
    }

    private var tags: EpisodeDetailsTags {
        let tags = EpisodeDetailsTestTags.shared
        return EpisodeDetailsTags(
            backButton: tags.BACK_BUTTON_TEST_TAG,
            refreshing: tags.REFRESHING_TEST_TAG,
            showTitle: tags.SHOW_TITLE_TEST_TAG,
            imageRow: tags.IMAGE_PAGER_TEST_TAG,
            title: tags.TITLE_TEST_TAG,
            checkButton: tags.CHECK_BUTTON_TEST_TAG,
            watchMenuButton: { tags.watchMenuButton(watchId: $0) },
            pill: tags.PILL_TEST_TAG,
            pickerClose: tags.PICKER_CLOSE_BUTTON_TEST_TAG,
            pickerSeasonButton: tags.PICKER_SEASON_BUTTON_TEST_TAG,
            pickerSeason: { tags.pickerSeason(seasonNumber: $0) },
            pickerEpisode: { tags.pickerEpisode(episodeId: $0) },
            loading: tags.LOADING_TEST_TAG,
            retryButton: tags.RETRY_BUTTON_TEST_TAG,
            score: tags.SCORE_TEST_TAG,
            rateButton: tags.RATE_BUTTON_TEST_TAG,
            changeDate: tags.CHANGE_DATE_MENU_ITEM_TEST_TAG,
            removeWatch: tags.REMOVE_WATCH_MENU_ITEM_TEST_TAG,
            watchAgain: tags.WATCH_AGAIN_BUTTON_TEST_TAG,
            seasonLink: tags.SEASON_LINK_TEST_TAG,
            adjacentSeason: tags.ADJACENT_SEASON_TEST_TAG,
            picker: tags.PICKER_TEST_TAG,
            pickerBack: tags.PICKER_BACK_BUTTON_TEST_TAG,
            pickerStyleSwitch: tags.PICKER_STYLE_SWITCH_TEST_TAG,
            pickerNumbers: tags.PICKER_NUMBERS_TEST_TAG,
            pickerImages: tags.PICKER_IMAGES_TEST_TAG,
            pickerGrid: tags.PICKER_GRID_TEST_TAG,
            pickerLoading: tags.PICKER_LOADING_TEST_TAG,
            pickerRetry: tags.PICKER_RETRY_BUTTON_TEST_TAG,
            castCard: { tags.castCard(personId: $0) }
        )
    }

    private func episode(_ model: EpisodeInfoModel) -> EpisodeDetailsEpisode {
        EpisodeDetailsEpisode(
            code: model.code,
            title: model.title,
            rating: model.rating as? Double,
            votes: model.votes,
            airDate: model.airDate,
            runtime: model.runtime,
            overview: model.overview,
            isWatched: model.isWatched,
            toggleLabel: model.toggleLabel,
            userRating: model.userRating as? Int,
            isUpdating: model.isUpdating,
            watchedDescription: String(.label_episode_watched_without_name, parameter: model.code)
        )
    }

    private func picker(_ state: EpisodePickerState) -> EpisodePicker {
        EpisodePicker(
            seasons: state.seasons.map {
                PickerSeason(number: $0.seasonNumber, title: $0.title, episodeCount: $0.episodeCount, isSelected: $0.isSelected)
            },
            isChoosingSeason: state.isChoosingSeason,
            style: state.style == .images ? .images : .numbers,
            episodes: state.episodes.map {
                PickerEpisode(
                    id: $0.id,
                    number: Int($0.number),
                    label: $0.label,
                    title: $0.title,
                    imageUrl: $0.imageUrl,
                    isCurrent: $0.isCurrent
                )
            },
            isLoading: state.isLoading,
            error: state.error
        )
    }

    private func credit(_ model: EpisodeCreditModel) -> EpisodeCredit {
        EpisodeCredit(id: model.id, name: model.name, role: model.role, profileUrl: model.profileUrl)
    }

    private func dispatch(_ action: EpisodeDetailsScreenAction) {
        presenter.dispatch(action: action.kotlinAction)
    }
}

extension EpisodeDetailsScreenAction {
    var kotlinAction: EpisodeDetailsAction {
        switch self {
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
        case .pickerOpened: EpisodeDetailsActionPickerOpened()
        case .pickerDismissed: EpisodeDetailsActionPickerDismissed()
        case .seasonListOpened: EpisodeDetailsActionSeasonListOpened()
        case .seasonListClosed: EpisodeDetailsActionSeasonListClosed()
        case let .pickerSeasonSelected(number): EpisodeDetailsActionPickerSeasonSelected(number: number)
        case let .pickerStyleSelected(style):
            EpisodeDetailsActionPickerStyleSelected(style: style == .images ? .images : .numbers)
        case .pickerRetry: EpisodeDetailsActionPickerRetryClicked()
        }
    }
}
