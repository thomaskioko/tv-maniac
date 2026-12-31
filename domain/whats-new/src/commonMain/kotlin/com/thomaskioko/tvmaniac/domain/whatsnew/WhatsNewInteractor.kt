package com.thomaskioko.tvmaniac.domain.whatsnew

import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first

private const val SEPARATOR = " | "
private const val MAX_UNSEEN_HIGHLIGHTS = 4

@Inject
public class WhatsNewInteractor(
    private val whatsNewConfig: WhatsNewConfig,
    private val datastoreRepository: DatastoreRepository,
) {
    public val hasHighlights: Boolean
        get() = buildLines().isNotEmpty()

    public suspend fun shouldShow(): Boolean {
        val seenLines = seenLines()
        if (seenLines == null) {
            markSeen()
            return false
        }
        if (buildLines().all { it in seenLines }) return false
        val enabled = datastoreRepository.observeWhatsNewEnabled().first()
        if (!enabled) markSeen()
        return enabled
    }

    public suspend fun highlights(unseenOnly: Boolean): List<Highlight> {
        val lines = if (unseenOnly) {
            val seenLines = seenLines().orEmpty()
            buildLines().filterNot { it in seenLines }.take(MAX_UNSEEN_HIGHLIGHTS)
        } else {
            buildLines()
        }
        return lines.map { line ->
            Highlight(
                title = line.substringBefore(SEPARATOR),
                description = line.substringAfter(SEPARATOR),
            )
        }
    }

    public suspend fun markSeen() {
        datastoreRepository.saveSeenHighlights(seenLines().orEmpty() + buildLines())
    }

    private fun buildLines(): List<String> = whatsNewConfig.highlights.lines().filter { it.isNotBlank() }

    private suspend fun seenLines(): Set<String>? = datastoreRepository.observeSeenHighlights().first()
}
