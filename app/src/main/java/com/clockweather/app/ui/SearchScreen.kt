package com.clockweather.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.clockweather.app.R

/** Global search: type a word, get every setting, card and screen that matches; a tap goes straight there. */
@Composable
fun SearchScreen(onBack: () -> Unit, onOpen: (SearchAction) -> Unit) {
    val ctx = LocalContext.current
    val hebrew = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language.let { it == "he" || it == "iw" }
    val index = remember(hebrew) { SearchIndex.build(ctx, hebrew) }
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, index) { SearchIndex.find(index, query) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.search_title), stringResource(R.string.back), onBack)
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            label = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).focusRequester(focus),
        )
        when {
            query.isBlank() -> Text(stringResource(R.string.search_empty_hint), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            results.isEmpty() -> Text(stringResource(R.string.search_none, query), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            else -> LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
                items(results) { item ->
                    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onOpen(item.action) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(item.where, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}
