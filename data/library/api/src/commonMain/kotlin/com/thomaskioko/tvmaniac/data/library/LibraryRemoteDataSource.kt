package com.thomaskioko.tvmaniac.data.library

import com.thomaskioko.tvmaniac.accountmanager.api.SyncProvider
import com.thomaskioko.tvmaniac.core.networkutil.api.model.ApiResponse
import com.thomaskioko.tvmaniac.data.library.model.RemoteLibrary
import com.thomaskioko.tvmaniac.data.library.model.WatchlistShowIds
import com.thomaskioko.tvmaniac.data.library.model.WatchlistSyncResult

public interface LibraryRemoteDataSource : SyncProvider {

    public val isRemovingShowWhenEpisodeWatched: Boolean

    public suspend fun getLibrary(): ApiResponse<RemoteLibrary>

    public suspend fun addToWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult>

    public suspend fun removeFromWatchlist(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult>

    public suspend fun addToDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult>

    public suspend fun removeFromDroppedShows(shows: List<WatchlistShowIds>): ApiResponse<WatchlistSyncResult>
}
