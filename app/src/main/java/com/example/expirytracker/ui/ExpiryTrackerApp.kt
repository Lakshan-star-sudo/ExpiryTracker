package com.example.expirytracker.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.expirytracker.data.Category
import com.example.expirytracker.data.Item
import com.example.expirytracker.data.ItemRepository

// Route names are plain strings. "{itemId}" is a placeholder that gets replaced
// with a real number when we navigate, for example "edit?itemId=0" or "edit?itemId=3".
private const val ITEMS_ROUTE = "items"
private const val EDIT_ROUTE = "edit?itemId={itemId}"
private const val ITEM_ID_ARG = "itemId"

/** Builds the route for the Add/Edit screen. 0L means "add a new item". */
private fun editRoute(itemId: Long = 0L): String = "edit?itemId=$itemId"

/**
 * The root of the app's UI.
 *
 * [NavHost] is like a small screen switcher: it shows the composable that matches
 * the current route and keeps track of the back stack for the system Back button.
 */
@Composable
fun ExpiryTrackerApp(repository: ItemRepository) {
    // One ViewModel for the whole app, so both screens can share the same items and actions.
    val viewModel: ItemsViewModel = viewModel(factory = ItemsViewModel.factory(repository))

    // NavController remembers which screen is showing and lets us navigate or go back.
    val navController = rememberNavController()

    val context = LocalContext.current

    // Android 13+ needs the user's permission before an app may post notifications.
    // This callback ignores the answer: if the user denies permission, the app still
    // works normally, only reminder notifications stay silent.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // LaunchedEffect(Unit) runs once when the app opens. Ask only on Android 13+
    // and only if permission has not already been granted.
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ITEMS_ROUTE
        ) {
            // Screen 1: Items list. This is the first screen the user sees.
            composable(route = ITEMS_ROUTE) {
                // collectAsStateWithLifecycle() turns the ViewModel's StateFlow into
                // Compose state. It only collects while this screen is visible, and
                // Compose redraws the list automatically whenever the database changes.
                val items by viewModel.items.collectAsStateWithLifecycle()

                ItemsScreen(
                    items = items,
                    onAddClick = { navController.navigate(editRoute()) },
                    onItemClick = { itemId -> navController.navigate(editRoute(itemId)) }
                )
            }

            // Screen 2: Add/Edit item.
            // itemId is a Long; when it is missing, the default 0L means "new item".
            composable(
                route = EDIT_ROUTE,
                arguments = listOf(
                    navArgument(ITEM_ID_ARG) {
                        type = NavType.LongType
                        defaultValue = 0L
                    }
                )
            ) { backStackEntry ->
                val itemId = backStackEntry.arguments?.getLong(ITEM_ID_ARG) ?: 0L

                // In Add mode (0L) there is nothing to load. In Edit mode this starts
                // as null and stays null until the database read below finishes.
                var existingItem by remember(itemId) { mutableStateOf<Item?>(null) }
                var isLoading by remember(itemId) { mutableStateOf(itemId != 0L) }

                // LaunchedEffect(itemId) runs this suspend block once when the screen opens
                // (and again only if itemId changes). It loads the item a single time and lets
                // us show a spinner meanwhile, instead of reading the database on every redraw.
                LaunchedEffect(itemId) {
                    if (itemId != 0L) {
                        existingItem = viewModel.getItem(itemId)
                        isLoading = false
                    }
                }

                val onBack: () -> Unit = { navController.popBackStack() }
                val onSave: (Long, String, Category, Long) -> Unit =
                    { id, name, category, expiryEpochDay ->
                        viewModel.saveItem(id, name, category, expiryEpochDay)
                        onBack()
                    }
                val onDelete: (Item) -> Unit = { item ->
                    viewModel.deleteItem(item)
                    onBack()
                }

                val itemBeingEdited = existingItem
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    itemId != 0L && itemBeingEdited == null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Item not found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = onBack) {
                                Text("Back")
                            }
                        }
                    }

                    else -> {
                        ItemEditScreen(
                            existingItem = if (itemId == 0L) null else itemBeingEdited,
                            onSave = onSave,
                            onDelete = onDelete,
                            onBack = onBack
                        )
                    }
                }
            }
        }
    }
}
