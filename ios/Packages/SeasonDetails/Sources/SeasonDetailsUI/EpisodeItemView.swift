//
//  EpisodeItemView.swift
//  tv-maniac
//
//  Created by Thomas Kioko on 21.12.23.
//  Copyright © 2023 orgName. All rights reserved.
//

import Components
import DesignSystem
import Models
import SwiftUI

public struct EpisodeItemView: View {
    @Environment(\.appTheme) private var theme
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled

    private let imageUrl: String?
    private let episodeTitle: String
    private let episodeOverView: String
    private let isWatched: Bool
    private let isEpisodeUpdating: Bool
    private let daysUntilAir: Int64?
    private let hasAired: Bool
    private let dayLabelFormat: (_ count: Int) -> String
    private let tbdLabel: String
    private let episodeWidth: CGFloat
    private let episodeHeight: CGFloat
    private let shadowToken: TvManiacShadowToken?
    private let cornerRadius: CGFloat
    private let posterRadius: CGFloat
    private let onWatchedToggle: () -> Void
    private let onWatchedLongPress: (() -> Void)?
    private let menuItems: [EpisodeRowMenuItem]

    public init(
        imageUrl: String?,
        episodeTitle: String,
        episodeOverView: String,
        isWatched: Bool = false,
        isEpisodeUpdating: Bool = false,
        daysUntilAir: Int64? = nil,
        hasAired: Bool = true,
        dayLabelFormat: @escaping (_ count: Int) -> String = { count in count == 1 ? "day" : "days" },
        tbdLabel: String = "TBD",
        episodeWidth: CGFloat = Constants.defaultEpisodeWidth,
        episodeHeight: CGFloat = Constants.defaultEpisodeHeight,
        shadowToken: TvManiacShadowToken? = nil,
        cornerRadius: CGFloat = Constants.defaultCornerRadius,
        posterRadius: CGFloat = Constants.defaultPosterRadius,
        onWatchedToggle: @escaping () -> Void = {},
        onWatchedLongPress: (() -> Void)? = nil,
        menuItems: [EpisodeRowMenuItem] = []
    ) {
        self.imageUrl = imageUrl
        self.episodeTitle = episodeTitle
        self.episodeOverView = episodeOverView
        self.isWatched = isWatched
        self.isEpisodeUpdating = isEpisodeUpdating
        self.daysUntilAir = daysUntilAir
        self.hasAired = hasAired
        self.dayLabelFormat = dayLabelFormat
        self.tbdLabel = tbdLabel
        self.episodeWidth = episodeWidth
        self.episodeHeight = episodeHeight
        self.shadowToken = shadowToken
        self.cornerRadius = cornerRadius
        self.posterRadius = posterRadius
        self.onWatchedToggle = onWatchedToggle
        self.onWatchedLongPress = onWatchedLongPress
        self.menuItems = menuItems
    }

    public var body: some View {
        row(
            menuArea
                .contentShape(Rectangle())
                .episodeRowMenu(menuItems) { row(menuArea) }
        )
        .episodeRowMenuWidth()
        .padding(.horizontal, theme.spacing.medium)
    }

    private func row(_ menuArea: some View) -> some View {
        HStack(spacing: 0) {
            menuArea
            watchedButton
        }
        .frame(height: episodeHeight)
        .frame(maxWidth: .infinity)
        .background(.appSurface)
        .cornerRadius(cornerRadius)
    }

    private var menuArea: some View {
        HStack(spacing: 0) {
            posterView
            episodeDetails
        }
    }

    private var posterView: some View {
        PosterItemView(
            title: nil,
            posterUrl: imageUrl,
            posterWidth: episodeWidth,
            posterHeight: episodeHeight,
            posterRadius: posterRadius
        )
        .frame(width: episodeWidth, height: episodeHeight)
        .blurEffect(isWatched: isWatched)
        .clipped()
    }

    private var episodeDetails: some View {
        VStack(alignment: .leading, spacing: theme.spacing.xxSmall) {
            Text(episodeTitle)
                .textStyle(theme.typography.titleMedium)
                .lineLimit(1)
                .padding(.top, theme.spacing.xSmall)

            Text(episodeOverView)
                .textStyle(theme.typography.bodySmall)
                .foregroundStyle(.appOnSurface)
                .lineSpacing(theme.spacing.xxSmall)
                .lineLimit(4)
                .multilineTextAlignment(.leading)
                .padding(.top, theme.spacing.xxxSmall)

            Spacer()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, theme.spacing.medium)
        .padding(.horizontal, theme.spacing.xSmall)
    }

