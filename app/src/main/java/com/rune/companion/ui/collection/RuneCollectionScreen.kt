package com.rune.companion.ui.collection

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.rune.companion.R
import com.rune.companion.ui.components.RunePlaceholderScreen

@Composable
fun RuneCollectionScreen(modifier: Modifier = Modifier) {
    RunePlaceholderScreen(
        title = stringResource(R.string.nav_collection),
        status = stringResource(R.string.collection_empty_message),
        modifier = modifier,
    )
}
