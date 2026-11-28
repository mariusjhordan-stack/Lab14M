package dev.mindfuldays.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.mindfuldays.app.data.repository.AppPreferences
import dev.mindfuldays.app.data.repository.MindfulDataRepository
import dev.mindfuldays.app.ui.navigation.MindfulDaysRoot
import dev.mindfuldays.app.ui.theme.MindfulDaysTheme

class MainActivity : ComponentActivity() {
    private var currentScreen by mutableStateOf("home")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentScreen = intent.getStringExtra(DESTINATION_EXTRA) ?: "home"
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val preferences by MindfulDataRepository.preferencesFlow(context)
                .collectAsStateWithLifecycle(initialValue = AppPreferences())
            MindfulDaysTheme(darkTheme = preferences.darkMode) {
                val viewModel: dev.mindfuldays.app.ui.viewmodel.MindfulnessViewModel = viewModel()
                MindfulDaysRoot(
                    destination = currentScreen,
                    onDestinationChanged = { currentScreen = it },
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentScreen = intent.getStringExtra(DESTINATION_EXTRA) ?: "home"
    }
}

const val DESTINATION_EXTRA = "destination"
