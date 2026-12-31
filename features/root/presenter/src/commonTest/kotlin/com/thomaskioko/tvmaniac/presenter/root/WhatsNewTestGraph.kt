package com.thomaskioko.tvmaniac.presenter.root

import com.arkivanov.decompose.ComponentContext
import com.thomaskioko.tvmaniac.appconfig.AppMetadata
import com.thomaskioko.tvmaniac.appconfig.WhatsNewConfig
import com.thomaskioko.tvmaniac.core.base.coroutines.AppScopeLauncher
import com.thomaskioko.tvmaniac.datastore.api.DatastoreRepository
import com.thomaskioko.tvmaniac.i18n.api.Localizer
import com.thomaskioko.tvmaniac.navigation.Navigator
import com.thomaskioko.tvmaniac.whatsnew.presenter.WhatsNewPresenter
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph
internal interface WhatsNewTestGraph {
    val presenterFactory: WhatsNewPresenter.Factory

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides componentContext: ComponentContext,
            @Provides navigator: Navigator,
            @Provides datastoreRepository: DatastoreRepository,
            @Provides whatsNewConfig: WhatsNewConfig,
            @Provides appScopeLauncher: AppScopeLauncher,
            @Provides localizer: Localizer,
            @Provides appMetadata: AppMetadata,
        ): WhatsNewTestGraph
    }
}
