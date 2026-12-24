package com.thomaskioko.tvmaniac.genre

import androidx.paging.PagingConfig
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory

internal const val GENRE_PAGE_SIZE: Int = 10

internal const val GENRE_REFRESH_PAGES: Long = 2

internal val GENRE_PAGING_CONFIG: PagingConfig = PagingConfig(pageSize = GENRE_PAGE_SIZE)

internal fun genreShowsRequestId(slug: String, category: GenreShowCategory, page: Long): Long =
    "${slug}_${category.name}_$page".hashCode().toLong()
