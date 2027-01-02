package com.thomaskioko.tvmaniac.android.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.components.TvManiacTopBar
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.core.theme.api.Theme
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_back

private val themes = Theme.entries - Theme.SYSTEM_THEME

@Composable
internal fun CatalogScreen(
    page: CatalogPage?,
    onPageChange: (CatalogPage?) -> Unit,
    onThemeChange: (Theme) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TvManiacTopBar(
                title = { Text(page?.title ?: "Catalog") },
                navigationIcon = { if (page != null) BackButton(onClick = { onPageChange(null) }) },
                actions = { ThemeMenu(onThemeChange = onThemeChange) },
            )
        },
    ) { padding ->
        key(page) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(padding),
            ) {
                if (page == null) PageList(onPageClick = onPageChange) else page.content()
            }
        }
    }
}

@Composable
private fun PageList(onPageClick: (CatalogPage) -> Unit) {
    CatalogPage.entries.forEach { page ->
        Text(
            text = page.title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onPageClick(page) }
                .padding(TvManiacSpacing.medium),
        )
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(MR.strings.cd_back.resourceId),
        )
    }
}

@Composable
private fun ThemeMenu(onThemeChange: (Theme) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(
            onClick = { expanded = true },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) { Text("Theme") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            themes.forEach { theme ->
                DropdownMenuItem(
                    text = { Text(theme.name.removeSuffix("_THEME").lowercase().replaceFirstChar(Char::uppercase)) },
                    onClick = {
                        onThemeChange(theme)
                        expanded = false
                    },
                )
            }
        }
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun CatalogScreenPreview() {
    CatalogScreen(page = null, onPageChange = {}, onThemeChange = {})
}
