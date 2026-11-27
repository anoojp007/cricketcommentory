package com.example.cricket_commentory.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.cricket_commentory.data.ShotEntity
import com.example.cricket_commentory.engine.CommentaryEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShotReviewCard(
    shot: ShotEntity,
    exoPlayer: ExoPlayer?,
    modifier: Modifier = Modifier,
    onEditShot: (updatedShot: ShotEntity) -> Unit = {},
    onDeleteShot: (ShotEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val commentaryEngine = remember { CommentaryEngine(context) }
    var isEditing by remember { mutableStateOf(false) }

    var editedShotType by remember { mutableStateOf(shot.shotType) }
    var editedRuns by remember { mutableStateOf(shot.runs.toString()) }

    DisposableEffect(Unit) {
        onDispose {
            commentaryEngine.shutdown()
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Shot Type & Runs Badge & Edit Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = shot.shotType,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Confidence: ${(shot.confidence * 100).toInt()}% • Angle: ${shot.directionAngle.toInt()}°",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge(
                        containerColor = when (shot.runs) {
                            4 -> MaterialTheme.colorScheme.tertiary
                            6 -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.secondary
                        }
                    ) {
                        Text(
                            text = "${shot.runs} Runs",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(onClick = { isEditing = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Shot",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(onClick = { onDeleteShot(shot) }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete Shot",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Video Replay Clip Preview
            if (exoPlayer != null && shot.videoUri.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = true
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No Video Replay Available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Commentary Section with Audio Playback
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = shot.commentaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            commentaryEngine.speak(shot.commentaryText)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Play Commentary Audio",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    // Edit Dialog
    if (isEditing) {
        AlertDialog(
            onDismissRequest = { isEditing = false },
            title = { Text("Edit Shot Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedShotType,
                        onValueChange = { editedShotType = it },
                        label = { Text("Shot Type") }
                    )
                    OutlinedTextField(
                        value = editedRuns,
                        onValueChange = { editedRuns = it },
                        label = { Text("Runs") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val runsInt = editedRuns.toIntOrNull() ?: shot.runs
                        val updated = shot.copy(
                            shotType = editedShotType,
                            runs = runsInt
                        )
                        onEditShot(updated)
                        isEditing = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { isEditing = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ShotReviewCardPreview() {
    val sampleShot = ShotEntity(
        id = 1,
        shotType = "Cover Drive",
        runs = 4,
        confidence = 0.95f,
        directionAngle = 75f,
        commentaryText = "Exquisite timing! Drives it elegantly through extra cover for a glorious boundary!",
        poseEmbeddingBlob = ByteArray(0),
        feedbackRating = 5,
        videoUri = "",
        batContactTimestamp = 1000L
    )
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            ShotReviewCard(
                shot = sampleShot,
                exoPlayer = null
            )
        }
    }
}
