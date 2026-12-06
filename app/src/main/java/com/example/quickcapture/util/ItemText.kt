package com.example.quickcapture.util

import android.content.Context
import com.example.quickcapture.R
import com.example.quickcapture.data.Item
import com.example.quickcapture.data.ItemType

/**
 * The line shown for an item in lists and on the widget. Items without text
 * (a recording, a drawing or photos on their own) are named after what they hold.
 */
fun Item.displayText(context: Context): String = text.ifBlank {
    context.getString(
        when {
            type == ItemType.VOICE -> R.string.voice_note_default
            imagePath != null -> R.string.sketch_default
            photos.isNotEmpty() -> R.string.photo_note_default
            else -> R.string.voice_note_default
        },
    )
}
