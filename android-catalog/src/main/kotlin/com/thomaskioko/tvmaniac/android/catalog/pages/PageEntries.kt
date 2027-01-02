package com.thomaskioko.tvmaniac.android.catalog.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import java.util.Locale

@Composable
internal fun PageColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.xSmall),
        content = content,
    )
}

@Composable
internal fun Section(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = TvManiacSpacing.medium),
    )
}

@Composable
internal fun EntryRow(value: String, sample: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) { sample() }
        Text(text = value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun NamedEntry(
    name: String,
    value: String,
    sample: @Composable () -> Unit = {},
) {
    EntryRow(value = value) {
        sample()
        Text(text = name, style = MaterialTheme.typography.bodyMedium)
    }
}

internal fun Dp.label(): String = "${value.label()} dp"

internal fun Float.label(): String = "%.2f".format(Locale.ROOT, this).trimEnd('0').trimEnd('.')
