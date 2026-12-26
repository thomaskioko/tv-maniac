package com.thomaskioko.tvmaniac.data.people.implementation

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.people.api.PersonDao
import com.thomaskioko.tvmaniac.db.CastId
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import com.thomaskioko.tvmaniac.db.Person_show_credits
import com.thomaskioko.tvmaniac.db.TvManiacDatabase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
public class DefaultPersonDao(
    private val database: TvManiacDatabase,
    private val dispatcher: AppCoroutineDispatchers,
) : PersonDao {
    override fun upsert(person: Person) {
        database.personQueries.upsertPerson(person)
    }

    override fun upsertShowCredit(credit: Person_show_credits) {
        database.personQueries.upsertShowCredit(credit)
    }

    override fun deleteShowCredits(personId: Id<CastId>) {
        database.personQueries.deletePersonShowCredits(personId)
    }

    override fun observePerson(personId: Long): Flow<Person?> =
        database.personQueries.person(Id(personId)).asFlow().mapToOneOrNull(dispatcher.io)

    override fun observeShowCredits(personId: Long): Flow<List<PersonShowCredits>> =
        database.personQueries.personShowCredits(Id(personId)).asFlow().mapToList(dispatcher.io)
}
