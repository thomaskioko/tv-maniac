package com.thomaskioko.tvmaniac.domain.whatsnew

import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlin.test.Test

private const val LATEST = "# 0.3.0 | 2026-12-30"
private const val EARLIER = "# 0.2.0 | 2026-11-02"
private const val CAST = "New | Meet the cast | Tap a person to see their other shows."
private const val START = "Improved | Faster start | The app opens sooner."
private const val ACCOUNT = "Fixed | Account switch | Switching accounts no longer gets stuck."

internal class ChangeLogInteractorTest {

    private val cast = Change(type = ChangeType.New, title = "Meet the cast", description = "Tap a person to see their other shows.")
    private val start = Change(type = ChangeType.Improved, title = "Faster start", description = "The app opens sooner.")
    private val account = Change(
        type = ChangeType.Fixed,
        title = "Account switch",
        description = "Switching accounts no longer gets stuck.",
    )

    @Test
    fun `should give the releases and their changes in the order of the text given two releases`() {
        val interactor = createInteractor(LATEST, START, CAST, EARLIER, ACCOUNT)

        interactor.releases() shouldBe listOf(
            Release(version = "0.3.0", date = LocalDate(2026, 12, 30), changes = listOf(start, cast)),
            Release(version = "0.2.0", date = LocalDate(2026, 11, 2), changes = listOf(account)),
        )
    }

    @Test
    fun `should give the type of each change given a New an Improved and a Fixed line`() {
        val interactor = createInteractor(LATEST, CAST, START, ACCOUNT)

        interactor.releases().single().changes.map { it.type } shouldBe
            listOf(ChangeType.New, ChangeType.Improved, ChangeType.Fixed)
    }

    @Test
    fun `should give no releases given the text of the build is empty`() {
        val interactor = createInteractor()

        interactor.releases() shouldBe emptyList()
        interactor.hasReleases shouldBe false
    }

    @Test
    fun `should report releases given the text has one`() {
        createInteractor(LATEST, CAST).hasReleases shouldBe true
    }

    @Test
    fun `should keep a pipe in the sentence given the sentence has one`() {
        val interactor = createInteractor(LATEST, "New | Home widget | Add | your next episode.")

        interactor.releases().single().changes shouldBe
            listOf(Change(type = ChangeType.New, title = "Home widget", description = "Add | your next episode."))
    }

    @Test
    fun `should give an improved change given a line with an unknown label`() {
        val interactor = createInteractor(LATEST, "Removed | Old search | The old search is gone.")

        interactor.releases().single().changes shouldBe
            listOf(Change(type = ChangeType.Improved, title = "Old search", description = "The old search is gone."))
    }

    @Test
    fun `should use a whole line as title and sentence given a line break inside a sentence`() {
        val interactor = createInteractor(LATEST, "New | Meet the cast | Tap a person\nto see their shows.")

        interactor.releases().single().changes shouldBe listOf(
            Change(type = ChangeType.New, title = "Meet the cast", description = "Tap a person"),
            Change(type = ChangeType.Improved, title = "to see their shows.", description = "to see their shows."),
        )
    }

    @Test
    fun `should leave out a release and its lines given its header has no date`() {
        val interactor = createInteractor(START, LATEST, CAST, "# 0.2.1", ACCOUNT, "# 0.2.0 | soon", START)

        interactor.releases() shouldBe listOf(Release(version = "0.3.0", date = LocalDate(2026, 12, 30), changes = listOf(cast)))
    }

    private fun createInteractor(vararg lines: String): ChangeLogInteractor = ChangeLogInteractor(
        whatsNewConfig = object : WhatsNewConfig {
            override val highlights: String = ""
            override val changeLog: String = lines.joinToString(separator = "") { "$it\n" }
        },
    )
}
