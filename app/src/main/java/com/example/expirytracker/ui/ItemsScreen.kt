package com.example.expirytracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.expirytracker.data.Item
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formats a stored epoch day like "22 Dec 2026". */
private val expiryDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

/**
 * The Items list screen.
 *
 * This screen is "stateless": it does not know about Room or the ViewModel.
 * It simply displays the [items] it is given and reports taps through [onAddClick]
 * and [onItemClick]. That makes it easy to read, preview, and test.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsScreen(
    items: List<Item>,
    onAddClick: () -> Unit,
    onItemClick: (Long) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Expiry Tracker") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
    ) { innerPadding ->
        if (items.isEmpty()) {
            // Friendly empty state, centered in the space below the top bar.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No items yet. Tap + to add food or medicine.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            // LazyColumn is like a RecyclerView: it only builds the cards currently
            // visible on screen, so even a long list stays fast.
            //
            // key = { it.id } gives every row a stable identity. When an item is added,
            // edited, or removed, Compose updates the correct card instead of rebuilding
            // the whole list.
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = items,
                    key = { it.id }
                ) { item ->
                    ItemCard(
                        item = item,
                        onClick = { onItemClick(item.id) }
                    )
                }
            }
        }
    }
}

/** One card in the list: name, status, category, expiry date, and countdown. */
@Composable
private fun ItemCard(
    item: Item,
    onClick: () -> Unit
) {
    val todayEpochDay = LocalDate.now().toEpochDay()
    val daysLeft = item.expiryEpochDay - todayEpochDay
    val statusStyle = statusStyle(expiryStatusFor(item.expiryEpochDay))

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Pill(
                    text = statusStyle.label,
                    background = statusStyle.background,
                    foreground = statusStyle.foreground
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    text = item.category.displayName,
                    background = MaterialTheme.colorScheme.secondaryContainer,
                    foreground = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = formatExpiryDate(item.expiryEpochDay),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = countdownText(daysLeft),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** A small rounded label used for the status and the category. */
@Composable
private fun Pill(
    text: String,
    background: Color,
    foreground: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = background,
        contentColor = foreground
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Fixed colours for each expiry status. The badge is readable in light and dark themes. */
private data class StatusStyle(
    val label: String,
    val background: Color,
    val foreground: Color
)

private fun statusStyle(status: ExpiryStatus): StatusStyle = when (status) {
    ExpiryStatus.EXPIRED -> StatusStyle(
        label = "Expired",
        background = Color(0xFFFFDAD6), // light red
        foreground = Color(0xFF93000A)  // dark red
    )

    ExpiryStatus.EXPIRES_TODAY -> StatusStyle(
        label = "Today",
        background = Color(0xFFD84315), // deep orange
        foreground = Color(0xFFFFFFFF)  // white
    )

    ExpiryStatus.EXPIRING_SOON -> StatusStyle(
        label = "Expiring soon",
        background = Color(0xFFFFE0B2), // light orange
        foreground = Color(0xFF8A4B00)  // dark amber
    )

    ExpiryStatus.SAFE -> StatusStyle(
        label = "Safe",
        background = Color(0xFFC8E6C9), // light green
        foreground = Color(0xFF1B5E20)  // dark green
    )
}

/** Turns the stored epoch day into a readable date such as "22 Dec 2026". */
private fun formatExpiryDate(expiryEpochDay: Long): String =
    LocalDate.ofEpochDay(expiryEpochDay).format(expiryDateFormatter)

/** Short, human-friendly countdown text. Negative daysLeft means already expired. */
private fun countdownText(daysLeft: Long): String = when {
    daysLeft < 0L -> {
        val daysAgo = -daysLeft
        if (daysAgo == 1L) "Expired 1 day ago" else "Expired $daysAgo days ago"
    }

    daysLeft == 0L -> "Expires today"
    daysLeft == 1L -> "1 day left"
    else -> "$daysLeft days left"
}
