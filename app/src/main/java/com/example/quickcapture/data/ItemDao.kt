package com.example.quickcapture.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    /** Full list for the app: pinned first, then newest. */
    @Query("SELECT * FROM items ORDER BY pinned DESC, createdAt DESC, id DESC")
    fun observeAll(): Flow<List<Item>>

    /** Short list for the widget: open items first so ticked ones sink out of view. */
    @Query("SELECT * FROM items ORDER BY done ASC, pinned DESC, createdAt DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE id = :id")
    fun observeById(id: Long): Flow<Item?>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getById(id: Long): Item?

    @Query("SELECT * FROM items ORDER BY pinned DESC, createdAt DESC, id DESC")
    suspend fun getAll(): List<Item>

    @Query("SELECT * FROM items WHERE reminderAt IS NOT NULL AND done = 0 AND reminderNotified = 0")
    suspend fun getPendingReminders(): List<Item>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Item): Long

    @Update
    suspend fun update(item: Item)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteById(id: Long)
}
