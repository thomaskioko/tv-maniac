package com.thomaskioko.tvmaniac.compose.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.SuccessResult
import kotlinx.coroutines.CompletableDeferred

internal const val IMAGE_URL = "https://image.test/image.jpg"

internal fun showImage(
    context: Context,
    color: Color,
    dataSource: DataSource = DataSource.NETWORK,
    loaded: CompletableDeferred<Unit> = CompletableDeferred(Unit),
    fails: Boolean = false,
    rightColor: Color = color,
) {
    val bitmap = Bitmap.createBitmap(280, 100, Bitmap.Config.ARGB_8888).apply {
        eraseColor(color.toArgb())
        Canvas(this).drawRect(width / 2f, 0f, width.toFloat(), height.toFloat(), Paint().apply { this.color = rightColor.toArgb() })
    }
    Coil.setImageLoader(
        ImageLoader.Builder(context)
            .components {
                add(
                    Interceptor { chain ->
                        loaded.await()
                        if (fails) {
                            ErrorResult(null, chain.request, IllegalStateException("No image"))
                        } else {
                            SuccessResult(BitmapDrawable(context.resources, bitmap), chain.request, dataSource)
                        }
                    },
                )
            }
            .build(),
    )
}

internal fun SemanticsNodeInteraction.colorAt(heightShare: Float, fromCenter: Int = 0): Color {
    val bitmap = captureToImage().asAndroidBitmap()
    return Color(bitmap.getPixel(bitmap.width / 2 + fromCenter, (bitmap.height * heightShare).toInt()))
}

internal fun SemanticsNodeInteraction.hasPixelOf(color: Color): Boolean {
    val bitmap = captureToImage().asAndroidBitmap()
    val argb = color.toArgb()
    return (0 until bitmap.width).any { x -> (0 until bitmap.height).any { y -> bitmap.getPixel(x, y) == argb } }
}
