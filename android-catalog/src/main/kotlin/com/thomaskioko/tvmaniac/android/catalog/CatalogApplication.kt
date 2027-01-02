package com.thomaskioko.tvmaniac.android.catalog

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import kotlinx.coroutines.Dispatchers

public class CatalogApplication : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .dispatcher(Dispatchers.Main.immediate)
        .allowHardware(false)
        .build()
}
