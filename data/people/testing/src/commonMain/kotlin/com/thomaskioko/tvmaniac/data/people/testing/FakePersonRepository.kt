package com.thomaskioko.tvmaniac.data.people.testing

import com.thomaskioko.tvmaniac.data.people.api.PersonRepository
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakePersonRepository : PersonRepository {

    private val person = MutableStateFlow<Person?>(null)
    private val showCredits = MutableStateFlow<List<PersonShowCredits>>(emptyList())
    private var fetchResult: Result<Unit> = Result.success(Unit)

    public fun setPerson(value: Person?) {
        person.value = value
    }

    public fun setShowCredits(value: List<PersonShowCredits>) {
        showCredits.value = value
    }

    public fun setFetchResult(result: Result<Unit>) {
        fetchResult = result
    }

    override suspend fun fetchPerson(id: Long, forceRefresh: Boolean) {
        fetchResult.getOrThrow()
    }

    override fun observePerson(id: Long): Flow<Person?> = person.asStateFlow()

    override fun observePersonShowCredits(id: Long): Flow<List<PersonShowCredits>> = showCredits.asStateFlow()
}
