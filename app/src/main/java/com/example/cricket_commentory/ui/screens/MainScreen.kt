package com.example.cricket_commentory.ui.screens

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cricket_commentory.data.CricketDatabase
import com.example.cricket_commentory.data.ShotRepository
import com.example.cricket_commentory.viewmodel.ShotAnalysisViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Autonomous : Screen("autonomous", "Autonomous", Icons.Rounded.Videocam)
    object Interactive : Screen("interactive", "Interactive", Icons.Rounded.SportsCricket)
    object Summary : Screen("summary", "Summary", Icons.Rounded.Analytics)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: ShotAnalysisViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val database = CricketDatabase.getDatabase(application)
                val repository = ShotRepository(database.shotDao())
                @Suppress("UNCHECKED_CAST")
                return ShotAnalysisViewModel(application, repository) as T
            }
        }
    )

    val shots by viewModel.allShots.collectAsStateWithLifecycle(initialValue = emptyList())
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Autonomous) }

    // TTS Voice & Custom Sound Settings State
    var voicePitch by remember { mutableFloatStateOf(1.0f) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var customSound by remember { mutableStateOf("None") }
    var showSettingsDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                val items = listOf(Screen.Autonomous, Screen.Interactive, Screen.Summary)
                for (screen in items) {
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentScreen == screen,
                        onClick = { currentScreen = screen }
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (currentScreen) {
            is Screen.Autonomous -> {
                AutonomousModeScreen(
                    shots = shots,
                    onSaveSimulatedShot = { shotType, runs, angle, commentary ->
                        viewModel.saveInteractiveShot(
                            shotType = shotType,
                            runs = runs,
                            directionAngle = angle,
                            commentaryText = commentary,
                            batContactTimestamp = System.currentTimeMillis(),
                            videoUri = ""
                        )
                    },
                    onDeleteShot = { shot ->
                        viewModel.deleteShot(shot)
                    },
                    voicePitch = voicePitch,
                    speechRate = speechRate,
                    customSound = customSound,
                    modifier = contentModifier
                )
            }
            is Screen.Interactive -> {
                InteractiveModeScreen(
                    shots = shots,
                    onSaveShot = { shotType, runs, angle, commentary ->
                        viewModel.saveInteractiveShot(
                            shotType = shotType,
                            runs = runs,
                            directionAngle = angle,
                            commentaryText = commentary,
                            batContactTimestamp = System.currentTimeMillis(),
                            videoUri = ""
                        )
                    },
                    modifier = contentModifier,
                    voicePitch = voicePitch,
                    speechRate = speechRate,
                    customSound = customSound
                )
            }
            is Screen.Summary -> {
                SessionSummaryScreen(
                    shots = shots,
                    onEditShot = { updatedShot ->
                        viewModel.saveInteractiveShot(
                            shotType = updatedShot.shotType,
                            runs = updatedShot.runs,
                            directionAngle = updatedShot.directionAngle,
                            commentaryText = updatedShot.commentaryText,
                            batContactTimestamp = updatedShot.batContactTimestamp,
                            videoUri = updatedShot.videoUri
                        )
                    },
                    onDeleteShot = { shot ->
                        viewModel.deleteShot(shot)
                    },
                    modifier = contentModifier
                )
            }
        }
    }

    // Floating Settings Button accessible on any screen
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.TopEnd
    ) {
        FloatingActionButton(
            onClick = { showSettingsDialog = true },
            modifier = Modifier.size(48.dp),
            containerColor = MaterialFactory.colorSchemeForContainer() // or MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = "AI Voice & Sound Settings")
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("AI Voice & Custom Sound Settings") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Voice Pitch
                    Column {
                        Text("Voice Pitch: %.1f".format(voicePitch), style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = voicePitch,
                            onValueChange = { voicePitch = it },
                            valueRange = 0.5f..2.0f,
                            steps = 15
                        )
                    }

                    // Speech Rate
                    Column {
                        Text("Speech Rate: %.1f".format(speechRate), style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = speechRate,
                            onValueChange = { speechRate = it },
                            valueRange = 0.5f..2.0f,
                            steps = 15
                        )
                    }

                    // Custom Sound Selection
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Custom Sound Effect", style = MaterialTheme.typography.bodyMedium)
                        val soundOptions = listOf("None", "Crowd Cheer", "Bat Crack", "Airhorn")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (sound in soundOptions) {
                                FilterChip(
                                    selected = customSound == sound,
                                    onClick = { customSound = sound },
                                    label = { Text(sound) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

// Helper object for container color fallback if needed
object MaterialFactory {
    @Composable
    fun colorSchemeForContainer() = MaterialTheme.colorScheme.primaryContainer
}
