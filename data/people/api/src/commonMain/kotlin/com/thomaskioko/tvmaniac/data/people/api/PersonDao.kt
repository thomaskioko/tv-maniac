package com.thomaskioko.tvmaniac.data.people.api

import com.thomaskioko.tvmaniac.db.CastId
import com.thomaskioko.tvmaniac.db.Id
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import com.thomaskioko.tvmaniac.db.Person_show_credits
import kotlinx.coroutines.flow.Flow

public interface PersonDao {
    public fun upsert(person: Person)

    public fun upsertShowCredit(credit: Person_show_credits)

    public fun deleteShowCredits(personId: Id<CastId>)

    public fun observePerson(personId: Long): Flow<Person?>

    public fun observeShowCredits(personId: Long): Flow<List<PersonShowCredits>>
}
