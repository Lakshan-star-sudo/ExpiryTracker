package com.example.expirytracker.data

import kotlinx.coroutines.flow.Flow

/**
 * A small wrapper around [ItemDao].
 *
 * The ViewModel and the reminder worker talk to this class instead of Room directly.
 * That keeps database details in the data folder and makes the rest of the app easier to test.
 */
class ItemRepository(private val itemDao: ItemDao) {

    /** Live, sorted list of all items. */
    fun observeAll(): Flow<List<Item>> = itemDao.observeAll()

    /** One-time, sorted list of all items for the reminder worker. */
    suspend fun getAllOnce(): List<Item> = itemDao.getAllOnce()

    /** Finds one item by its id. */
    suspend fun getById(id: Long): Item? = itemDao.getById(id)

    /** Inserts a new item and returns its new id. */
    suspend fun insert(item: Item): Long = itemDao.insert(item)

    /** Updates an existing item. */
    suspend fun update(item: Item) {
        itemDao.update(item)
    }

    /** Deletes an item. */
    suspend fun delete(item: Item) {
        itemDao.delete(item)
    }
}
