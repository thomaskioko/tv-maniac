package com.thomaskioko.tvmaniac.data.people.implementation

import com.thomaskioko.tvmaniac.data.people.api.PersonDao
import com.thomaskioko.tvmaniac.data.people.api.PersonRepository
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import org.mobilenativefoundation.store.store5.impl.extensions.fresh
import org.mobilenativefoundation.store.store5.impl.extensions.get

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultPersonRepository(
    private val personDao: PersonDao,
    private val personStore: PersonStore,
) : PersonRepository {

    override suspend fun fetchPerson(id: Long, forceRefresh: Boolean) {
        if (forceRefresh) personStore.fresh(id) else personStore.get(id)
    }

    override fun observePerson(id: Long): Flow<Person?> =
        personDao.observePerson(id)

    override fun observePersonShowCredits(id: Long): Flow<List<PersonShowCredits>> =
        personDao.observeShowCredits(id)
}
