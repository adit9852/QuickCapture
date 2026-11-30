package com.example.quickcapture

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.quickcapture.data.ItemType
import com.example.quickcapture.ui.quickwrite.QuickWriteContent
import com.example.quickcapture.ui.quickwrite.QuickWriteState
import com.example.quickcapture.ui.quickwrite.QuickWriteTags
import com.example.quickcapture.ui.theme.CaptureTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The quick-write flow: field is focused, type a thought, pick a type, save in one tap. */
@RunWith(AndroidJUnit4::class)
class QuickWriteFlowTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun typePickTypeAndSave() {
        var state by mutableStateOf(QuickWriteState(reminderAt = 0))
        var saved: QuickWriteState? = null

        compose.setContent {
            CaptureTheme {
                QuickWriteContent(
                    state = state,
                    onTextChange = { state = state.copy(text = it) },
                    onTypeChange = { state = state.copy(type = it) },
                    onReminderChange = { state = state.copy(reminderAt = it) },
                    onSave = { saved = state },
                    onDismiss = {},
                )
            }
        }

        // Opens ready to type, and Save is off until there is text.
        compose.onNodeWithTag(QuickWriteTags.FIELD).assertIsFocused()
        compose.onNodeWithTag(QuickWriteTags.SAVE).assertIsNotEnabled()

        compose.onNodeWithTag(QuickWriteTags.FIELD).performTextInput("Oat milk")
        // The keyboard slides in while the card moves up, so a tap can land where the chip no longer is.
        // Tap until it registers.
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onNodeWithText("Shopping").performClick()
            compose.waitForIdle()
            state.type == ItemType.SHOPPING
        }
        compose.onNodeWithText("Shopping").assertIsSelected()
        compose.onNodeWithTag(QuickWriteTags.SAVE).assertIsEnabled().performClick()

        assertEquals("Oat milk", saved?.text)
        assertEquals(ItemType.SHOPPING, saved?.type)
    }

    @Test
    fun restoredDraft_isShownAndCanBeSaved() {
        compose.setContent {
            CaptureTheme {
                QuickWriteContent(
                    state = QuickWriteState(text = "half a thought", draftRestored = true),
                    onTextChange = {},
                    onTypeChange = {},
                    onReminderChange = {},
                    onSave = {},
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("half a thought").assertExists()
        compose.onNodeWithText("Draft restored").assertExists()
        compose.onNodeWithTag(QuickWriteTags.SAVE).assertIsEnabled()
    }
}
