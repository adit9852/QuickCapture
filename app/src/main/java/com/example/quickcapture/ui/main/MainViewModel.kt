package com.example.quickcapture.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quickcapture.data.Item
import com.example.quickcapture.data.ItemRepository
import com.example.quickcapture.data.ItemType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Filter chips on the home screen. */
enum class Filter(val type: ItemType?) {
    ALL(null),
    IDEAS(ItemType.IDEA),
    TASKS(ItemType.TASK),
    SHOPPING(ItemType.SHOPPING),
    REMINDERS(ItemType.REMINDER),
    VOICE(ItemType.VOICE),
}

data class HomeUiState(
    /** Items after search and filter, already sorted (pinned first, then newest). */
    val items: List<Item> = emptyList(),
    val query: String = "",
    val filter: Filter = Filter.ALL,
    /** False while the first database read is still running. */
    val loaded: Boolean = false,
    /** True when the database has no items at all (as opposed to no search results). */
    val isEmpty: Boolean = false,
    /** How many items there are in all, whatever the search and filter say. */
    val total: Int = 0,
)

/** State and actions for the main list and the detail screen. */
class MainViewModel(
    private val repository: ItemRepository,
    private val appScope: CoroutineScope,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(Filter.ALL)

    val uiState: StateFlow<HomeUiState> =
        combine(repository.observeAll(), query, filter) { all, q, f ->
            val needle = q.trim()
            HomeUiState(
                items = all.filter { item ->
                    (f.type == null || item.type == f.type) &&
                        (needle.isEmpty() || item.text.contains(needle, ignoreCase = true))
                },
                query = q,
                filter = f,
                loaded = true,
                isEmpty = all.isEmpty(),
                total = all.size,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private val _deleted = Channel<Item>(Channel.BUFFERED)

    /** Items that were just deleted; the home screen shows an Undo snackbar for each. */
    val deleted: Flow<Item> = _deleted.receiveAsFlow()

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: Filter) {
        filter.value = value
    }

    fun toggleDone(item: Item) {
        viewModelScope.launch { repository.setDone(item.id, !item.done) }
    }

    fun setPinned(id: Long, pinned: Boolean) {
        viewModelScope.launch { repository.setPinned(id, pinned) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id)?.let { _deleted.send(it) } }
    }

    fun undoDelete(item: Item) {
        viewModelScope.launch { repository.restore(item) }
    }

    /** The Undo window has passed: the recording or sketch (if any) can go too. */
    fun confirmDelete(item: Item) {
        appScope.launch { repository.discardFiles(item) }
    }

    /** Saves edits from the detail screen. Runs on the app scope because the screen closes at once. */
    fun saveEdit(item: Item) {
        appScope.launch { repository.update(item) }
    }

    suspend fun getItem(id: Long): Item? = repository.getItem(id)

    suspend fun exportText(): String = repository.exportAsText()
}
