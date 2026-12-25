package com.thomaskioko.tvmaniac.data.people.testing

import com.thomaskioko.tvmaniac.data.people.api.PersonRepository
import com.thomaskioko.tvmaniac.db.Person
import com.thomaskioko.tvmaniac.db.PersonShowCredits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

public class FakePersonRepository : PersonRepository {

    private val people = MutableStateFlow<Map<Long, Person>>(emptyMap())
    private val showCredits = MutableStateFlow<Map<Long, List<PersonShowCredits>>>(emptyMap())
    private val fetches = mutableListOf<Pair<Long, Boolean>>()
    private var fetchResult: Result<Unit> = Result.success(Unit)

    public fun setPerson(value: Person) {
        people.update { it + (value.id.id to value) }
    }

    public fun setShowCredits(personId: Long, value: List<PersonShowCredits>) {
        showCredits.update { it + (personId to value) }
    }

    public fun setFetchResult(result: Result<Unit>) {
        fetchResult = result
    }

    public fun recordedFetches(): List<Pair<Long, Boolean>> = fetches.toList()

    override suspend fun fetchPerson(id: Long, forceRefresh: Boolean) {
        fetches += id to forceRefresh
        fetchResult.getOrThrow()
    }

    override fun observePerson(id: Long): Flow<Person?> = people.map { it[id] }

    override fun observePersonShowCredits(id: Long): Flow<List<PersonShowCredits>> =
        showCredits.map { it[id].orEmpty() }
}
