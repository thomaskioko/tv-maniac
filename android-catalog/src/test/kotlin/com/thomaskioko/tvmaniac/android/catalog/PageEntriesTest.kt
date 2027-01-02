package com.thomaskioko.tvmaniac.android.catalog

import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.android.catalog.pages.label
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

internal class PageEntriesTest {
    private val locale = Locale.getDefault()

    @Before
    fun setUp() {
        Locale.setDefault(Locale.GERMANY)
    }

    @After
    fun tearDown() {
        Locale.setDefault(locale)
    }

    @Test
    fun `should show a value with no trailing zeros given a German device`() {
        assertEquals("16 dp", 16.dp.label())
        assertEquals("0.25", 0.25f.label())
    }
}
