package com.thomaskioko.tvmaniac.android.catalog

import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.thomaskioko.tvmaniac.compose.theme.TvManiacTheme
import com.thomaskioko.tvmaniac.core.theme.api.Theme

public class CatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val deviceTheme = if (isSystemInDarkTheme()) Theme.DARK_THEME else Theme.LIGHT_THEME
            var theme by rememberSaveable { mutableStateOf(deviceTheme) }
            var page by rememberSaveable { mutableStateOf<CatalogPage?>(null) }

            LaunchedEffect(theme) {
                val barStyle = if (theme.isDark) {
                    SystemBarStyle.dark(TRANSPARENT)
                } else {
                    SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            BackHandler(enabled = page != null) { page = null }

            TvManiacTheme(appTheme = theme) {
                CatalogScreen(
                    page = page,
                    onPageChange = { page = it },
                    onThemeChange = { theme = it },
                )
            }
        }
    }
}
