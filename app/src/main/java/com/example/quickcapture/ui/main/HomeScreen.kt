package com.example.quickcapture.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.quickcapture.R
import com.example.quickcapture.audio.Playback
import com.example.quickcapture.audio.VoicePlayer
import com.example.quickcapture.data.Item
import com.example.quickcapture.ui.components.DotLogo
import com.example.quickcapture.ui.components.PillChip
import com.example.quickcapture.ui.components.QcIcon
import com.example.quickcapture.ui.components.iconRes
import com.example.quickcapture.ui.theme.LocalTypeColors

/** The full list: search, filter chips, cards with swipe-to-delete, and the capture buttons. */
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    player: VoicePlayer,
    onOpenItem: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onWrite: () -> Unit,
    onRecord: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by player.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.item_deleted)
    val undoLabel = stringResource(R.string.undo)

    // One Undo snackbar per deleted item. If Undo is not tapped, the recording is removed too.
    LaunchedEffect(Unit) {
        viewModel.deleted.collect { item ->
            val result = snackbar.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(item) else viewModel.confirmDelete(item)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val voice = LocalTypeColors.current.voice
                SmallFloatingActionButton(
                    onClick = onRecord,
                    modifier = Modifier.size(48.dp),
                    containerColor = voice.container,
                    contentColor = voice.content,
                    shape = RoundedCornerShape(16.dp),
                ) { QcIcon(R.drawable.ic_mic, stringResource(R.string.cd_record)) }
                FloatingActionButton(
                    onClick = onWrite,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(20.dp),
                ) { QcIcon(R.drawable.ic_pen, stringResource(R.string.cd_write)) }
            }
        },
    ) { padding ->
        HomeList(
            state = state,
            playback = playback,
            padding = padding,
            onQuery = viewModel::setQuery,
            onFilter = viewModel::setFilter,
            onOpenItem = onOpenItem,
            onOpenSettings = onOpenSettings,
            onToggleDone = viewModel::toggleDone,
            onTogglePin = { viewModel.setPinned(it.id, !it.pinned) },
            onTogglePlay = player::toggle,
            onDelete = { item ->
                if (playback.itemId == item.id) player.stop()
                viewModel.delete(item.id)
            },
            onWrite = onWrite,
        )
    }
}

@Composable
private fun HomeList(
    state: HomeUiState,
    playback: Playback,
    padding: PaddingValues,
    onQuery: (String) -> Unit,
    onFilter: (Filter) -> Unit,
    onOpenItem: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleDone: (Item) -> Unit,
    onTogglePin: (Item) -> Unit,
    onTogglePlay: (Item) -> Unit,
    onDelete: (Item) -> Unit,
    onWrite: () -> Unit,
) {
    // The field owns its text so typing is never delayed by the state round trip.
    var query by rememberSaveable { mutableStateOf(state.query) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            // Room for the two floating buttons so the last card is never hidden behind them.
            bottom = padding.calculateBottomPadding() + 152.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                DotLogo(size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = onOpenSettings) {
                    QcIcon(R.drawable.ic_settings, stringResource(R.string.settings), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        if (state.loaded && state.isEmpty) {
            item(key = "empty") { EmptyState(onWrite, Modifier.fillParentMaxHeight(0.75f)) }
            return@LazyColumn
        }

        item(key = "search") {
            SearchField(
                query = query,
                onQuery = {
                    query = it
                    onQuery(it)
                },
            )
        }
        item(key = "filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Filter.entries) { filter ->
                    val colors = filter.type?.let { LocalTypeColors.current.of(it) }
                    PillChip(
                        label = stringResource(filter.labelRes()),
                        selected = state.filter == filter,
                        onClick = { onFilter(filter) },
                        icon = filter.type?.iconRes(),
                        selectedContainer = colors?.container ?: MaterialTheme.colorScheme.primaryContainer,
                        selectedContent = colors?.content ?: MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        if (state.loaded && state.items.isEmpty()) {
            item(key = "no_results") {
                Text(
                    stringResource(R.string.no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                )
            }
        }

        items(state.items, key = { it.id }) { item ->
            SwipeToDelete(onDelete = { onDelete(item) }, modifier = Modifier.animateItem()) {
                ItemCard(
                    item = item,
                    playback = playback,
                    onClick = { onOpenItem(item.id) },
                    onToggleDone = { onToggleDone(item) },
                    onTogglePin = { onTogglePin(item) },
                    onTogglePlay = { onTogglePlay(item) },
                )
            }
        }
    }
}

private fun Filter.labelRes(): Int = when (this) {
    Filter.ALL -> R.string.filter_all
    Filter.IDEAS -> R.string.filter_ideas
    Filter.TASKS -> R.string.filter_tasks
    Filter.SHOPPING -> R.string.filter_shopping
    Filter.REMINDERS -> R.string.filter_reminders
    Filter.VOICE -> R.string.filter_voice
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QcIcon(R.drawable.ic_search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }) {
                QcIcon(R.drawable.ic_close, stringResource(R.string.cd_clear_search), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
    }
}

/** Swipe a card either way to delete it. A bin shows on whichever side is uncovered. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        onDismiss = { onDelete() },
        backgroundContent = {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QcIcon(R.drawable.ic_trash, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                Spacer(Modifier.weight(1f))
                QcIcon(R.drawable.ic_trash, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        },
    ) { content() }
}

@Composable
private fun EmptyState(onWrite: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(144.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(48.dp)),
            contentAlignment = Alignment.Center,
        ) { DotLogo(size = 88.dp) }
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onWrite, modifier = Modifier.heightIn(min = 48.dp), shape = CircleShape) {
            QcIcon(R.drawable.ic_pen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.empty_action), style = MaterialTheme.typography.labelLarge)
        }
    }
}
