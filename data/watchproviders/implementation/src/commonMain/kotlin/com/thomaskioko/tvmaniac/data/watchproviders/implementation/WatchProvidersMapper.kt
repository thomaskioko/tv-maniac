package com.thomaskioko.tvmaniac.data.watchproviders.implementation

import com.thomaskioko.tvmaniac.data.watchproviders.api.WatchOfferType
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.ShowId
import com.thomaskioko.tvmaniac.db.Watch_providers
import com.thomaskioko.tvmaniac.tmdb.api.model.CountryWatchProviders
import com.thomaskioko.tvmaniac.tmdb.api.model.WatchProviderEntry
import com.thomaskioko.tvmaniac.util.api.FormatterUtil
import dev.zacsweers.metro.Inject

@Inject
public class WatchProvidersMapper(
    private val formatterUtil: FormatterUtil,
) {

    public fun mapToRows(
        results: Map<String, CountryWatchProviders>,
        country: String,
        tmdbId: Long,
        showId: Id<ShowId>,
    ): List<Watch_providers> {
        val offers = results[country] ?: return emptyList()
        return offers.toServices().mapIndexed { index, service ->
            Watch_providers(
                id = Id(service.entry.providerId.toLong()),
                tmdb_id = Id(tmdbId),
                show_id = showId,
                logo_path = service.entry.logoPath?.let { formatterUtil.formatTmdbPosterPath(it) },
                name = service.entry.providerName,
                country = country,
                offer_types = service.offerTypes.joinToString(",") { it.name },
                display_order = index.toLong(),
            )
        }
    }

    private fun CountryWatchProviders.toServices(): List<Service> {
        val services = mutableListOf<Service>()
        WatchOfferType.entries.forEach { offerType ->
            entriesOf(offerType)
                .dedupedByBrand { it.providerName }
                .forEach { entry ->
                    val service = services.firstOrNull { service -> service.entries.any { it.isSameService(entry) } }
                        ?: Service(entry).also(services::add)
                    service.entries.add(entry)
                    service.offerTypes.add(offerType)
                }
        }
        return services
    }

    private fun CountryWatchProviders.entriesOf(offerType: WatchOfferType): List<WatchProviderEntry> =
        when (offerType) {
            WatchOfferType.STREAM -> flatrate
            WatchOfferType.FREE -> free
            WatchOfferType.ADS -> ads
        }

    private fun WatchProviderEntry.isSameService(other: WatchProviderEntry): Boolean =
        providerId == other.providerId || providerName.toBrandWords() == other.providerName.toBrandWords()

    private class Service(
        val entry: WatchProviderEntry,
        val entries: MutableSet<WatchProviderEntry> = mutableSetOf(entry),
        val offerTypes: MutableSet<WatchOfferType> = mutableSetOf(),
    )
}
