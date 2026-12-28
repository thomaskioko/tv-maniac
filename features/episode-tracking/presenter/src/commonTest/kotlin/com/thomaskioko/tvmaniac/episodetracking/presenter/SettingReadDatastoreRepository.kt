package com.thomaskioko.tvmaniac.episodetracking.presenter

import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.datastore.testing.FakeDatastoreRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

internal class SettingReadDatastoreRepository(
    private val readSetting: suspend () -> Boolean,
) : DatastoreRepository by FakeDatastoreRepository() {
    override fun observeCustomWatchDateEnabled(): Flow<Boolean> = flow { emit(readSetting()) }
}
