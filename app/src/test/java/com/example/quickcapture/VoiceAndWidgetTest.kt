package com.example.quickcapture

import androidx.compose.ui.unit.dp
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.voice.VoicePhase
import com.example.quickcapture.ui.voice.VoiceRecordViewModel
import com.example.quickcapture.widget.WidgetLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceRecordViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val recorder = FakeRecorder()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(t: TestRepo) =
        VoiceRecordViewModel(t.repository, recorder, tmp.root, this, "Voice note", clock = { testScheduler.currentTime })

    @Test
    fun recording_showsTimerAndLevels_thenSavesAVoiceItem() = scope.runTest {
        val t = TestRepo(tmp.root)
        val vm = viewModel(t)
        vm.start()
        assertEquals(VoicePhase.RECORDING, vm.state.phase)

        advanceTimeBy(1_010)
        assertEquals(1_000L, vm.state.elapsedMs)
        assertEquals(20, vm.state.levels.size)

        vm.stopAndSave()
        advanceUntilIdle()

        val item = t.repository.observeAll().first().single()
        assertEquals(ItemType.VOICE, item.type)
        assertEquals(3_000L, item.audioDurationMs)
        assertTrue(java.io.File(item.audioPath!!).exists())
        assertFalse(recorder.recording)
    }

    @Test
    fun discard_deletesTheFile_andSavesNothing() = scope.runTest {
        val t = TestRepo(tmp.root)
        val vm = viewModel(t)
        vm.start()
        vm.discard()
        advanceUntilIdle()

        assertTrue(t.repository.observeAll().first().isEmpty())
        assertTrue(tmp.root.listFiles()!!.isEmpty())
    }

    @Test
    fun tooShortRecording_isThrownAway() = scope.runTest {
        recorder.duration = 200
        val t = TestRepo(tmp.root)
        val vm = viewModel(t)
        vm.start()
        vm.stopAndSave()
        advanceUntilIdle()

        assertTrue(t.repository.observeAll().first().isEmpty())
        assertTrue(tmp.root.listFiles()!!.isEmpty())
    }

    @Test
    fun microphoneBusy_showsFailure() = scope.runTest {
        recorder.canStart = false
        val vm = viewModel(TestRepo(tmp.root))
        vm.start()
        assertEquals(VoicePhase.FAILED, vm.state.phase)
    }
}

class WidgetLayoutTest {

    @Test
    fun oneRowWidget_showsActionsOnly() {
        assertEquals(0, WidgetLayout.rowsFor(40.dp))
        assertEquals(0, WidgetLayout.rowsFor(64.dp))
    }

    @Test
    fun rows_growWithHeight_andStopAtSix() {
        assertEquals(1, WidgetLayout.rowsFor(112.dp))
        assertEquals(2, WidgetLayout.rowsFor(156.dp))
        assertEquals(3, WidgetLayout.rowsFor(200.dp))
        assertEquals(6, WidgetLayout.rowsFor(332.dp))
        assertEquals(6, WidgetLayout.rowsFor(900.dp))
    }

    @Test
    fun rows_alwaysFitInsideTheWidget() {
        WidgetLayout.SIZES.forEach { size ->
            val rows = WidgetLayout.rowsFor(size.height)
            val needed = WidgetLayout.PADDING * 2 + WidgetLayout.ACTION_ROW + 4.dp + WidgetLayout.ITEM_ROW * rows
            if (rows > 0) assertTrue("$size clips its rows", needed <= size.height)
        }
    }

    @Test
    fun narrowWidget_dropsActionsAndLogo() {
        assertEquals(3, WidgetLayout.actionCountFor(110.dp))
        assertEquals(5, WidgetLayout.actionCountFor(180.dp))
        assertFalse(WidgetLayout.showLogo(180.dp))
        assertTrue(WidgetLayout.showLogo(260.dp))
    }

    @Test
    fun sizes_stayWithinThePlatformLimit() {
        assertTrue(WidgetLayout.SIZES.size <= 16)
    }
}
