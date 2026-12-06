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
import com.example.quickcapture.ui.components.InkState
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
    /** True while the handwriting pad is shown instead of the keyboard. */
    val drawing: Boolean = false,
    /** Photos attached so far (paths of the app's own copies). */
    val photos: List<String> = emptyList(),
) {
    val canSave: Boolean get() = text.isNotBlank() || photos.isNotEmpty()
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
    /** Name given to a handwritten note that has no typed text. */
    private val sketchTitle: String = "Handwritten note",
    /** Name given to a note that has photos but no typed text. */
    private val photoTitle: String = "Photo note",
    /** Removes photo files that ended up on no note. */
    private val deletePhotos: suspend (List<String>) -> Unit = {},
    clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    /** Strokes of the handwritten note, kept here so they survive rotation. */
    val ink = InkState()

    /** Once the user picks the keyboard by hand, a hovering pen no longer switches back. */
    private var keyboardChosen = false

    var state by mutableStateOf(
        QuickWriteState(type = requestedType ?: ItemType.IDEA, reminderAt = Format.nextFullHour(clock())),
    )
        private set

    private var saved = false

    /** The dialog went away without saving; photos that turn up after that are thrown away. */
    private var closed = false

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

    /** A stylus (S Pen) is hovering over or touching the dialog: bring up the handwriting pad. */
    fun onStylusNearby() {
        if (!state.drawing && !keyboardChosen) state = state.copy(drawing = true)
    }

    /** The Draw / Keyboard button. */
    fun toggleDrawing() {
        if (state.drawing) keyboardChosen = true
        state = state.copy(drawing = !state.drawing)
    }

    fun addPhotos(paths: List<String>) {
        if (saved || closed) {
            // They arrived after the dialog was done with: no note will ever hold them.
            appScope.launch { deletePhotos(paths) }
            return
        }
        state = state.copy(photos = state.photos + paths.filterNot { it in state.photos })
    }

    fun removePhoto(path: String) {
        state = state.copy(photos = state.photos - path)
        appScope.launch { deletePhotos(listOf(path)) }
    }

    /** The dialog was closed without saving: its photos belong to no note, so they go. */
    fun discardPhotos() {
        closed = true
        val paths = state.photos
        if (saved || paths.isEmpty()) return
        state = state.copy(photos = emptyList())
        appScope.launch { deletePhotos(paths) }
    }

    /**
     * Saves the item. Returns true when the dialog should close (it never waits for the write).
     *
     * @param writeSketch when the handwriting pad is showing, writes the drawing to a file and
     *   returns its path. Typed text, if any, becomes the note's caption.
     */
    fun save(writeSketch: (suspend () -> String?)? = null): Boolean {
        val current = state
        if (current.drawing) {
            if (writeSketch == null || ink.isEmpty) return false
        } else if (!current.canSave) {
            return false
        }
        saved = true
        appScope.launch {
            val imagePath = if (current.drawing) writeSketch?.invoke() ?: return@launch else null
            repository.add(
                type = current.type,
                text = current.text.ifBlank {
                    when {
                        imagePath != null -> sketchTitle
                        current.photos.isNotEmpty() -> photoTitle
                        else -> ""
                    }
                },
                reminderAt = current.reminderAt.takeIf { current.type == ItemType.REMINDER },
                imagePath = imagePath,
                photos = current.photos,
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
