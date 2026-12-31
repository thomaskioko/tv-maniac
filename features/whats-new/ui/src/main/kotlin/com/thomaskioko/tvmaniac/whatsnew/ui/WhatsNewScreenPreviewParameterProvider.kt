package com.thomaskioko.tvmaniac.whatsnew.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewHighlight
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewState
import kotlinx.collections.immutable.persistentListOf

internal val previewFourHighlightsState = WhatsNewState(
    title = "What's New",
    version = "Version 0.2.0",
    highlights = persistentListOf(
        WhatsNewHighlight(title = "Meet the cast", subtitle = "Tap a person to see their other shows."),
        WhatsNewHighlight(title = "Episode shortcuts", subtitle = "Hold an episode to see what you can do."),
        WhatsNewHighlight(title = "Home widget", subtitle = "Add the widget to see your next episode."),
        WhatsNewHighlight(title = "Your lists", subtitle = "Open the library to sort your lists."),
    ),
    continueLabel = "Continue",
    closeLabel = "Dismiss",
)

internal val previewOneHighlightState = previewFourHighlightsState.copy(
    highlights = persistentListOf(previewFourHighlightsState.highlights.first()),
)

internal val previewOneHighlightHintState = previewOneHighlightState.copy(
    settingsHint = "You can turn this off in Settings > Behavior.",
)

internal val previewFourHighlightsHintState = previewFourHighlightsState.copy(
    settingsHint = previewOneHighlightHintState.settingsHint,
)

internal val previewGermanState = previewFourHighlightsState.copy(
    title = "Neuigkeiten",
    continueLabel = "Weiter",
    closeLabel = "Schließen",
    settingsHint = "Du kannst das unter Einstellungen > Verhalten ausschalten.",
)

internal class WhatsNewScreenPreviewParameterProvider : PreviewParameterProvider<WhatsNewState> {
    override val values: Sequence<WhatsNewState>
        get() = sequenceOf(
            previewOneHighlightState,
            previewOneHighlightHintState,
            previewFourHighlightsState,
            previewFourHighlightsHintState,
        )
}
