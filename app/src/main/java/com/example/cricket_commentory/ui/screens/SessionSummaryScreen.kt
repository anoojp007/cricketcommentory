package com.example.cricket_commentory.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cricket_commentory.data.ShotEntity
import com.example.cricket_commentory.ui.components.ScoringHeatmapView
import com.example.cricket_commentory.ui.components.ShotReviewCard
import com.example.cricket_commentory.ui.components.WagonWheelView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionSummaryScreen(
    shots: List<ShotEntity>,
    modifier: Modifier = Modifier,
    onEditShot: (ShotEntity) -> Unit = {},
    onDeleteShot: (ShotEntity) -> Unit = {}
) {
    val totalRuns = shots.sumOf { it.runs }
    val totalShots = shots.size
    val boundaries = shots.count { it.runs >= 4 }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Session Summary & Analytics") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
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
            // Stats Overview Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatItem(label = "Total Runs", value = "$totalRuns")
                        StatItem(label = "Total Shots", value = "$totalShots")
                        StatItem(label = "Boundaries", value = "$boundaries")
                    }
                }
            }

            // Wagon Wheel & Scoring Heatmap side-by-side or stacked
            item {
                Text(
                    text = "Wagon Wheel Analytics",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    WagonWheelView(
                        shots = shots,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            item {
                Text(
                    text = "Scoring Zone Heatmap",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    ScoringHeatmapView(
                        shots = shots,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Shot List Review Cards
            item {
                Text(
                    text = "All Session Shots (${shots.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            items(shots, key = { it.id }) { shot ->
                ShotReviewCard(
                    shot = shot,
                    exoPlayer = null,
                    onEditShot = onEditShot,
                    onDeleteShot = onDeleteShot
                )
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SessionSummaryScreenPreview() {
    val sampleShots = listOf(
        ShotEntity(id = 1, shotType = "Cover Drive", runs = 4, confidence = 0.95f, directionAngle = 75f, commentaryText = "Brilliant cover drive for four!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 5, videoUri = "", batContactTimestamp = 1000L),
        ShotEntity(id = 2, shotType = "Straight Drive", runs = 6, confidence = 0.98f, directionAngle = 0f, commentaryText = "Straight down the ground for six!", poseEmbeddingBlob = ByteArray(0), feedbackRating = 5, videoUri = "", batContactTimestamp = 1000L)
    )
    MaterialTheme {
        SessionSummaryScreen(shots = sampleShots)
    }
}
