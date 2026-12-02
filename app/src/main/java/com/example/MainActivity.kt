package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceRepository
import com.example.data.local.ThemePreferences
import com.example.ui.HozoorNegarApp
import com.example.ui.theme.HozoorNegarTheme
import com.example.ui.viewmodel.AppViewModelFactory
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = AttendanceRepository(database.attendanceDao())
        val viewModelFactory = AppViewModelFactory(repository)
        val themePreferences = ThemePreferences(applicationContext)

        setContent {
            val isDarkTheme by themePreferences.isDarkTheme.collectAsStateWithLifecycle(initialValue = true)
            val scope = rememberCoroutineScope()
            val factory = remember { viewModelFactory }

            HozoorNegarTheme(darkTheme = isDarkTheme) {
                HozoorNegarApp(
                    viewModelFactory = factory,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = {
                        scope.launch {
                            themePreferences.setDarkTheme(!isDarkTheme)
                        }
                    }
                )
            }
        }
    }
}
