package com.thomaskioko.tvmaniac.domain.continuewatching

import com.thomaskioko.tvmaniac.core.base.interactor.SubjectInteractor
import com.thomaskioko.tvmaniac.domain.continuewatching.model.UpNextSections
import com.thomaskioko.tvmaniac.upnext.api.UpNextRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Inject
public class ObserveUpNextSectionsInteractor(
    private val upNextRepository: UpNextRepository,
    private val mapper: UpNextSectionsMapper,
) : SubjectInteractor<String, UpNextSections>() {

    override fun createObservable(params: String): Flow<UpNextSections> {
        return upNextRepository.observeNextEpisodesForWatchlist()
            .map { episodes -> mapper.map(episodes.filter { it.isStarted }) }
            .map { sections -> sections.filterByQuery(params) }
    }
}
