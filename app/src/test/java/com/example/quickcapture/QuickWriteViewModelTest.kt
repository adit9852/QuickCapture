package com.example.quickcapture

import com.example.quickcapture.data.Draft
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.quickwrite.QuickWriteViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuickWriteViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val t = TestRepo()
    private val drafts = FakeDraftStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(type: ItemType? = null) =
        QuickWriteViewModel(t.repository, drafts, this, type, clock = { 0L })

    @Test
    fun save_addsItem_clearsDraft_andClosesDialog() = scope.runTest {
        drafts.draft = Draft("old draft", ItemType.IDEA)
        val vm = viewModel()
        vm.onTextChange("Oat milk")
        vm.onTypeChange(ItemType.SHOPPING)

        assertTrue(vm.save())

        val item = t.repository.observeAll().first().single()
        assertEquals("Oat milk", item.text)
        assertEquals(ItemType.SHOPPING, item.type)
        assertNull(drafts.draft)
    }

    @Test
    fun save_withBlankText_doesNothing() = scope.runTest {
        val vm = viewModel()
        vm.onTextChange("   ")
        assertFalse(vm.state.canSave)
        assertFalse(vm.save())
        assertTrue(t.repository.observeAll().first().isEmpty())
    }

    @Test
    fun dismiss_keepsTextAsDraft() = scope.runTest {
        val vm = viewModel()
        vm.onTextChange("half a thought")
        vm.onTypeChange(ItemType.TASK)
        vm.persistDraft()
        assertEquals(Draft("half a thought", ItemType.TASK), drafts.draft)
    }

    @Test
    fun dismiss_afterSave_doesNotBringTheDraftBack() = scope.runTest {
        val vm = viewModel()
        vm.onTextChange("done")
        vm.save()
        vm.persistDraft()
        assertNull(drafts.draft)
    }

    @Test
    fun dismiss_withEmptyText_clearsAnOldDraft() = scope.runTest {
        drafts.draft = Draft("old", ItemType.IDEA)
        val vm = viewModel()
        vm.onTextChange("")
        vm.persistDraft()
        assertNull(drafts.draft)
    }

    @Test
    fun draft_isRestoredOnOpen() = scope.runTest {
        drafts.draft = Draft("half a thought", ItemType.TASK)
        val vm = viewModel()
        assertEquals("half a thought", vm.state.text)
        assertEquals(ItemType.TASK, vm.state.type)
        assertTrue(vm.state.draftRestored)
    }

    @Test
    fun requestedType_winsOverDraftType() = scope.runTest {
        drafts.draft = Draft("eggs", ItemType.IDEA)
        val vm = viewModel(type = ItemType.SHOPPING)
        assertEquals("eggs", vm.state.text)
        assertEquals(ItemType.SHOPPING, vm.state.type)
    }

    @Test
    fun reminder_savesChosenTime_andSchedulesAlarm() = scope.runTest {
        val vm = viewModel(type = ItemType.REMINDER)
        assertTrue("default is a future full hour", vm.state.reminderAt > 0)
        vm.onTextChange("Water the plants")
        vm.onReminderChange(123_000)
        vm.save()

        val item = t.repository.observeAll().first().single()
        assertEquals(123_000L, item.reminderAt)
        assertEquals(123_000L, t.reminders.scheduled[item.id])
    }

    @Test
    fun reminderTime_isNotSavedForOtherTypes() = scope.runTest {
        val vm = viewModel(type = ItemType.IDEA)
        vm.onTextChange("just an idea")
        vm.save()
        assertNull(t.repository.observeAll().first().single().reminderAt)
    }
}
