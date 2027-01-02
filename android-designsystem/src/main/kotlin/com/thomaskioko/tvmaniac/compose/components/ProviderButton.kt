package com.thomaskioko.tvmaniac.compose.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.thomaskioko.tvmaniac.android.designsystem.R
import com.thomaskioko.tvmaniac.compose.theme.TvManiacBorder
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.compose.theme.full

@Composable
public fun ProviderButton(
    text: String,
    @DrawableRes logo: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        shape = MaterialTheme.shapes.full,
        border = BorderStroke(
            width = TvManiacBorder.thick,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
        ),
        contentPadding = PaddingValues(horizontal = TvManiacSpacing.large, vertical = TvManiacSpacing.medium),
    ) {
        Icon(
            painter = painterResource(id = logo),
            contentDescription = null,
            modifier = Modifier.size(TvManiacIconSize.large),
        )
        Spacer(modifier = Modifier.width(TvManiacSpacing.small))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun ProviderButtonPreview() {
    Column(
        modifier = Modifier.padding(TvManiacSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(TvManiacSpacing.small),
    ) {
        ProviderButton(text = "Continue with Trakt", logo = R.drawable.ic_trakt_mono, onClick = {})
        ProviderButton(text = "Continue with Simkl", logo = R.drawable.ic_simkl_mono, onClick = {})
    }
}
