package com.example.quickcapture

import com.example.quickcapture.data.ItemType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ItemRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun add_trimsText_andNotifiesWidget() = runTest {
        val t = TestRepo()
        val id = t.repository.add(ItemType.IDEA, "  balcony zine  ")
        assertEquals("balcony zine", t.repository.getItem(id!!)!!.text)
        assertEquals(1, t.changes)
    }

    @Test
    fun add_rejectsBlankText() = runTest {
        val t = TestRepo()
        assertNull(t.repository.add(ItemType.TASK, "   "))
        assertEquals(0, t.changes)
        assertTrue(t.repository.observeAll().first().isEmpty())
    }

    @Test
    fun list_isPinnedFirstThenNewest() = runTest {
        val t = TestRepo()
        val old = t.repository.add(ItemType.IDEA, "old")!!
        t.now = 2_000
        val mid = t.repository.add(ItemType.IDEA, "mid")!!
        t.now = 3_000
        val new = t.repository.add(ItemType.IDEA, "new")!!
        t.repository.setPinned(old, true)

        assertEquals(listOf(old, new, mid), t.repository.observeAll().first().map { it.id })
    }

    @Test
    fun widgetList_putsDoneItemsLast_andRespectsLimit() = runTest {
        val t = TestRepo()
        val a = t.repository.add(ItemType.SHOPPING, "oat milk")!!
        t.now = 2_000
        val b = t.repository.add(ItemType.SHOPPING, "bread")!!
        t.now = 3_000
        val c = t.repository.add(ItemType.SHOPPING, "eggs")!!
        t.repository.setDone(c, true)

        assertEquals(listOf(b, a, c), t.repository.observeRecent(6).first().map { it.id })
        assertEquals(listOf(b, a), t.repository.observeRecent(2).first().map { it.id })
    }

    @Test
    fun toggleDone_flipsState_andNotifiesWidget() = runTest {
        val t = TestRepo()
        val id = t.repository.add(ItemType.TASK, "call the vet")!!
        t.repository.toggleDone(id)
        assertTrue(t.repository.getItem(id)!!.done)
        t.repository.toggleDone(id)
        assertFalse(t.repository.getItem(id)!!.done)
        assertEquals(3, t.changes)
    }

    @Test
    fun reminder_isScheduledOnAdd_andCancelledWhenDone() = runTest {
        val t = TestRepo()
        val id = t.repository.add(ItemType.REMINDER, "water plants", reminderAt = 50_000)!!
        assertEquals(50_000L, t.reminders.scheduled[id])

        t.repository.setDone(id, true)
        assertNull(t.reminders.scheduled[id])

        t.repository.setDone(id, false)
        assertEquals(50_000L, t.reminders.scheduled[id])
    }

    @Test
    fun reminderTime_isDroppedForOtherTypes() = runTest {
        val t = TestRepo()
        val id = t.repository.add(ItemType.TASK, "not a reminder", reminderAt = 50_000)!!
        assertNull(t.repository.getItem(id)!!.reminderAt)
        assertTrue(t.reminders.scheduled.isEmpty())
    }

    @Test
    fun update_withNewTime_reschedulesAFiredReminder() = runTest {
        val t = TestRepo()
        val id = t.repository.add(ItemType.REMINDER, "stretch", reminderAt = 50_000)!!
        t.repository.markReminderNotified(id)
        assertTrue(t.repository.pendingReminders().isEmpty())

        t.repository.update(t.repository.getItem(id)!!.copy(reminderAt = 90_000))

        assertEquals(90_000L, t.reminders.scheduled[id])
        assertEquals(listOf(id), t.repository.pendingReminders().map { it.id })
    }

    @Test
    fun update_changingTypeAwayFromReminder_cancelsTheAlarm() = runTest {
        val t = TestRepo()
        val id = t.repository.add(ItemType.REMINDER, "stretch", reminderAt = 50_000)!!
        t.repository.update(t.repository.getItem(id)!!.copy(type = ItemType.IDEA))
        assertNull(t.reminders.scheduled[id])
        assertNull(t.repository.getItem(id)!!.reminderAt)
    }

    @Test
    fun delete_thenRestore_bringsBackTheSameItemAndAlarm() = runTest {
        val t = TestRepo()
        val id = t.repository.add(ItemType.REMINDER, "dentist", reminderAt = 50_000)!!
        val removed = t.repository.delete(id)
        assertNotNull(removed)
        assertNull(t.repository.getItem(id))
        assertNull(t.reminders.scheduled[id])

        t.repository.restore(removed!!)
        assertEquals(removed, t.repository.getItem(id))
        assertEquals(50_000L, t.reminders.scheduled[id])
    }

    @Test
    fun delete_keepsAudioUntilDiscarded() = runTest {
        val dir = tmp.newFolder("voice")
        val audio = File(dir, "a.m4a").apply { writeText("x") }
        val t = TestRepo(dir)
        val id = t.repository.add(ItemType.VOICE, "Voice note", audioPath = audio.absolutePath, audioDurationMs = 4_000)!!

        val removed = t.repository.delete(id)!!
        assertTrue("file must survive for Undo", audio.exists())
        t.repository.discardFiles(removed)
        assertFalse(audio.exists())
    }

    @Test
    fun sweepOrphanAudio_removesOnlyOldUnusedFiles() = runTest {
        val dir = tmp.newFolder("voice")
        val used = File(dir, "used.m4a").apply { writeText("x"); setLastModified(1_000) }
        val orphan = File(dir, "orphan.m4a").apply { writeText("x"); setLastModified(1_000) }
        val fresh = File(dir, "fresh.m4a").apply { writeText("x") }
        val t = TestRepo(dir)
        t.repository.add(ItemType.VOICE, "", audioPath = used.absolutePath, audioDurationMs = 1_000)
        t.now = System.currentTimeMillis()

        t.repository.sweepOrphanFiles()

        assertTrue(used.exists())
        assertFalse(orphan.exists())
        assertTrue("a recording in progress must not be swept", fresh.exists())
    }

    @Test
    fun handwrittenNote_canBeSavedWithoutText_andItsSketchIsCleanedUp() = runTest {
        val dir = tmp.newFolder("sketches")
        val sketch = File(dir, "s.png").apply { writeText("x") }
        val t = TestRepo()
        assertNull("blank text alone is still rejected", t.repository.add(ItemType.IDEA, " "))

        val id = t.repository.add(ItemType.IDEA, "Handwritten note", imagePath = sketch.absolutePath)!!
        assertEquals(sketch.absolutePath, t.repository.getItem(id)!!.imagePath)

        val removed = t.repository.delete(id)!!
        assertTrue("sketch must survive for Undo", sketch.exists())
        t.repository.discardFiles(removed)
        assertFalse(sketch.exists())
    }

    @Test
    fun photoNote_canBeSavedWithoutText_andKeepsItsPhotosInOrder() = runTest {
        val t = TestRepo()
        val id = t.repository.add(ItemType.SHOPPING, "", photos = listOf("/b.jpg", "/a.jpg"))!!
        assertEquals(listOf("/b.jpg", "/a.jpg"), t.repository.getItem(id)!!.photos)
    }

    @Test
    fun update_deletesOnlyThePhotosTakenOffTheNote() = runTest {
        val dir = tmp.newFolder("photos")
        val kept = File(dir, "kept.jpg").apply { writeText("x") }
        val dropped = File(dir, "dropped.jpg").apply { writeText("x") }
        val added = File(dir, "added.jpg").apply { writeText("x") }
        val t = TestRepo()
        val id = t.repository.add(ItemType.IDEA, "trip", photos = listOf(kept.absolutePath, dropped.absolutePath))!!

        t.repository.update(t.repository.getItem(id)!!.copy(photos = listOf(kept.absolutePath, added.absolutePath)))

        assertTrue(kept.exists())
        assertTrue(added.exists())
        assertFalse(dropped.exists())
        assertEquals(listOf(kept.absolutePath, added.absolutePath), t.repository.getItem(id)!!.photos)
    }

    @Test
    fun delete_keepsPhotosUntilDiscarded() = runTest {
        val dir = tmp.newFolder("photos")
        val photo = File(dir, "p.jpg").apply { writeText("x") }
        val t = TestRepo()
        val id = t.repository.add(ItemType.IDEA, "receipt", photos = listOf(photo.absolutePath))!!

        val removed = t.repository.delete(id)!!
        assertTrue("photo must survive for Undo", photo.exists())
        t.repository.discardFiles(removed)
        assertFalse(photo.exists())
    }

    @Test
    fun sweepOrphanFiles_alsoCoversPhotos() = runTest {
        val dir = tmp.newFolder("photos")
        val used = File(dir, "used.jpg").apply { writeText("x"); setLastModified(1_000) }
        val orphan = File(dir, "orphan.jpg").apply { writeText("x"); setLastModified(1_000) }
        val t = TestRepo(audioDir = tmp.newFolder("voice"), photoDir = dir)
        t.repository.add(ItemType.IDEA, "trip", photos = listOf(used.absolutePath))
        t.now = System.currentTimeMillis()

        t.repository.sweepOrphanFiles()

        assertTrue(used.exists())
        assertFalse(orphan.exists())
    }

    @Test
    fun sweep_forgetsPhotosWhoseFilesAreGone() = runTest {
        val dir = tmp.newFolder("photos")
        val here = File(dir, "here.jpg").apply { writeText("x") }
        val gone = File(dir, "gone.jpg")
        val t = TestRepo(audioDir = tmp.newFolder("voice"), photoDir = dir)
        val id = t.repository.add(ItemType.IDEA, "trip", photos = listOf(gone.absolutePath, here.absolutePath))!!
        val changesBefore = t.changes

        t.repository.sweepOrphanFiles()

        assertEquals(listOf(here.absolutePath), t.repository.getItem(id)!!.photos)
        assertEquals("the widget is told once", changesBefore + 1, t.changes)

        t.repository.sweepOrphanFiles()
        assertEquals("nothing left to tidy the second time", changesBefore + 1, t.changes)
    }

    @Test
    fun sweep_removesANoteThatWasOnlyLostPhotos_butKeepsOneWithText() = runTest {
        val dir = tmp.newFolder("photos")
        val gone = File(dir, "gone.jpg").absolutePath
        val t = TestRepo(audioDir = tmp.newFolder("voice"), photoDir = dir)
        val onlyPhotos = t.repository.add(ItemType.IDEA, "", photos = listOf(gone))!!
        val withText = t.repository.add(ItemType.IDEA, "receipt", photos = listOf(gone))!!

        t.repository.sweepOrphanFiles()

        assertNull(t.repository.getItem(onlyPhotos))
        assertEquals(emptyList<String>(), t.repository.getItem(withText)!!.photos)
        assertEquals("receipt", t.repository.getItem(withText)!!.text)
    }

    @Test
    fun export_mentionsPhotos() = runTest {
        val t = TestRepo()
        t.repository.add(ItemType.IDEA, "one", photos = listOf("/a.jpg"))
        t.now = 2_000
        t.repository.add(ItemType.IDEA, "two", photos = listOf("/a.jpg", "/b.jpg"))

        assertEquals(
            "IDEAS\n[ ] two (2 photos) - t2000\n[ ] one (1 photo) - t1000\n",
            t.repository.exportAsText(),
        )
    }

    @Test
    fun export_groupsByType_andMarksDoneItems() = runTest {
        val t = TestRepo()
        t.repository.add(ItemType.IDEA, "tiny zine")
        val milk = t.repository.add(ItemType.SHOPPING, "oat milk")!!
        t.repository.setDone(milk, true)

        assertEquals(
            "IDEAS\n[ ] tiny zine - t1000\n\nSHOPPING\n[x] oat milk - t1000\n",
            t.repository.exportAsText(),
        )
    }

    @Test
    fun export_isEmptyWhenThereAreNoItems() = runTest {
        assertEquals("", TestRepo().repository.exportAsText())
    }
}
