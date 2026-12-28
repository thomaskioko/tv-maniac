package com.thomaskioko.tvmaniac.domain.user

import com.thomaskioko.tvmaniac.accountmanager.api.ProviderFeatures
import com.thomaskioko.tvmaniac.core.base.interactor.Interactor
import com.thomaskioko.tvmaniac.core.base.model.AppCoroutineDispatchers
import com.thomaskioko.tvmaniac.data.user.api.UserRepository
import com.thomaskioko.tvmaniac.lists.api.ListRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Inject
@SingleIn(AppScope::class)
public class UpdateUserProfileData(
    private val userRepository: UserRepository,
    private val listRepository: ListRepository,
    private val activeProviderFeatures: () -> ProviderFeatures,
    private val dispatchers: AppCoroutineDispatchers,
) : Interactor<UpdateUserProfileData.Params>() {

    private val refreshMutex = Mutex()

    override suspend fun doWork(params: Params): Unit = refreshMutex.withLock {
        withContext(dispatchers.io) {
            userRepository.fetchUserProfile(
                username = params.username,
                forceRefresh = params.forceRefresh,
            )

            val slug = userRepository.getCurrentUser()?.slug ?: return@withContext

            userRepository.fetchUserStats(
                slug = slug,
                forceRefresh = params.forceRefresh,
            )

            if (activeProviderFeatures().supportsLists) {
                listRepository.syncPendingLists(slug = slug)
                listRepository.fetchUserLists(
                    slug = slug,
                    forceRefresh = params.forceRefresh,
                )
            }
        }
    }

    public data class Params(
        val username: String = "me",
        val forceRefresh: Boolean = false,
    )
}
