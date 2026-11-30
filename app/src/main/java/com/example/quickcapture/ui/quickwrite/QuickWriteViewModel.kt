package com.example.quickcapture.ui.quickwrite

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quickcapture.data.Draft
import com.example.quickcapture.data.DraftStore
import com.example.quickcapture.data.ItemRepository
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.util.Format
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

data class QuickWriteState(
    val text: String = "",
    val type: ItemType = ItemType.IDEA,
    /** Used only when [type] is REMINDER. */
    val reminderAt: Long = 0,
    /** True when the text came back from an earlier, unsaved session. */
    val draftRestored: Boolean = false,
) {
    val canSave: Boolean get() = text.isNotBlank()
}

/**
 * State of the pen dialog.
 *
 * Saving and draft writes run on [appScope], not viewModelScope, because the dialog
 * closes in the same instant and its own scope is cancelled with it.
 *
 * @param requestedType type preselected by the launcher (checkbox, cart or bell on the widget), if any
 */
class QuickWriteViewModel(
    private val repository: ItemRepository,
    private val drafts: DraftStore,
    private val appScope: CoroutineScope,
    requestedType: ItemType?,
    clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    var state by mutableStateOf(
        QuickWriteState(type = requestedType ?: ItemType.IDEA, reminderAt = Format.nextFullHour(clock())),
    )
        private set

    private var saved = false

    init {
        viewModelScope.launch {
            val draft = drafts.loadDraft() ?: return@launch
            // Do not overwrite anything typed while the draft was loading.
            if (state.text.isEmpty()) {
                state = state.copy(
                    text = draft.text,
                    type = requestedType ?: draft.type,
                    draftRestored = true,
                )
            }
        }
    }

    fun onTextChange(text: String) {
        state = state.copy(text = text)
    }

    fun onTypeChange(type: ItemType) {
        state = state.copy(type = type)
    }

    fun onReminderChange(at: Long) {
        state = state.copy(reminderAt = at)
    }

    /** Saves the item. Returns true when the dialog should close (it never waits for the write). */
    fun save(): Boolean {
        val current = state
        if (!current.canSave) return false
        saved = true
        appScope.launch {
            repository.add(
                type = current.type,
                text = current.text,
                reminderAt = current.reminderAt.takeIf { current.type == ItemType.REMINDER },
            )
            drafts.clearDraft()
        }
        return true
    }

    /** Called when the dialog goes away. Keeps unsaved text for next time. */
    fun persistDraft() {
        if (saved) return
        val current = state
        appScope.launch {
            if (current.text.isBlank()) drafts.clearDraft() else drafts.saveDraft(Draft(current.text, current.type))
        }
    }
}
