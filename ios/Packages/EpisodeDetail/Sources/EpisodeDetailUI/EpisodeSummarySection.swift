import Components
import DesignSystem
import SwiftUI

struct EpisodeSummarySection: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.locale) private var locale
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    let episode: EpisodeDetailsEpisode
    let labels: EpisodeDetailsLabels
    let tags: EpisodeDetailsTags
    let onAction: (EpisodeDetailsScreenAction) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xSmall) {
            pill

            Text(episode.title)
                .textStyle(theme.typography.headlineSmall)
                .foregroundStyle(.appOnSurface)
                .testTag(tags.title)

            score

            facts

            ViewThatFits(in: .horizontal) {
                HStack(spacing: theme.spacing.xSmall) { buttons }
                VStack(alignment: .leading, spacing: theme.spacing.xSmall) { buttons }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, theme.spacing.medium)
    }

    private var pill: some View {
        let description = "\(episode.code), \(labels.goToEpisode)"

        return Button(action: { onAction(.pickerOpened) }) {
            HStack(spacing: theme.spacing.xxSmall) {
                Text(episode.code)

                Image(systemName: "chevron.down")
                    .accessibilityHidden(true)
            }
            .textStyle(theme.typography.titleMedium)
            .foregroundStyle(theme.colors.secondary)
            .padding(.horizontal, theme.spacing.medium)
            .frame(minWidth: 44, minHeight: 44)
            .background(theme.colors.surfaceVariant, in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(description)
        .testTag(tags.pill)
    }

    @ViewBuilder
    private var score: some View {
        if let rating = episode.rating {
            let value = scoreText(rating: rating, locale: locale)
            let outOfTen = "/\(10.formatted(.number.locale(locale)))"

            ViewThatFits(in: .horizontal) {
                HStack(spacing: theme.spacing.small) { scoreItems(value: value, outOfTen: outOfTen) }
                VStack(alignment: .leading, spacing: theme.spacing.xxSmall) { scoreItems(value: value, outOfTen: outOfTen) }
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel([value + outOfTen, episode.votes].compactMap(\.self).joined(separator: ", "))
            .testTag(tags.score)
        }
    }

    @ViewBuilder
    private func scoreItems(value: String, outOfTen: String) -> some View {
        HStack(spacing: theme.spacing.xxSmall) {
            Image(systemName: "star.fill")
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(theme.colors.secondary)

            HStack(alignment: .firstTextBaseline, spacing: 0) {
                Text(value)
                    .textStyle(theme.typography.titleMedium)
                    .foregroundStyle(.appOnSurface)

                Text(outOfTen)
                    .textStyle(theme.typography.bodySmall)
                    .foregroundStyle(EpisodeLook.mutedText(for: theme))
            }
        }

        if let votes = episode.votes {
            Text(votes)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(EpisodeLook.mutedText(for: theme))
        }
    }

    private var facts: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: theme.spacing.small) { factItems }
            VStack(alignment: .leading, spacing: theme.spacing.xxSmall) { factItems }
        }
    }

    @ViewBuilder
    private var factItems: some View {
        ForEach([episode.airDate, episode.runtime].compactMap(\.self), id: \.self) { fact in
            Text(fact)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(EpisodeLook.mutedText(for: theme))
        }

        if episode.isWatched {
            HStack(spacing: theme.spacing.xSmall) {
                Image(systemName: "checkmark.circle.fill")
                    .textStyle(theme.typography.bodyMedium)
                    .foregroundStyle(.appSuccess)

                Text(labels.watched)
                    .textStyle(theme.typography.bodySmall)
                    .foregroundStyle(.appOnSurface)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(episode.watchedDescription)
        }
    }

    @ViewBuilder
    private var buttons: some View {
        checkButton
        rateButton
    }

    private var checkButton: some View {
        let foreground = episode.isWatched ? theme.colors.onSurface : theme.colors.onSecondary

        return Button(action: {
            Haptics.impact(isEnabled: hapticFeedbackEnabled)
            onAction(.checkTapped)
        }) {
            HStack(spacing: theme.spacing.xSmall) {
                if episode.isUpdating {
                    ProgressView()
                        .controlSize(.small)
                        .tint(foreground)
                        .accessibilityHidden(true)
                } else {
                    Image(systemName: "checkmark")
                        .foregroundStyle(episode.isWatched ? theme.colors.success : foreground)
                        .accessibilityHidden(true)
                }

                Text(episode.toggleLabel)
                    .foregroundStyle(foreground)
            }
            .textStyle(theme.typography.labelLarge)
            .padding(.horizontal, theme.spacing.large)
            .padding(.vertical, theme.spacing.small)
            .frame(minHeight: theme.spacing.xxLarge)
            .background(episode.isWatched ? theme.colors.surfaceVariant : theme.colors.secondary, in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(UndimmedButtonStyle())
        .highPriorityGesture(
            LongPressGesture().onEnded { _ in
                Haptics.impact(isEnabled: hapticFeedbackEnabled, style: .medium)
                onAction(.checkHeld)
            }
        )
        .accessibilityAction(named: Text(labels.more)) { onAction(.checkHeld) }
        .testTag(tags.checkButton)
        .disabled(episode.isUpdating)
    }

    private var rateButton: some View {
        Button(action: { onAction(.rateTapped) }) {
            HStack(spacing: theme.spacing.xSmall) {
                Image(systemName: episode.userRating != nil ? "star.fill" : "star")
                    .accessibilityHidden(true)

                Text(episode.userRating.map { "\(labels.rate) · \($0)" } ?? labels.rate)
            }
            .textStyle(theme.typography.labelLarge)
            .foregroundStyle(.appOnSurface)
            .padding(.horizontal, theme.spacing.large)
            .padding(.vertical, theme.spacing.small)
            .frame(minHeight: theme.spacing.xxLarge)
            .overlay(Capsule(style: .circular).strokeBorder(.appOnSurface, lineWidth: 1))
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .testTag(tags.rateButton)
    }
}

private struct UndimmedButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.opacity(configuration.isPressed ? 0.75 : 1)
    }
}

#if DEBUG
    #Preview {
        EpisodeSummarySection(
            episode: .preview(isWatched: true, toggleLabel: "Mark unwatched", userRating: 8),
            labels: .preview,
            tags: EpisodeDetailsTags(),
            onAction: { _ in }
        )
    }
#endif
