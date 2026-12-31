package com.thomaskioko.tvmaniac.compose.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult

internal fun showAsEveryImage(context: Context, color: (x: Int) -> Int) {
    val bitmap = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).apply {
        for (x in 0 until width) for (y in 0 until height) setPixel(x, y, color(x))
    }
    Coil.setImageLoader(
        ImageLoader.Builder(context)
            .components {
                add(Interceptor { chain -> SuccessResult(BitmapDrawable(context.resources, bitmap), chain.request, DataSource.MEMORY) })
            }
            .build(),
    )
}
