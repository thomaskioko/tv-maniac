package com.thomaskioko.tvmaniac.domain.whatsnew

import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate

private const val SEPARATOR = " | "
private const val HEADER = "# "

@Inject
public class ChangeLogInteractor(
    private val whatsNewConfig: WhatsNewConfig,
) {
    public val hasReleases: Boolean
        get() = releases().isNotEmpty()

    public fun releases(): List<Release> {
        val lines = whatsNewConfig.changeLog.lines().filter { it.isNotBlank() }
        val headers = lines.indices.filter { lines[it].startsWith(HEADER) }
        return headers.mapIndexedNotNull { position, start ->
            val end = headers.getOrElse(position + 1) { lines.size }
            buildRelease(header = lines[start].removePrefix(HEADER), changes = lines.subList(start + 1, end))
        }
    }

    private fun buildRelease(header: String, changes: List<String>): Release? {
        val date = LocalDate.Formats.ISO.parseOrNull(header.substringAfter(SEPARATOR)) ?: return null
        return Release(version = header.substringBefore(SEPARATOR), date = date, changes = changes.map(::buildChange))
    }

    private fun buildChange(line: String): Change {
        val label = line.substringBefore(SEPARATOR)
        val text = line.substringAfter(SEPARATOR)
        return Change(
            type = ChangeType.entries.firstOrNull { it.name == label } ?: ChangeType.Improved,
            title = text.substringBefore(SEPARATOR),
            description = text.substringAfter(SEPARATOR),
        )
    }
}
