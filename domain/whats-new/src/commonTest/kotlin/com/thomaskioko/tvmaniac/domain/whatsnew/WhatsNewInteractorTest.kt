package com.thomaskioko.tvmaniac.domain.whatsnew

import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

private const val CAST = "Meet the cast | Tap a person to see their other shows."
private const val SHORTCUTS = "Episode shortcuts | Hold an episode to see what you can do."
private const val WIDGET = "Home widget | Add the widget to see your next episode."
private const val LISTS = "Your lists | Open the library to sort your lists."
private const val RATINGS = "Quick ratings | Hold a show to rate it."
private const val BACKUP = "Safe backups | Turn on backups in Settings."

internal class WhatsNewInteractorTest {

    private val datastoreRepository = FakeDatastoreRepository()

    @Test
    fun `should not show What's New and save the highlights of the build given nothing is saved`() = runTest {
        val interactor = createInteractor(CAST, SHORTCUTS)

        interactor.shouldShow() shouldBe false

        savedHighlights() shouldBe setOf(CAST, SHORTCUTS)
    }

    @Test
    fun `should save an empty set given nothing is saved and the build has no highlights`() = runTest {
        val interactor = createInteractor()

        interactor.shouldShow() shouldBe false

        savedHighlights() shouldBe emptySet()
    }

    @Test
    fun `should not show What's New and save nothing given every highlight is seen`() = runTest {
        datastoreRepository.setSeenHighlights(setOf(CAST, SHORTCUTS))
        val interactor = createInteractor(CAST, repository = readOnlyRepository)

        interactor.shouldShow() shouldBe false
    }

    @Test
    fun `should show What's New and save nothing given the build has an unseen highlight`() = runTest {
        datastoreRepository.setSeenHighlights(emptySet())
        val interactor = createInteractor(CAST, repository = readOnlyRepository)

        interactor.shouldShow() shouldBe true
    }

    @Test
    fun `should not show an unseen highlight given the switch is off and then on again`() = runTest {
        datastoreRepository.setSeenHighlights(emptySet())
        datastoreRepository.saveWhatsNewEnabled(false)
        val interactor = createInteractor(CAST)

        interactor.shouldShow() shouldBe false
        datastoreRepository.saveWhatsNewEnabled(true)

        interactor.shouldShow() shouldBe false
    }

    @Test
    fun `should keep the earlier highlights given the highlights of the build are marked as seen`() = runTest {
        datastoreRepository.setSeenHighlights(setOf(CAST))
        val interactor = createInteractor(SHORTCUTS)

        interactor.markSeen()

        savedHighlights() shouldBe setOf(CAST, SHORTCUTS)
    }

    @Test
    fun `should show only the new highlight given a second beta repeats two old lines`() = runTest {
        datastoreRepository.setSeenHighlights(emptySet())
        createInteractor(SHORTCUTS, CAST).markSeen()
        val secondBeta = createInteractor(WIDGET, SHORTCUTS, CAST)

        secondBeta.highlights(unseenOnly = true) shouldBe listOf(
            Highlight(title = "Home widget", description = "Add the widget to see your next episode."),
        )
    }

    @Test
    fun `should give the four newest highlights given five are unseen`() = runTest {
        datastoreRepository.setSeenHighlights(setOf(BACKUP))
        val interactor = createInteractor(RATINGS, BACKUP, LISTS, WIDGET, SHORTCUTS, CAST)

        interactor.highlights(unseenOnly = true).map { it.title } shouldBe
            listOf("Quick ratings", "Your lists", "Home widget", "Episode shortcuts")
    }

    @Test
    fun `should give all highlights of the build given the seen ones are included`() = runTest {
        datastoreRepository.setSeenHighlights(setOf(CAST))
        val interactor = createInteractor(RATINGS, LISTS, WIDGET, SHORTCUTS, CAST)

        interactor.highlights(unseenOnly = false).map { it.title } shouldBe
            listOf("Quick ratings", "Your lists", "Home widget", "Episode shortcuts", "Meet the cast")
    }

    @Test
    fun `should split a line at its first separator given the sentence has one too`() = runTest {
        val interactor = createInteractor("Meet the cast | Tap Cast | then a person.")

        interactor.highlights(unseenOnly = false) shouldBe listOf(
            Highlight(title = "Meet the cast", description = "Tap Cast | then a person."),
        )
    }

    @Test
    fun `should give no highlights given the text of the build is empty`() = runTest {
        val interactor = createInteractor()

        interactor.hasHighlights shouldBe false
        interactor.highlights(unseenOnly = false) shouldBe emptyList()
        interactor.highlights(unseenOnly = true) shouldBe emptyList()
    }

    @Test
    fun `should report highlights given the build has a line`() = runTest {
        createInteractor(CAST).hasHighlights shouldBe true
    }

    private val readOnlyRepository = object : DatastoreRepository by datastoreRepository {
        override suspend fun saveSeenHighlights(highlights: Set<String>) = error("Saved $highlights")
        override suspend fun saveWhatsNewEnabled(enabled: Boolean) = error("Saved $enabled")
    }

    private suspend fun savedHighlights(): Set<String>? = datastoreRepository.observeSeenHighlights().first()

    private fun createInteractor(
        vararg lines: String,
        repository: DatastoreRepository = datastoreRepository,
    ): WhatsNewInteractor = WhatsNewInteractor(
        whatsNewConfig = object : WhatsNewConfig {
            override val highlights: String = lines.joinToString(separator = "") { "$it\n" }
            override val changeLog: String = ""
        },
        datastoreRepository = repository,
    )
}
