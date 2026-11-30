package com.thomaskioko.tvmaniac.data.library.testing

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProviderSource
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.library.LibraryRemoteDataSource
import com.thomaskioko.tvmaniac.data.library.model.RemoteLibrary
import com.thomaskioko.tvmaniac.data.library.model.WatchlistShowIds
import com.thomaskioko.tvmaniac.data.library.model.WatchlistSyncResult

public class FakeLibraryRemoteDataSource : LibraryRemoteDataSource {

    override var provider: SyncProviderSource = SyncProviderSource.TRAKT

    private var libraryResponse: ApiResponse<RemoteLibrary> =
        ApiResponse.Success(RemoteLibrary(followedShows = emptyList(), droppedShows = emptyList()))
    private var addResponse: ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))
    private var removeResponse: ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))
    private var addDroppedResponse: ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))
    private var removeDroppedResponse: ApiResponse<WatchlistSyncResult> =
        ApiResponse.Success(WatchlistSyncResult(notFoundCount = 0))
    private var isRemovingShow: Boolean = false
    private val requests = mutableListOf<String>()
    private val addedShows = mutableListOf<List<WatchlistShowIds>>()
    private val removedShows = mutableListOf<List<WatchlistShowIds>>()
    private val addedDroppedShows = mutableListOf<List<WatchlistShowIds>>()
    private val removedDroppedShows = mutableListOf<List<WatchlistShowIds>>()

    override val isRemovingShowWhenEpisodeWatched: Boolean
        get() = isRemovingShow

    public fun setRemovingShowWhenEpisodeWatched(isRemoving: Boolean) {
        isRemovingShow = isRemoving
    }

    public fun setLibrary(library: RemoteLibrary) {
        libraryResponse = ApiResponse.Success(library)
    }

    public fun setLibrary(response: ApiResponse<RemoteLibrary>) {
        libraryResponse = response
    }

    public fun setAddResponse(response: ApiResponse<WatchlistSyncResult>) {
        addResponse = response
    }

    public fun setRemoveResponse(response: ApiResponse<WatchlistSyncResult>) {
        removeResponse = response
    }

    public fun setAddDroppedResponse(response: ApiResponse<WatchlistSyncResult>) {
        addDroppedResponse = response
    }

    public fun setRemoveDroppedResponse(response: ApiResponse<WatchlistSyncResult>) {
        removeDroppedResponse = response
    }

    public fun requests(): List<String> = requests

    public fun addedShows(): List<List<WatchlistShowIds>> = addedShows

    public fun removedShows(): List<List<WatchlistShowIds>> = removedShows

    public fun addedDroppedShows(): List<List<WatchlistShowIds>> = addedDroppedShows

    public fun removedDroppedShows(): List<List<WatchlistShowIds>> = removedDroppedShows

    override suspend fun getLibrary(): ApiResponse<RemoteLibrary> = libraryResponse

    override suspend fun addToWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        requests += "addToWatchlist"
        addedShows.add(shows)
        return addResponse
    }

    override suspend fun removeFromWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        requests += "removeFromWatchlist"
        removedShows.add(shows)
        return removeResponse
    }

    override suspend fun addToDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        requests += "addToDroppedShows"
        addedDroppedShows.add(shows)
        return addDroppedResponse
    }

    override suspend fun removeFromDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult> {
        requests += "removeFromDroppedShows"
        removedDroppedShows.add(shows)
        return removeDroppedResponse
    }
}
