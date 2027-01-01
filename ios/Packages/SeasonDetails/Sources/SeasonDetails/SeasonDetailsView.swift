import Components
import DesignSystem
import Models
import SeasonDetailsUI
import SwiftUI
import TvManiacKit

public struct SeasonDetailsView: View {
    private let presenter: SeasonDetailsPresenter

    @StateValue private var uiState: SeasonDetailsModel
    @State private var showGallery = false
    @State private var toast: Toast?
    @State private var showMarkPreviousAlert = false
    @State private var showUnwatchedConfirmAlert = false
    @State private var showMarkPreviousSeasonsAlert = false
    @State private var showSeasonUnwatchAlert = false
    @State private var showSeasonWatchAlert = false
    public init(presenter: SeasonDetailsPresenter) {
        self.presenter = presenter
        _uiState = .init(presenter.stateValue)
    }

    public var body: some View {
        SeasonDetailsScreen(
            state: uiState.toState(),
            seasonImagesCountFormat: { count in String(.season_images_count, quantity: count) },
            dayLabelFormat: { count in String(.day_label, quantity: count) },
            toast: $toast,
            onBack: { presenter.dispatch(action: SeasonDetailsBackClicked()) },
            onRetry: { presenter.dispatch(action: ReloadSeasonDetails()) },
            onGalleryTap: {
                presenter.dispatch(action: ShowGallery())
                showGallery.toggle()
            },
            onEpisodeHeaderClicked: { presenter.dispatch(action: OnEpisodeHeaderClicked()) },
            onWatchedStateClicked: { presenter.dispatch(action: ToggleSeasonWatched()) },
            onRateClicked: { presenter.dispatch(action: SeasonRatingClicked()) },
            onEpisodeWatchToggle: { episode in
                presenter.dispatch(action: ToggleEpisodeWatched(episodeId: episode.episodeId))
            },
            onEpisodeWatchLongPress: { episode in
                presenter.dispatch(action: EpisodeWatchedLongPressed(
                    episodeId: episode.episodeId,
                    seasonNumber: episode.seasonNumber,
                    episodeNumber: episode.episodeNumber
                ))
            },
            onEpisodeTapped: { episode in
                presenter.dispatch(action: EpisodeClicked(id: Int64(episode.episodeId)))
            },
            onCastClicked: { presenter.dispatch(action: SeasonDetailsCastClicked(personId: $0)) },
            episodeMenuItems: menuItems
        )
        .showToast($toast, for: uiState.message) { id in
            presenter.dispatch(action: SeasonDetailsMessageShown(id: id))
        }
        .onChange(of: uiState.isDialogVisible) { _, _ in
            let dialogState = uiState.dialogState
            showMarkPreviousAlert = dialogState is SeasonDialogStateMarkPreviousEpisodesConfirmation
            showUnwatchedConfirmAlert = dialogState is SeasonDialogStateUnwatchEpisodeConfirmation
            showMarkPreviousSeasonsAlert = dialogState is SeasonDialogStateMarkPreviousSeasonsConfirmation
            showSeasonUnwatchAlert = dialogState is SeasonDialogStateUnwatchSeasonConfirmation
            showSeasonWatchAlert = dialogState is SeasonDialogStateWatchSeasonConfirmation
        }
        .onChange(of: uiState.isGalleryVisible) { _, isVisible in
            showGallery = isVisible
        }
        .alert(String(.dialog_title_unwatched), isPresented: $showSeasonUnwatchAlert) {
            Button(String(.dialog_button_yes)) {
                presenter.dispatch(action: ConfirmDialogAction())
            }
            Button(String(.dialog_button_no), role: .cancel) {
                presenter.dispatch(action: DismissDialog())
            }
        } message: {
            Text(String(.dialog_message_unwatched))
        }
        .alert(String(.dialog_title_watched), isPresented: $showSeasonWatchAlert) {
            Button(String(.dialog_button_yes)) {
                presenter.dispatch(action: ConfirmDialogAction())
            }
            Button(String(.dialog_button_no), role: .cancel) {
                presenter.dispatch(action: DismissDialog())
            }
        } message: {
            Text(String(.dialog_message_watched))
        }
        .alert(String(.dialog_title_mark_previous), isPresented: $showMarkPreviousAlert) {
            Button(String(.dialog_button_mark_all)) {
                presenter.dispatch(action: ConfirmDialogAction())
            }
            Button(String(.dialog_button_just_this), role: .cancel) {
                presenter.dispatch(action: SecondaryDialogAction())
            }
        } message: {
            Text(String(.dialog_message_mark_previous))
        }
        .alert(String(.dialog_title_episode_unwatched), isPresented: $showUnwatchedConfirmAlert) {
            Button(String(.dialog_button_yes)) {
                presenter.dispatch(action: ConfirmDialogAction())
            }
            Button(String(.dialog_button_no), role: .cancel) {
                presenter.dispatch(action: DismissDialog())
            }
        } message: {
            Text(String(.dialog_message_episode_unwatched))
        }
        .alert(String(.dialog_title_mark_previous_seasons), isPresented: $showMarkPreviousSeasonsAlert) {
            Button(String(.dialog_button_mark_all_seasons)) {
                presenter.dispatch(action: ConfirmDialogAction())
            }
            Button(String(.dialog_button_just_this_season), role: .cancel) {
                presenter.dispatch(action: SecondaryDialogAction())
            }
        } message: {
            Text(String(.dialog_message_mark_previous_seasons))
        }
        .tintedPage(imageUrl: uiState.imageUrl)
        .sheet(isPresented: $showGallery) {
            ImageGalleryContentView(items: uiState.seasonImages.map { $0.toSwift() })
        }
    }

