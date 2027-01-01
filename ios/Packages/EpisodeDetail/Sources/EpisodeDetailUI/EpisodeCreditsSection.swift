import Components
import DesignSystem
import SwiftUI

struct EpisodeCreditsSection: View {
    @Environment(\.appTheme) private var theme

    let cast: [EpisodeCredit]
    let crew: [EpisodeCredit]
    let labels: EpisodeDetailsLabels
    let tags: EpisodeDetailsTags
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        VStack(spacing: theme.spacing.medium) {
            if !cast.isEmpty {
                castSection
            }

            if !crew.isEmpty {
                crewSection
            }
        }
    }

    private var castSection: some View {
        VStack(spacing: theme.spacing.xSmall) {
            EpisodeSectionTitle(title: labels.cast)
                .padding(.horizontal, theme.spacing.medium)

            ScrollView(.horizontal) {
                LazyHStack(alignment: .top, spacing: theme.spacing.xSmall) {
                    ForEach(cast) { person in
                        CastCardView(
                            profileUrl: person.profileUrl,
                            name: person.name,
                            characterName: person.role,
                            wrapsText: true,
                            action: { onAction(.personTapped(person.id)) }
                        )
                        .testTag(tags.castCard(person.id))
                    }
                }
            }
            .contentMargins(.horizontal, theme.spacing.medium, for: .scrollContent)
            .scrollIndicators(.hidden)
            .scrollClipDisabled()
        }
    }

    private var crewSection: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            EpisodeSectionTitle(title: labels.crew)

            ForEach(crewLines(crew), id: \.self) { line in
                Text(line)
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appOnSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .padding(.horizontal, theme.spacing.medium)
    }
}

#if DEBUG
    #Preview {
        EpisodeCreditsSection(
            cast: EpisodeDetailsScreen.State.preview.cast,
            crew: EpisodeDetailsScreen.State.preview.crew,
            labels: .preview,
            tags: EpisodeDetailsTags(),
            onAction: { _ in }
        )
    }
#endif
