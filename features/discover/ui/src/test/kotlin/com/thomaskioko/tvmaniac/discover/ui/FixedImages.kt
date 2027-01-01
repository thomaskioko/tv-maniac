package com.thomaskioko.tvmaniac.discover.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.SuccessResult

internal const val HEADER_URL = "https://image.test/header.jpg"
internal const val NEXT_HEADER_URL = "https://image.test/next-header.jpg"
internal const val LOGO_URL = "https://image.test/logo.png"

private const val HEADER_COLOR = 0xFF2E6F8E.toInt()
private const val NEXT_HEADER_COLOR = 0xFF8F4E2E.toInt()
private const val LOGO_COLOR = 0xFFFFFFFF.toInt()

internal fun showFixedImages(context: Context, requested: MutableList<Any> = mutableListOf()) {
    val images = mapOf(
        HEADER_URL to plainBitmap(width = 270, height = 400) { eraseColor(HEADER_COLOR) },
        NEXT_HEADER_URL to plainBitmap(width = 270, height = 400) { eraseColor(NEXT_HEADER_COLOR) },
        LOGO_URL to plainBitmap(width = 560, height = 200) {
            Canvas(this).drawRoundRect(40f, 20f, 520f, 200f, 40f, 40f, Paint().apply { color = LOGO_COLOR })
        },
    )
    Coil.setImageLoader(
        ImageLoader.Builder(context)
            .components {
                add(
                    Interceptor { chain ->
                        requested.add(chain.request.data)
                        images[chain.request.data]
                            ?.let { SuccessResult(BitmapDrawable(context.resources, it), chain.request, DataSource.MEMORY_CACHE) }
                            ?: ErrorResult(null, chain.request, IllegalStateException("No image"))
                    },
                )
            }
            .build(),
    )
}

private fun plainBitmap(width: Int, height: Int, draw: Bitmap.() -> Unit) =
    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply(draw)