    private func menuItems(for episodeId: Int64) -> [EpisodeRowMenuItem] {
        let episode = Array(uiState.episodeDetailsList).first { $0.id == episodeId }
        return (episode?.menuItems ?? []).toRowMenuItems { item in
            presenter.dispatch(action: SeasonDetailsActionEpisodeMenuItemClicked(episodeId: episodeId, item: item))
        }
    }
}

private extension SeasonDetailsModel {
    func toState() -> SeasonDetailsScreen.State {
        SeasonDetailsScreen.State(
            seasonName: seasonName,
            imageUrl: imageUrl,
            seasonOverview: seasonOverview,
            episodeCount: episodeCount,
            watchProgress: watchProgress,
            expandEpisodeItems: expandEpisodeItems,
            isSeasonWatched: isSeasonWatched,
            showError: showError,
            showEpisodesError: showEpisodesError,
            showUnaired: showUnaired,
            seasonImages: seasonImages.map { $0.toSwift() },
            episodes: episodeDetailsList.map { $0.toSwift() },
            casts: seasonCast.map { cast in
                SwiftCast(
                    castId: cast.id,
                    name: cast.name,
                    characterName: cast.characterName,
                    profileUrl: cast.profileUrl,
                    episodeCount: cast.episodeCount
                )
            },
            userRating: userRating as? Int,
            errorTitle: loadError ?? String(.error_generic),
            errorRetryText: String(.button_error_retry),
            overviewTitle: String(.title_season_overview),
            showMoreLabel: String(.label_library_filter_show_more),
            showLessLabel: String(.label_library_filter_show_less),
            episodesTitle: String(.title_episodes),
            castTitle: String(.title_casts),
            tbdLabel: String(.label_tbd),
            rateLabel: String(.label_action_rate),
            rateButtonTestTag: SeasonDetailsTestTags.shared.RATE_BUTTON_TEST_TAG,
            unairedMessage: String(.label_season_unaired),
            unairedMessageTestTag: SeasonDetailsTestTags.shared.UNAIRED_MESSAGE_TEST_TAG
        )
    }
}
