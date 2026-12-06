package com.example.quickcapture

import com.example.quickcapture.audio.AudioRecorder
import com.example.quickcapture.data.DefaultItemRepository
import com.example.quickcapture.data.Draft
import com.example.quickcapture.data.DraftStore
import com.example.quickcapture.data.Item
import com.example.quickcapture.data.ItemDao
import com.example.quickcapture.data.ReminderScheduling
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.File

/** In-memory ItemDao with the same ordering rules as the SQL queries. */
class FakeItemDao : ItemDao {
    private val rows = MutableStateFlow<List<Item>>(emptyList())
    private var nextId = 1L

    private val appOrder = compareByDescending<Item> { it.pinned }.thenByDescending { it.createdAt }.thenByDescending { it.id }
    private val widgetOrder = compareBy<Item> { it.done }.then(appOrder)

    override fun observeAll(): Flow<List<Item>> = rows.map { it.sortedWith(appOrder) }
    override fun observeRecent(limit: Int): Flow<List<Item>> = rows.map { it.sortedWith(widgetOrder).take(limit) }
    override fun observeById(id: Long): Flow<Item?> = rows.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun getById(id: Long): Item? = rows.value.firstOrNull { it.id == id }
    override suspend fun getAll(): List<Item> = rows.value.sortedWith(appOrder)
    override suspend fun getPendingReminders(): List<Item> =
        rows.value.filter { it.reminderAt != null && !it.done && !it.reminderNotified }

    override suspend fun insert(item: Item): Long {
        val id = if (item.id == 0L) nextId++ else item.id
        rows.value = rows.value.filterNot { it.id == id } + item.copy(id = id)
        return id
    }

    override suspend fun update(item: Item) {
        rows.value = rows.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun deleteById(id: Long) {
        rows.value = rows.value.filterNot { it.id == id }
    }
}

class FakeReminders : ReminderScheduling {
    val scheduled = mutableMapOf<Long, Long>()
    override fun schedule(item: Item) {
        scheduled[item.id] = item.reminderAt!!
    }

    override fun cancel(itemId: Long) {
        scheduled.remove(itemId)
    }
}

class FakeDraftStore(var draft: Draft? = null) : DraftStore {
    override suspend fun loadDraft() = draft
    override suspend fun saveDraft(draft: Draft) {
        this.draft = draft
    }

    override suspend fun clearDraft() {
        draft = null
    }
}

class FakeRecorder(var canStart: Boolean = true, var duration: Long = 3_000) : AudioRecorder {
    var recording = false
    override fun start(file: File): Boolean {
        if (canStart) {
            file.writeText("audio")
            recording = true
        }
        return canStart
    }

    override fun amplitude() = 0.5f
    override fun stop(): Long {
        recording = false
        return duration
    }
}

/** A real repository over fakes, with a clock the test controls. */
class TestRepo(
    audioDir: File = File(System.getProperty("java.io.tmpdir"), "qc-test-audio"),
    photoDir: File? = null,
) {
    var now = 1_000L
    var changes = 0
    val dao = FakeItemDao()
    val reminders = FakeReminders()
    val repository = DefaultItemRepository(
        dao = dao,
        reminders = reminders,
        audioDir = audioDir,
        photoDir = photoDir,
        clock = { now },
        formatTime = { "t$it" },
        onChanged = { changes++ },
    )
}
