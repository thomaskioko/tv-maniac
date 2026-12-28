package com.thomaskioko.tvmaniac.personsheet.ui

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.thomaskioko.tvmaniac.core.view.UiMessage
import com.thomaskioko.tvmaniac.personsheet.presenter.PersonSheetState
import com.thomaskioko.tvmaniac.personsheet.presenter.model.PersonShowModel
import kotlinx.collections.immutable.persistentListOf

private val labels = PersonSheetState(
    otherShowsTitle = "Other shows",
    closeLabel = "Dismiss",
    showMoreLabel = "Show more",
    showLessLabel = "Show less",
    isLoading = false,
)

internal val previewContentState = labels.copy(
    name = "Jared Harris",
    roleInShow = "Hari Seldon",
    episodesInShow = "30 Episodes",
    bornLine = "Born Aug 24, 1961 in London, England, UK",
    biography = "Jared Francis Harris is a British actor who has appeared in film, television and theater. He is the " +
        "son of the Irish actor Richard Harris and the Welsh actress Elizabeth Rees-Williams. He studied drama and " +
        "literature at Duke University and then trained at the Royal Central School of Speech and Drama in London. " +
        "He made his film debut in 1989 with a small role in The Rachel Papers. In 2019 he won the British Academy " +
        "Television Award for Best Actor for Chernobyl.",
    otherShows = persistentListOf(
        PersonShowModel(id = 1104L, title = "Mad Men", posterUrl = null, role = "Lane Pryce", year = "2007"),
        PersonShowModel(id = 87108L, title = "Chernobyl", posterUrl = null, role = "Valery Legasov", year = "2019"),
        PersonShowModel(id = 63247L, title = "The Expanse", posterUrl = null, role = "Anderson Dawes", year = "2015"),
        PersonShowModel(id = 2933L, title = "The Riches", posterUrl = null, role = "", year = "2007"),
    ),
)

internal val previewGermanState = previewContentState.copy(
    episodesInShow = "30 Folgen",
    bornLine = "Geboren: Aug 24, 1961 in London, England, UK",
    biography = "Jared Francis Harris ist ein britischer Schauspieler, der in Film, Fernsehen und Theater zu sehen " +
        "war. Er ist der Sohn des irischen Schauspielers Richard Harris und der walisischen Schauspielerin Elizabeth " +
        "Rees-Williams. Er studierte Theater und Literatur an der Duke University und ließ sich danach an der Royal " +
        "Central School of Speech and Drama in London ausbilden.",
    otherShows = persistentListOf(
        previewContentState.otherShows[0].copy(role = "Homer Simpson / Abe Simpson / Barney Gumble / Krusty (voice)"),
        previewContentState.otherShows[1],
        previewContentState.otherShows[2],
        previewContentState.otherShows[3].copy(role = "Wayne Malloy"),
    ),
    otherShowsTitle = "Weitere Serien",
    closeLabel = "Schließen",
    showMoreLabel = "Mehr anzeigen",
    showLessLabel = "Weniger anzeigen",
)

internal val previewMinimalState = labels.copy(name = "Jared Harris")

internal val previewLoadingState = labels.copy(isLoading = true)

internal val previewErrorState = labels.copy(message = UiMessage(message = "You're offline", id = 1L))

internal class PersonSheetPreviewParameterProvider : PreviewParameterProvider<PersonSheetState> {
    override val values: Sequence<PersonSheetState>
        get() = sequenceOf(previewContentState, previewMinimalState, previewLoadingState, previewErrorState)
}
