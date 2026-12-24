package com.example.expirytracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.expirytracker.data.AppDatabase
import com.example.expirytracker.data.ItemRepository
import com.example.expirytracker.reminder.ReminderScheduler
import com.example.expirytracker.ui.ExpiryTrackerApp
import com.example.expirytracker.ui.theme.ExpiryTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Make sure the one daily reminder is scheduled. KEEP makes this safe to call on every launch.
        ReminderScheduler.scheduleDaily(applicationContext)
       // ReminderScheduler.runNow(applicationContext)
        // Create the one shared database and wrap its DAO in the repository.
        val database = AppDatabase.getInstance(applicationContext)
        val repository = ItemRepository(database.itemDao())

        setContent {
            ExpiryTrackerTheme {
                ExpiryTrackerApp(repository = repository)
            }
        }
    }
}
