package com.thomaskioko.tvmaniac.changelog.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogEntry
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogKind
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogRelease
import com.thomaskioko.tvmaniac.changelog.presenter.ChangeLogState
import kotlinx.collections.immutable.persistentListOf

private val previewLatestRelease = ChangeLogRelease(
    version = "0.3.0",
    date = "December 30, 2026",
    latestLabel = "Latest",
    changes = persistentListOf(
        ChangeLogEntry(
            kind = ChangeLogKind.New,
            kindLabel = "New",
            title = "Meet the cast",
            subtitle = "Tap a person to see their other shows.",
        ),
        ChangeLogEntry(
            kind = ChangeLogKind.Improved,
            kindLabel = "Improved",
            title = "Episode shortcuts",
            subtitle = "Hold an episode to see what you can do.",
        ),
        ChangeLogEntry(
            kind = ChangeLogKind.Fixed,
            kindLabel = "Fixed",
            title = "Account switch",
            subtitle = "Switching accounts no longer gets stuck.",
        ),
    ),
)

internal val previewOneVersionState = ChangeLogState(
    title = "Change log",
    backLabel = "Back",
    releases = persistentListOf(previewLatestRelease),
)

internal val previewThreeVersionsState = previewOneVersionState.copy(
    releases = persistentListOf(
        previewLatestRelease,
        ChangeLogRelease(
            version = "0.2.0",
            date = "November 12, 2026",
            latestLabel = null,
            changes = persistentListOf(
                ChangeLogEntry(
                    kind = ChangeLogKind.New,
                    kindLabel = "New",
                    title = "Home widget",
                    subtitle = "Add the widget to see your next episode.",
                ),
                ChangeLogEntry(
                    kind = ChangeLogKind.Fixed,
                    kindLabel = "Fixed",
                    title = "Calendar dates",
                    subtitle = "Episodes now show on the correct day.",
                ),
            ),
        ),
        ChangeLogRelease(
            version = "0.1.2",
            date = "October 3, 2026",
            latestLabel = null,
            changes = persistentListOf(
                ChangeLogEntry(
                    kind = ChangeLogKind.Improved,
                    kindLabel = "Improved",
                    title = "Your lists",
                    subtitle = "Open the library to sort your lists.",
                ),
            ),
        ),
    ),
)

internal val previewGermanState = ChangeLogState(
    title = "Änderungsprotokoll",
    backLabel = "Zurück",
    releases = persistentListOf(
        ChangeLogRelease(
            version = "0.3.0",
            date = "30. Dezember 2026",
            latestLabel = "Aktuell",
            changes = persistentListOf(
                ChangeLogEntry(
                    kind = ChangeLogKind.New,
                    kindLabel = "Neu",
                    title = "Besetzung kennenlernen",
                    subtitle = "Tippe auf eine Person, um ihre anderen Serien zu sehen.",
                ),
                ChangeLogEntry(
                    kind = ChangeLogKind.Improved,
                    kindLabel = "Verbessert",
                    title = "Benachrichtigungseinstellungen",
                    subtitle = "Halte eine Folge gedrückt, um alle Möglichkeiten zu sehen.",
                ),
                ChangeLogEntry(
                    kind = ChangeLogKind.Fixed,
                    kindLabel = "Behoben",
                    title = "Kontowechsel",
                    subtitle = "Der Wechsel zwischen Konten bleibt nicht mehr hängen.",
                ),
            ),
        ),
        ChangeLogRelease(
            version = "0.2.0",
            date = "12. November 2026",
            latestLabel = null,
            changes = persistentListOf(
                ChangeLogEntry(
                    kind = ChangeLogKind.New,
                    kindLabel = "Neu",
                    title = "Startbildschirm-Widget",
                    subtitle = "Füge das Widget hinzu, um deine nächste Folge zu sehen.",
                ),
            ),
        ),
    ),
)

internal class ChangeLogPreviewParameterProvider : PreviewParameterProvider<ChangeLogState> {
    override val values: Sequence<ChangeLogState>
        get() = sequenceOf(
            previewOneVersionState,
            previewThreeVersionsState,
        )
}
