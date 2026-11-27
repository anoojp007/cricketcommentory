package com.example.cricket_commentory.ui.screens

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cricket_commentory.data.CricketDatabase
import com.example.cricket_commentory.data.ShotEntity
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
                    modifier = contentModifier
                )
            }
            is Screen.Interactive -> {
                InteractiveModeScreen(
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
                    modifier = contentModifier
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
}
