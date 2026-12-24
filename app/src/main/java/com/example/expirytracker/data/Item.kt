package com.example.expirytracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The two kinds of items the app can store.
 *
 * Room saves enums as text automatically (for example "FOOD"),
 * so no separate TypeConverter class is needed.
 */
enum class Category(val displayName: String) {
    FOOD("Food"),
    MEDICINE("Medicine")
}

/**
 * One row in the "items" table.
 *
 * - [id] is 0 for a new item; Room fills in a unique number when it is inserted.
 * - [expiryEpochDay] is the number of days since 1 January 1970.
 *   Storing the date as a number makes sorting simple and avoids timezone bugs.
 */
@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val category: Category,
    val expiryEpochDay: Long
)
