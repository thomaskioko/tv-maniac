#if DEBUG
    extension EpisodeDetailsLabels {
        static let preview = preview()

        static func preview(toggleWatched: String = "Mark watched") -> EpisodeDetailsLabels {
            EpisodeDetailsLabels(
                back: "Navigate back",
                toggleWatched: toggleWatched,
                rate: "Rate",
                votes: "37780 votes",
                watchHistory: "Watch history",
                watchAgain: "Watch again",
                changeDate: "Change date",
                removeFromHistory: "Remove from history",
                more: "More",
                about: "About this episode",
                cast: "Cast",
                crew: "Crew",
                retry: "Retry"
            )
        }
    }

    extension EpisodeDetailsEpisode {
        static func preview(
            code: String = "S02E02",
            title: String = "Watch It All Burn",
            rating: Double? = 9.0,
            overview: String? = "With Piltover ready for war, the Undercity weighs its options. "
                + "Jinx lies low and plots her next move. A pivotal conversation takes place.",
            isWatched: Bool = false,
            userRating: Int? = nil,
            isUpdating: Bool = false
        ) -> EpisodeDetailsEpisode {
            EpisodeDetailsEpisode(
                code: code,
                title: title,
                rating: rating,
                airDate: "Nov 9, 2024",
                runtime: "40 minutes",
                overview: overview,
                isWatched: isWatched,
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

    extension EpisodeDetailsScreen.State {
        static let preview = preview()

        static func preview(
            isLoading: Bool = false,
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
            labels: EpisodeDetailsLabels = .preview
        ) -> EpisodeDetailsScreen.State {
            EpisodeDetailsScreen.State(
                isLoading: isLoading,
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
                labels: labels
            )
        }
    }
#endif
