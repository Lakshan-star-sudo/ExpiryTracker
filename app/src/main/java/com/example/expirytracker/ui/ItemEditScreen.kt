package com.example.expirytracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.expirytracker.data.Category
import com.example.expirytracker.data.Item
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formats an epoch day the same way as the Items list, for example "22 Dec 2026". */
private val editDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

private fun formatEditDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(editDateFormatter)

/**
 * DatePicker uses UTC midnight milliseconds for a calendar date.
 *
 * For example, 22 Dec 2026 is returned as 22 Dec 2026 00:00 UTC. If we converted that
 * with the phone's local timezone, a user west of UTC could see 21 Dec instead.
 * Converting with [ZoneOffset.UTC] keeps the exact day the user picked.
 */
private fun datePickerMillisToEpochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .toEpochDay()

/** The reverse conversion: turn a stored epoch day into UTC midnight millis for the DatePicker. */
private fun epochDayToDatePickerMillis(epochDay: Long): Long =
    LocalDate.ofEpochDay(epochDay)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()

/**
 * The Add/Edit form.
 *
 * [existingItem] is null when adding a new item. When editing, it is the item loaded
 * from Room, so the form starts with its current values and can show a Delete button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditScreen(
    existingItem: Item?,
    onSave: (id: Long, name: String, category: Category, expiryEpochDay: Long) -> Unit,
    onDelete: (Item) -> Unit,
    onBack: () -> Unit
) {
    val formKey = existingItem?.id ?: 0L

    // rememberSaveable keeps the form values when the screen rotates.
    var name by rememberSaveable(formKey) {
        mutableStateOf(existingItem?.name.orEmpty())
    }
    var category by rememberSaveable(formKey) {
        mutableStateOf(existingItem?.category ?: Category.FOOD)
    }
    var expiryEpochDay by rememberSaveable(formKey) {
        mutableStateOf(existingItem?.expiryEpochDay)
    }

    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val title = if (existingItem == null) "Add item" else "Edit item"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Item name") },
                placeholder = { Text("e.g. Milk or Paracetamol") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Category.entries.forEach { option ->
                        // A filled button shows the selected category; the other one is outlined.
                        if (option == category) {
                            Button(
                                onClick = { category = option },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(option.displayName)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { category = option },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(option.displayName)
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Expiry date",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = expiryEpochDay?.let(::formatEditDate) ?: "No date selected",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (expiryEpochDay == null) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text("Pick date")
                    }
                }
            }

            Button(
                onClick = {
                    val selectedEpochDay = expiryEpochDay ?: return@Button
                    onSave(
                        existingItem?.id ?: 0L,
                        name,
                        category,
                        selectedEpochDay
                    )
                },
                enabled = name.isNotBlank() && expiryEpochDay != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }

            if (existingItem != null) {
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            }
        }
    }

    if (showDatePicker) {
        // Created fresh each time the dialog opens, starting from the current selection.
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = expiryEpochDay?.let(::epochDayToDatePickerMillis)
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            expiryEpochDay = datePickerMillisToEpochDay(millis)
                        }
                        showDatePicker = false
                    },
                    enabled = datePickerState.selectedDateMillis != null
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val itemToDelete = existingItem
    if (showDeleteDialog && itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete item?") },
            text = { Text("This will permanently remove \"${itemToDelete.name}\".") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(itemToDelete)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
