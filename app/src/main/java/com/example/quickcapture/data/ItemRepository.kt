package com.example.quickcapture.data

import kotlinx.coroutines.flow.Flow
import java.io.File
import java.text.DateFormat
import java.util.Date

/** Schedules and cancels reminder alarms. Implemented by ReminderScheduler; faked in tests. */
interface ReminderScheduling {
    fun schedule(item: Item)
    fun cancel(itemId: Long)
}

/** Single entry point for reading and changing items. */
interface ItemRepository {
    fun observeAll(): Flow<List<Item>>
    fun observeRecent(limit: Int): Flow<List<Item>>
    fun observeItem(id: Long): Flow<Item?>
    suspend fun getItem(id: Long): Item?

    /**
     * Adds an item and returns its id. Blank text is rejected (returns null) unless the item
     * carries a recording or a handwritten sketch.
     */
    suspend fun add(
        type: ItemType,
        text: String,
        reminderAt: Long? = null,
        audioPath: String? = null,
        audioDurationMs: Long? = null,
        imagePath: String? = null,
    ): Long?

    /** Saves edits to text, type, reminder time and done state. */
    suspend fun update(item: Item)
    suspend fun setDone(id: Long, done: Boolean)
    suspend fun toggleDone(id: Long)
    suspend fun setPinned(id: Long, pinned: Boolean)
    suspend fun markReminderNotified(id: Long)

    /** Removes the row and returns it so the caller can offer Undo. Its files are kept. */
    suspend fun delete(id: Long): Item?

    /** Puts back an item returned by [delete]. */
    suspend fun restore(item: Item)

    /** Deletes the recording and sketch of an item whose delete was not undone. */
    suspend fun discardFiles(item: Item)

    /** Removes recordings and sketches that no item points to (e.g. after process death during Undo). */
    suspend fun sweepOrphanFiles()

    suspend fun pendingReminders(): List<Item>

    /** All items as plain text, grouped by type. */
    suspend fun exportAsText(): String
}

/**
 * Room-backed repository. It is the only writer, and after every write it:
 *  - keeps the reminder alarm in sync, and
 *  - calls [onChanged] so the home-screen widget refreshes at once.
 */
class DefaultItemRepository(
    private val dao: ItemDao,
    private val reminders: ReminderScheduling,
    private val audioDir: File,
    private val sketchDir: File? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val formatTime: (Long) -> String = { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) },
    private val onChanged: suspend () -> Unit = {},
) : ItemRepository {

    override fun observeAll() = dao.observeAll()
    override fun observeRecent(limit: Int) = dao.observeRecent(limit)
    override fun observeItem(id: Long) = dao.observeById(id)
    override suspend fun getItem(id: Long) = dao.getById(id)

    override suspend fun add(
        type: ItemType,
        text: String,
        reminderAt: Long?,
        audioPath: String?,
        audioDurationMs: Long?,
        imagePath: String?,
    ): Long? {
        val clean = text.trim()
        if (clean.isEmpty() && type != ItemType.VOICE && imagePath == null) return null
        val now = clock()
        val item = Item(
            type = type,
            text = clean,
            createdAt = now,
            reminderAt = reminderAt.takeIf { type == ItemType.REMINDER },
            audioPath = audioPath.takeIf { type == ItemType.VOICE },
            audioDurationMs = audioDurationMs.takeIf { type == ItemType.VOICE },
            imagePath = imagePath,
        )
        val id = dao.insert(item)
        syncReminder(item.copy(id = id))
        onChanged()
        return id
    }

    override suspend fun update(item: Item) {
        val old = dao.getById(item.id) ?: return
        val reminderAt = item.reminderAt.takeIf { item.type == ItemType.REMINDER }
        val updated = item.copy(
            text = item.text.trim(),
            reminderAt = reminderAt,
            // A new time means the reminder has to fire again.
            reminderNotified = old.reminderNotified && old.reminderAt == reminderAt,
            updatedAt = clock(),
        )
        dao.update(updated)
        syncReminder(updated)
        onChanged()
    }

    override suspend fun setDone(id: Long, done: Boolean) {
        val item = dao.getById(id) ?: return
        if (item.done == done) return
        val updated = item.copy(done = done, updatedAt = clock())
        dao.update(updated)
        syncReminder(updated)
        onChanged()
    }

    override suspend fun toggleDone(id: Long) {
        val item = dao.getById(id) ?: return
        setDone(id, !item.done)
    }

    override suspend fun setPinned(id: Long, pinned: Boolean) {
        val item = dao.getById(id) ?: return
        if (item.pinned == pinned) return
        dao.update(item.copy(pinned = pinned, updatedAt = clock()))
        onChanged()
    }

    override suspend fun markReminderNotified(id: Long) {
        val item = dao.getById(id) ?: return
        dao.update(item.copy(reminderNotified = true))
    }

    override suspend fun delete(id: Long): Item? {
        val item = dao.getById(id) ?: return null
        dao.deleteById(id)
        reminders.cancel(id)
        onChanged()
        return item
    }

    override suspend fun restore(item: Item) {
        dao.insert(item)
        syncReminder(item)
        onChanged()
    }

    override suspend fun discardFiles(item: Item) {
        item.audioPath?.let { File(it).delete() }
        item.imagePath?.let { File(it).delete() }
    }

    override suspend fun sweepOrphanFiles() {
        val files = listOfNotNull(audioDir, sketchDir).flatMap { it.listFiles()?.toList().orEmpty() }
        if (files.isEmpty()) return
        val used = dao.getAll().flatMap { listOfNotNull(it.audioPath, it.imagePath) }.toSet()
        // Leave very fresh files alone: a recording or a save may be in progress.
        val cutoff = clock() - ORPHAN_GRACE_MS
        files.filter { it.absolutePath !in used && it.lastModified() < cutoff }.forEach { it.delete() }
    }

    override suspend fun pendingReminders() = dao.getPendingReminders()

    override suspend fun exportAsText(): String {
        val items = dao.getAll()
        if (items.isEmpty()) return ""
        return buildString {
            ItemType.entries.forEach { type ->
                val group = items.filter { it.type == type }
                if (group.isEmpty()) return@forEach
                if (isNotEmpty()) append('\n')
                append(type.exportTitle()).append('\n')
                group.forEach { item ->
                    append(if (item.done) "[x] " else "[ ] ")
                    append(item.text.ifBlank { "(no text)" })
                    item.reminderAt?.let { append(" (remind: ").append(formatTime(it)).append(')') }
                    item.audioDurationMs?.let { append(" (audio ").append(it / 1000).append("s)") }
                    if (item.imagePath != null) append(" (handwritten)")
                    append(" - ").append(formatTime(item.createdAt)).append('\n')
                }
            }
        }
    }

    /** An alarm exists only for open reminders that have not fired yet. */
    private fun syncReminder(item: Item) {
        if (item.reminderAt != null && !item.done && !item.reminderNotified) reminders.schedule(item)
        else reminders.cancel(item.id)
    }

    private fun ItemType.exportTitle() = when (this) {
        ItemType.IDEA -> "IDEAS"
        ItemType.TASK -> "TASKS"
        ItemType.SHOPPING -> "SHOPPING"
        ItemType.REMINDER -> "REMINDERS"
        ItemType.VOICE -> "VOICE NOTES"
    }

    private companion object {
        const val ORPHAN_GRACE_MS = 10 * 60 * 1000L
    }
}