    @ViewBuilder
    private var watchedButton: some View {
        if isEpisodeUpdating {
            ProgressView()
                .frame(width: DimensionConstants.checkmarkSize, height: DimensionConstants.checkmarkSize)
                .padding(.trailing, theme.spacing.medium)
        } else if hasAired {
            Button(action: {
                Haptics.impact(isEnabled: hapticFeedbackEnabled)
                onWatchedToggle()
            }) {
                ZStack {
                    Circle()
                        .fill(isWatched ? .appSuccess : .appGrey)
                        .frame(width: DimensionConstants.checkmarkSize, height: DimensionConstants.checkmarkSize)
                    Image(systemName: "checkmark")
                        .textStyle(theme.typography.labelMedium)
                        .foregroundStyle(theme.colors.onSuccess)
                }
            }
            .buttonStyle(.plain)
            .highPriorityGesture(
                LongPressGesture().onEnded { _ in
                    guard let onWatchedLongPress else { return }
                    Haptics.impact(isEnabled: hapticFeedbackEnabled, style: .medium)
                    onWatchedLongPress()
                }
            )
            .padding(.trailing, theme.spacing.medium)
        } else if let daysUntilAir, daysUntilAir > 0 {
            VStack(spacing: 0) {
                Text("\(daysUntilAir)")
                    .textStyle(theme.typography.titleLarge)
                    .foregroundStyle(.appOnSurfaceVariant)
                Text(dayLabelFormat(Int(daysUntilAir)))
                    .textStyle(theme.typography.labelSmall)
                    .foregroundStyle(.appOnSurfaceVariant)
            }
            .padding(.trailing, theme.spacing.medium)
        } else {
            Text(tbdLabel)
                .textStyle(theme.typography.titleMedium)
                .foregroundStyle(.appOnSurfaceVariant)
                .padding(.trailing, theme.spacing.medium)
        }
    }

    private var episodePlaceholder: some View {
        ZStack {
            ZStack {
                Rectangle().fill(theme.colors.surfaceVariant.gradient)
                Image(systemName: "popcorn.fill")
                    .resizable()
                    .aspectRatio(contentMode: .fit)
                    .frame(width: 50, height: 50, alignment: .center)
                    .foregroundStyle(.appOnSurfaceVariant.opacity(0.8))
            }
            .frame(
                width: episodeWidth,
                height: episodeHeight
            )
            .clipShape(
                RoundedRectangle(
                    cornerRadius: cornerRadius,
                    style: .continuous
                )
            )
            .appShadow(shadowToken ?? theme.shadows.small)
        }
    }
}

public enum Constants {
    public static let defaultEpisodeWidth: CGFloat = 120
    public static let defaultEpisodeHeight: CGFloat = 140
    public static let defaultCornerRadius: CGFloat = 2
    public static let defaultPosterRadius: CGFloat = 0
    public static let horizontalPadding: CGFloat = 16
    public static let verticalPadding: CGFloat = 16
    public static let titleLineLimit: Int = 1
    public static let overviewLineLimit: Int = 4
}

private enum DimensionConstants {
    static let checkmarkSize: CGFloat = 24
}

#Preview {
    VStack {
        EpisodeItemView(
            imageUrl: "https://image.tmdb.org/t/p/w780/fqldf2t8ztc9aiwn3k6mlX3tvRT.jpg",
            episodeTitle: "E01 • Glorious Purpose",
            episodeOverView: "After stealing the Tesseract in Avengers: Endgame, Loki lands before the Time Variance Authority.",
            isWatched: true
        )

        EpisodeItemView(
            imageUrl: nil,
            episodeTitle: "E02 • The Variant",
            episodeOverView: "Mobius puts Loki to work, but not everyone at TVA is thrilled about the God of Mischief's presence.",
            isWatched: false
        )

        EpisodeItemView(
            imageUrl: nil,
            episodeTitle: "E03 • Future Episode",
            episodeOverView: "This episode will air in 7 days.",
            isWatched: false,
            daysUntilAir: 7,
            hasAired: false
        )

        EpisodeItemView(
            imageUrl: nil,
            episodeTitle: "E04 • Unknown Air Date",
            episodeOverView: "This episode has no known air date yet.",
            isWatched: false,
            hasAired: false
        )
    }
    .appPreview()
}
