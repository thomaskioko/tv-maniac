package com.thomaskioko.tvmaniac.domain.discover

import com.thomaskioko.tvmaniac.domain.discover.model.SectionKind
import com.thomaskioko.tvmaniac.genre.model.GenreShowCategory

internal fun SectionKind.toGenreShowCategory(): GenreShowCategory = when (this) {
    SectionKind.TRENDING -> GenreShowCategory.TRENDING
    SectionKind.POPULAR -> GenreShowCategory.POPULAR
    SectionKind.TOP_RATED -> GenreShowCategory.TOP_RATED
    SectionKind.COMING_SOON -> error("Coming Soon has months, not genres")
}
