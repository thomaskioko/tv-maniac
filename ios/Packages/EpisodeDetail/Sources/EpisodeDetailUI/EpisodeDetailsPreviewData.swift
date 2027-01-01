#if DEBUG
    extension EpisodeDetailsLabels {
        static let preview = EpisodeDetailsLabels(
            back: "Navigate back",
            refreshing: "Refreshing",
            rate: "Rate",
            watchHistory: "Watch history",
            watchAgain: "Watch again",
            changeDate: "Change date",
            removeFromHistory: "Remove from history",
            more: "More",
            about: "About this episode",
            cast: "Cast",
            crew: "Crew",
            retry: "Retry",
            previousEpisode: "Previous episode",
            nextEpisode: "Next episode",
            goToEpisode: "Go to episode",
            chooseSeason: "Choose season",
            numbers: "Numbers",
            images: "Images",
            close: "Dismiss",
            seasonUnaired: "This season has not aired yet.",
            watched: "Watched"
        )
    }

    extension EpisodeDetailsEpisode {
        static func preview(
            code: String = "S02E02",
            title: String = "Watch It All Burn",
            rating: Double? = 9.0,
            votes: String? = "37780 votes",
            overview: String? = "With Piltover ready for war, the Undercity weighs its options. "
                + "Jinx lies low and plots her next move. A pivotal conversation takes place.",
            isWatched: Bool = false,
            toggleLabel: String = "Mark watched",
            userRating: Int? = nil,
            isUpdating: Bool = false
        ) -> EpisodeDetailsEpisode {
            EpisodeDetailsEpisode(
                code: code,
                title: title,
                rating: rating,
                votes: votes,
                airDate: "Nov 9, 2024",
                runtime: "40 minutes",
                overview: overview,
                isWatched: isWatched,
                toggleLabel: toggleLabel,
                userRating: userRating,
                isUpdating: isUpdating,
                watchedDescription: "Watched \(code)"
            )
        }
    }

    extension [EpisodeWatch] {
        static let preview = [
            EpisodeWatch(id: "rewatch-2", label: "Watched again", date: "Dec 2, 2025 at 8:15 PM", canChangeDate: false),
            EpisodeWatch(id: "first", label: "First watch", date: "Nov 16, 2025 at 9:00 PM", canChangeDate: false),
        ]
    }

    extension [PickerSeason] {
        static let preview = [
            PickerSeason(number: 0, title: "Specials", episodeCount: "24 episodes", isSelected: false),
            PickerSeason(number: 1, title: "Season 1", episodeCount: "9 episodes", isSelected: false),
            PickerSeason(number: 2, title: "Season 2", episodeCount: "9 episodes", isSelected: true),
        ]
    }

    extension [PickerEpisode] {
        static func preview(count: Int = 9, current: Int = 4) -> [PickerEpisode] {
            (1 ... count).map { number in
                PickerEpisode(
                    id: Int64(number),
                    number: number,
                    label: "Episode \(number)",
                    title: "Title \(number)",
                    imageUrl: nil,
                    isCurrent: number == current
                )
            }
        }
    }

    extension EpisodePicker {
        static func preview(
            seasons: [PickerSeason] = .preview,
            isChoosingSeason: Bool = false,
            style: EpisodePickerMode = .numbers,
            episodes: [PickerEpisode] = .preview(),
            isLoading: Bool = false,
            error: String? = nil
        ) -> EpisodePicker {
            EpisodePicker(
                seasons: seasons,
                isChoosingSeason: isChoosingSeason,
                style: style,
                episodes: episodes,
                isLoading: isLoading,
                error: error
            )
        }
    }

    extension EpisodeDetailsScreen.State {
        static let preview = preview()

        static func preview(
            isLoading: Bool = false,
            isRefreshing: Bool = false,
            loadError: String? = nil,
            showName: String = "Arcane",
            selectedEpisodeId: Int64 = 2,
            episodes: [EpisodePage] = [1, 2, 3].map { EpisodePage(id: $0, imageUrl: nil) },
            episode: EpisodeDetailsEpisode? = .preview(),
            watchHistory: [EpisodeWatch] = [],
            canWatchAgain: Bool = false,
            cast: [EpisodeCredit] = [
                EpisodeCredit(id: 10, name: "Hailee Steinfeld", role: "Vi", profileUrl: nil),
                EpisodeCredit(id: 11, name: "Ella Purnell", role: "Jinx", profileUrl: nil),
                EpisodeCredit(id: 12, name: "Katie Leung", role: "Caitlyn", profileUrl: nil),
                EpisodeCredit(id: 13, name: "Harry Lloyd", role: "Viktor", profileUrl: nil),
            ],
            crew: [EpisodeCredit] = [
                EpisodeCredit(id: 20, name: "Arnaud Delord", role: "Director", profileUrl: nil),
                EpisodeCredit(id: 21, name: "Pascal Charrue", role: "Director", profileUrl: nil),
                EpisodeCredit(id: 22, name: "Amanda Overton", role: "Writer", profileUrl: nil),
                EpisodeCredit(id: 21, name: "Pascal Charrue", role: "Writer", profileUrl: nil),
            ],
            seasonLink: String = "Season 2 episodes",
            adjacentSeason: String? = nil,
            picker: EpisodePicker? = nil,
            labels: EpisodeDetailsLabels = .preview
        ) -> EpisodeDetailsScreen.State {
            EpisodeDetailsScreen.State(
                isLoading: isLoading,
                isRefreshing: isRefreshing,
                loadError: loadError,
                showName: showName,
                selectedEpisodeId: selectedEpisodeId,
                episodes: episodes,
                episode: episode,
                watchHistory: watchHistory,
                canWatchAgain: canWatchAgain,
                cast: cast,
                crew: crew,
                seasonLink: seasonLink,
                adjacentSeason: adjacentSeason,
                picker: picker,
                labels: labels
            )
        }
    }
#endif
