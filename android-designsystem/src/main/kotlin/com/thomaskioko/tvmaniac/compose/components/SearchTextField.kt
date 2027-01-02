package com.thomaskioko.tvmaniac.compose.components

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.thomaskioko.tvmaniac.compose.components.ThemePreviews
import com.thomaskioko.tvmaniac.compose.components.TvManiacPreviewWrapperProvider
import com.thomaskioko.tvmaniac.compose.theme.TvManiacIconSize
import com.thomaskioko.tvmaniac.compose.theme.TvManiacOpacity
import com.thomaskioko.tvmaniac.compose.theme.TvManiacSpacing
import com.thomaskioko.tvmaniac.i18n.MR
import com.thomaskioko.tvmaniac.i18n.cd_clear_text
import com.thomaskioko.tvmaniac.i18n.resolve
import kotlinx.coroutines.launch

private val LeadingIconSize = TvManiacIconSize.large

@Composable
public fun SearchTextContainer(
    query: String,
    hint: String,
    scrollableState: ScrollableState,
    onQueryChanged: (String) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
    textFieldModifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isLoading: Boolean = false,
    onSubmit: () -> Unit = {},
    clearLabel: String = MR.strings.cd_clear_text.resolve(LocalContext.current),
    content: @Composable () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    val textState = remember {
        mutableStateOf(TextFieldValue(query, TextRange(query.length)))
    }
    val hasFocus = remember { mutableStateOf(false) }
    val sentQueries = remember { mutableListOf<String>() }

    LaunchedEffect(query) {
        val reply = sentQueries.indexOf(query)
        if (reply >= 0) {
            sentQueries.subList(0, reply + 1).clear()
        } else if (query != textState.value.text) {
            sentQueries.clear()
            textState.value = TextFieldValue(query, TextRange(query.length))
        }
    }

    LaunchedEffect(scrollableState) {
        snapshotFlow { scrollableState.isScrollInProgress }
            .collect { isScrolling ->
                if (isScrolling) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
            }
    }

    SearchTextFieldContent(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                )
            },
        textFieldModifier = textFieldModifier,
        textFieldValue = textState.value,
        hint = hint,
        keyboardType = keyboardType,
        isLoading = isLoading,
        clearLabel = clearLabel,
        onTextChanged = { newValue ->
            if (newValue.text != textState.value.text) sentQueries.add(newValue.text)
            textState.value = newValue
            onQueryChanged(newValue.text)
        },
        onFocusChanged = { hasFocus.value = it },
        onClearClick = {
            keyboardController?.hide()
            focusManager.clearFocus()
            if (textState.value.text.isNotEmpty()) sentQueries.add("")
            textState.value = TextFieldValue()
            onClearQuery()
        },
        onSubmit = {
            coroutineScope.launch {
                onSubmit()
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        },
        content = content,
    )
}

@Composable
private fun SearchTextFieldContent(
    textFieldValue: TextFieldValue,
    hint: String,
    keyboardType: KeyboardType,
    onTextChanged: (TextFieldValue) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onClearClick: () -> Unit,
    onSubmit: () -> Unit,
    clearLabel: String,
    modifier: Modifier = Modifier,
    textFieldModifier: Modifier = Modifier,
    isLoading: Boolean = false,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier) {
        SearchTextField(
            modifier = textFieldModifier
                .padding(horizontal = TvManiacSpacing.medium),
            onFocusChanged = onFocusChanged,
            textFieldValue = textFieldValue,
            onTextChanged = onTextChanged,
            hint = hint,
            keyboardType = keyboardType,
            isLoading = isLoading,
            onSubmit = onSubmit,
            onClearClick = onClearClick,
            clearLabel = clearLabel,
        )

        content()
    }
}

@Composable
private fun SearchTextField(
    onFocusChanged: (Boolean) -> Unit,
    textFieldValue: TextFieldValue,
    onTextChanged: (TextFieldValue) -> Unit,
    hint: String,
    keyboardType: KeyboardType,
    onSubmit: () -> Unit,
    onClearClick: () -> Unit,
    clearLabel: String,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    shape: Shape = MaterialTheme.shapes.medium,
) {
    OutlinedTextField(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { onFocusChanged(it.isFocused) },
        value = textFieldValue,
        onValueChange = onTextChanged,
        placeholder = {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        singleLine = true,
        maxLines = 1,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(
            onSearch = { onSubmit() },
        ),
        leadingIcon = {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(LeadingIconSize),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.muted),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.muted),
                )
            }
        },
        trailingIcon = {
            IconButton(onClick = onClearClick) {
                Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = clearLabel,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = TvManiacOpacity.muted),
                )
            }
        },
        shape = shape,
        colors = tvManiacTextFieldColors(),
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SearchTextFieldPreview() {
    SearchTextContainer(
        hint = "Enter Show Title",
        query = "",
        scrollableState = remember { LazyListState() },
        onClearQuery = {},
        onQueryChanged = {},
        content = {},
    )
}

@ThemePreviews
@PreviewWrapper(TvManiacPreviewWrapperProvider::class)
@Composable
private fun SearchTextFieldLoadingPreview() {
    SearchTextContainer(
        hint = "Enter Show Title",
        query = "loki",
        scrollableState = remember { LazyListState() },
        isLoading = true,
        onClearQuery = {},
        onQueryChanged = {},
        content = {},
    )
}
