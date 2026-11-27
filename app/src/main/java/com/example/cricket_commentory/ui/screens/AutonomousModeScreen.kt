package com.example.cricket_commentory.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cricket_commentory.data.ShotEntity
import com.example.cricket_commentory.engine.CommentaryEngine
import com.example.cricket_commentory.ui.components.ShotReviewCard
import com.example.cricket_commentory.ui.components.WagonWheelView
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutonomousModeScreen(
    shots: List<ShotEntity>,
    onSaveSimulatedShot: (shotType: String, runs: Int, angle: Float, commentary: String) -> Unit,
    onDeleteShot: (ShotEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val commentaryEngine = remember { CommentaryEngine(context) }
    val latestShot = shots.firstOrNull()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Autonomous AI Mode") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        val shotTypes = listOf("Cover Drive", "Straight Drive", "Pull Shot", "Cut Shot")
                        val runsOptions = listOf(1, 2, 4, 6)
                        val angles = listOf(45f, 0f, 220f, 290f)
                        val idx = (shots.size) % shotTypes.size
                        val shotType = shotTypes[idx]
                        val runs = runsOptions[idx]
                        val angle = angles[idx]
                        val commentary = commentaryEngine.generateCommentary(shotType, runs)

                        onSaveSimulatedShot(shotType, runs, angle, commentary)
                        commentaryEngine.speak(commentary)
                    }
                },
                icon = { Icon(Icons.Rounded.Videocam, contentDescription = null) },
                text = { Text("Simulate Shot Capture") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Live Vision Pipeline Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Monitoring camera feed for stance detection, bat contact segmentation, and automatic commentary generation.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Live Session Wagon Wheel",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    WagonWheelView(
                        shots = shots,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (latestShot != null) {
                item {
                    Text(
                        text = "Latest Analyzed Shot",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ShotReviewCard(
                        shot = latestShot,
                        exoPlayer = null,
                        onDeleteShot = onDeleteShot
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AutonomousModeScreenPreview() {
    val sampleShots = listOf(
        ShotEntity(id = 1, shotType = "Cover Drive", runs = 4, confidence = 0.95f, directionAngle = 75f, commentaryText = "Brilliant cover drive for four!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 5, videoUri = "", batContactTimestamp = 1000L)
    )
    MaterialTheme {
        AutonomousModeScreen(
            shots = sampleShots,
            onSaveSimulatedShot = { _, _, _, _ -> },
            onDeleteShot = {}
        )
    }
}
