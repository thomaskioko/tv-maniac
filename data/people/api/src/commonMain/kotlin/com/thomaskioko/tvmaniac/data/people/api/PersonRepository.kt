package com.thomaskioko.tvmaniac.data.people.api

import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import kotlinx.coroutines.flow.Flow

public interface PersonRepository {
    public suspend fun fetchPerson(id: Long, forceRefresh: Boolean = false)

    public fun observePerson(id: Long): Flow<Person?>

    public fun observePersonShowCredits(id: Long): Flow<List<PersonShowCredits>>
}
