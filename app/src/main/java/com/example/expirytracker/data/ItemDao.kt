package com.example.expirytracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * All database operations for items.
 * We only write the interface; Room generates the real code at build time using KSP.
 */
@Dao
interface ItemDao {

    /** Live list for the Items screen, with the soonest expiry date first. */
    @Query("SELECT * FROM items ORDER BY expiryEpochDay ASC")
    fun observeAll(): Flow<List<Item>>

    /** One-time read for the daily reminder worker (it is not collecting a Flow). */
    @Query("SELECT * FROM items ORDER BY expiryEpochDay ASC")
    suspend fun getAllOnce(): List<Item>

    /** Finds one item when the Edit screen opens; null means no item with that id. */
    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getById(id: Long): Item?

    /** Adds a new item and returns the id Room generated for it. */
    @Insert
    suspend fun insert(item: Item): Long

    /** Saves changes to an existing item, matched by its id. */
    @Update
    suspend fun update(item: Item)

    /** Removes the given item from the table. */
    @Delete
    suspend fun delete(item: Item)
}
