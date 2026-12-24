package com.example.expirytracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.expirytracker.data.Category
import com.example.expirytracker.data.Item
import com.example.expirytracker.data.ItemRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The expiry status shown on each item row.
 *
 * - EXPIRED: the expiry day is before today.
 * - EXPIRES_TODAY: the expiry day is today.
 * - EXPIRING_SOON: 1 to 7 days from now.
 * - SAFE: more than 7 days left.
 */
enum class ExpiryStatus {
    EXPIRED,
    EXPIRES_TODAY,
    EXPIRING_SOON,
    SAFE
}

/** The fixed warning window: an item is "expiring soon" with 1 to 7 days left. */
private const val EXPIRING_SOON_DAYS = 7L

/**
 * Works out an item's status from its stored expiry day.
 *
 * [today] has a default value so screens and the reminder worker can simply call
 * `expiryStatusFor(item.expiryEpochDay)`. Tests can pass a fixed date instead.
 */
fun expiryStatusFor(expiryEpochDay: Long, today: LocalDate = LocalDate.now()): ExpiryStatus {
    val daysLeft = expiryEpochDay - today.toEpochDay()
    return when {
        daysLeft < 0 -> ExpiryStatus.EXPIRED
        daysLeft == 0L -> ExpiryStatus.EXPIRES_TODAY
        daysLeft <= EXPIRING_SOON_DAYS -> ExpiryStatus.EXPIRING_SOON
        else -> ExpiryStatus.SAFE
    }
}

/**
 * A ViewModel holds the screen's data and actions.
 *
 * It survives screen rotations, so the list is not reloaded from scratch every time,
 * and it keeps the UI separate from the database: the UI asks the ViewModel to do
 * something, and the ViewModel talks to [ItemRepository].
 */
class ItemsViewModel(private val repository: ItemRepository) : ViewModel() {

    /**
     * StateFlow is a live value that the UI can observe.
     *
     * Room gives us a Flow that emits a new list whenever items change.
     * stateIn turns it into a StateFlow with a starting value (an empty list).
     * WhileSubscribed(5_000) keeps collecting briefly across rotation and stops
     * when no screen is watching, so nothing keeps running in the background.
     */
    val items: StateFlow<List<Item>> = repository.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    /** Loads one item for the Edit screen. Returns null if the id does not exist. */
    suspend fun getItem(id: Long): Item? = repository.getById(id)

    /**
     * Saves an item from the Add/Edit screen.
     *
     * Extra spaces around the name are removed. An [id] of 0 means "new item", so it
     * is inserted; any other id updates the existing row.
     */
    fun saveItem(id: Long, name: String, category: Category, expiryEpochDay: Long) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return

        viewModelScope.launch {
            if (id == 0L) {
                repository.insert(
                    Item(
                        name = cleanName,
                        category = category,
                        expiryEpochDay = expiryEpochDay
                    )
                )
            } else {
                repository.update(
                    Item(
                        id = id,
                        name = cleanName,
                        category = category,
                        expiryEpochDay = expiryEpochDay
                    )
                )
            }
        }
    }

    /** Deletes an item. viewModelScope cancels this work automatically if the ViewModel ends. */
    fun deleteItem(item: Item) {
        viewModelScope.launch {
            repository.delete(item)
        }
    }

    companion object {
        /**
         * Creates an [ItemsViewModel] and gives it the repository.
         * This is a tiny manual replacement for a dependency-injection library like Hilt.
         */
        fun factory(repository: ItemRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ItemsViewModel(repository)
            }
        }
    }
}
