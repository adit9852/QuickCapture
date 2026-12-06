package com.example.quickcapture.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

/** The five kinds of thing a user can capture. */
enum class ItemType {
    IDEA, TASK, SHOPPING, REMINDER, VOICE;

    /** Tasks and shopping items show a checkbox in lists and on the widget. */
    val isCheckable: Boolean get() = this == TASK || this == SHOPPING
}

/**
 * One captured item. All five types share this table; the nullable columns
 * are only used by the type they belong to.
 */
@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: ItemType,
    val text: String,
    val done: Boolean = false,
    val pinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    /** Reminder time in epoch millis (REMINDER only). */
    val reminderAt: Long? = null,
    /** True once the reminder notification has been shown, so a reboot does not show it again. */
    val reminderNotified: Boolean = false,
    /** Absolute path of the recording (VOICE only). */
    val audioPath: String? = null,
    val audioDurationMs: Long? = null,
    /** Absolute path of a handwritten sketch (PNG), for notes drawn with a stylus or finger. */
    val imagePath: String? = null,
    /** Absolute paths of the photos attached to the note, in the order they were added. */
    @ColumnInfo(defaultValue = "") val photos: List<String> = emptyList(),
)

/** Stores the photo list in one text column, one path per line. */
class ItemConverters {
    @TypeConverter
    fun photosToText(photos: List<String>): String = photos.joinToString("\n")

    @TypeConverter
    fun textToPhotos(text: String): List<String> = if (text.isEmpty()) emptyList() else text.split('\n')
}
