package com.example.quickcapture

import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.main.Filter
import com.example.quickcapture.ui.main.HomeUiState
import com.example.quickcapture.ui.main.MainViewModel
import com.example.quickcapture.ui.main.greetingRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
class MainViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val t = TestRepo()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Builds the ViewModel and keeps its state flow active for the length of the test. */
    private fun TestScope.viewModel(): MainViewModel {
        val vm = MainViewModel(t.repository, this)
        backgroundScope.launch(dispatcher) { vm.uiState.collect { } }
        return vm
    }

    private suspend fun seed() {
        t.repository.add(ItemType.IDEA, "Tiny zine about balcony plants")
        t.now = 2_000
        t.repository.add(ItemType.TASK, "Call the vet")
        t.now = 3_000
        t.repository.add(ItemType.SHOPPING, "Oat milk")
    }

    private fun HomeUiState.texts() = items.map { it.text }

    @Test
    fun emptyDatabase_isReportedAsEmpty() = scope.runTest {
        val vm = viewModel()
        assertTrue(vm.uiState.value.loaded)
        assertTrue(vm.uiState.value.isEmpty)
    }

    @Test
    fun items_areNewestFirst() = scope.runTest {
        seed()
        val vm = viewModel()
        assertEquals(listOf("Oat milk", "Call the vet", "Tiny zine about balcony plants"), vm.uiState.value.texts())
        assertFalse(vm.uiState.value.isEmpty)
    }

    @Test
    fun filter_showsOnlyThatType() = scope.runTest {
        seed()
        val vm = viewModel()
        vm.setFilter(Filter.TASKS)
        assertEquals(listOf("Call the vet"), vm.uiState.value.texts())
    }

    @Test
    fun search_ignoresCase_andCombinesWithFilter() = scope.runTest {
        seed()
        val vm = viewModel()
        vm.setQuery("  OAT ")
        assertEquals(listOf("Oat milk"), vm.uiState.value.texts())

        vm.setFilter(Filter.IDEAS)
        assertTrue(vm.uiState.value.items.isEmpty())
        assertFalse("no results is not the same as an empty database", vm.uiState.value.isEmpty)
    }

    @Test
    fun total_countsEverything_whateverTheFilter() = scope.runTest {
        seed()
        val vm = viewModel()
        vm.setFilter(Filter.TASKS)
        assertEquals(1, vm.uiState.value.items.size)
        assertEquals(3, vm.uiState.value.total)
    }

    @Test
    fun greeting_followsTheHour() {
        assertEquals(R.string.greeting_evening, greetingRes(0))
        assertEquals(R.string.greeting_evening, greetingRes(4))
        assertEquals(R.string.greeting_morning, greetingRes(5))
        assertEquals(R.string.greeting_morning, greetingRes(11))
        assertEquals(R.string.greeting_afternoon, greetingRes(12))
        assertEquals(R.string.greeting_afternoon, greetingRes(16))
        assertEquals(R.string.greeting_evening, greetingRes(17))
        assertEquals(R.string.greeting_evening, greetingRes(23))
    }

    @Test
    fun pinning_movesItemToTop() = scope.runTest {
        seed()
        val vm = viewModel()
        val zine = vm.uiState.value.items.last()
        vm.setPinned(zine.id, true)
        assertEquals("Tiny zine about balcony plants", vm.uiState.value.texts().first())
    }

    @Test
    fun toggleDone_updatesTheItem() = scope.runTest {
        seed()
        val vm = viewModel()
        vm.toggleDone(vm.uiState.value.items.first { it.text == "Call the vet" })
        assertTrue(vm.uiState.value.items.first { it.text == "Call the vet" }.done)
    }

    @Test
    fun delete_emitsUndoEvent_andUndoRestores() = scope.runTest {
        seed()
        val vm = viewModel()
        val milk = vm.uiState.value.items.first()

        vm.delete(milk.id)
        assertEquals(2, vm.uiState.value.items.size)
        val deleted = vm.deleted.first()
        assertEquals(milk, deleted)

        vm.undoDelete(deleted)
        assertEquals(listOf("Oat milk", "Call the vet", "Tiny zine about balcony plants"), vm.uiState.value.texts())
    }

    @Test
    fun saveEdit_changesTextAndType() = scope.runTest {
        seed()
        val vm = viewModel()
        val vet = vm.uiState.value.items.first { it.text == "Call the vet" }
        vm.saveEdit(vet.copy(text = "Call the vet at 5", type = ItemType.REMINDER, reminderAt = 99_000))

        val saved = vm.getItem(vet.id)!!
        assertEquals("Call the vet at 5", saved.text)
        assertEquals(99_000L, t.reminders.scheduled[vet.id])
        assertNull(vm.getItem(-1))
    }
}
