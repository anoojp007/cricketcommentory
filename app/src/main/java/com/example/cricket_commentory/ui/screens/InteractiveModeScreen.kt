package com.example.cricket_commentory.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cricket_commentory.data.ShotEntity
import com.example.cricket_commentory.engine.CommentaryEngine
import com.example.cricket_commentory.ui.components.WagonWheelView
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveModeScreen(
    shots: List<ShotEntity>,
    onSaveShot: (shotType: String, runs: Int, angle: Float, commentary: String) -> Unit,
    modifier: Modifier = Modifier,
    voicePitch: Float = 1.0f,
    speechRate: Float = 1.0f,
    customSound: String = "None"
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val commentaryEngine = remember { CommentaryEngine(context) }

    var selectedShotType by remember { mutableStateOf("Cover Drive") }
    var selectedRuns by remember { mutableStateOf(4) }
    var directionAngle by remember { mutableStateOf(75f) }
    var commentaryText by remember { mutableStateOf("") }

    val shotTypes = listOf("Cover Drive", "Straight Drive", "Pull Shot", "Cut Shot", "Sweep", "Defense")
    val runsOptions = listOf(0, 1, 2, 3, 4, 6)

    LaunchedEffect(voicePitch, speechRate) {
        commentaryEngine.setPitch(voicePitch)
        commentaryEngine.setSpeechRate(speechRate)
    }

    DisposableEffect(Unit) {
        onDispose {
            commentaryEngine.shutdown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Interactive Mode - Wagon Wheel & Shots") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        val finalCommentary = if (commentaryText.isBlank()) {
                            commentaryEngine.generateCommentary(selectedShotType, selectedRuns)
                        } else {
                            commentaryText
                        }
                        onSaveShot(selectedShotType, selectedRuns, directionAngle, finalCommentary)
                        commentaryEngine.speak("Shot saved: $finalCommentary", customSound = customSound)
                    }
                }
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save Shot")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Interactive Wagon Wheel Section
            Text(text = "Interactive Wagon Wheel (Tap shot to inspect / set angle)", style = MaterialTheme.typography.titleMedium)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                shape = MaterialTheme.shapes.large
            ) {
                WagonWheelView(
                    shots = shots,
                    modifier = Modifier.fillMaxSize(),
                    onShotSelected = { tappedShot ->
                        selectedShotType = tappedShot.shotType
                        selectedRuns = tappedShot.runs
                        directionAngle = tappedShot.directionAngle
                        commentaryText = tappedShot.commentaryText
                        coroutineScope.launch {
                            commentaryEngine.speak("Selected ${tappedShot.shotType}, ${tappedShot.runs} runs.", customSound = customSound)
                        }
                    }
                )
            }

            // Shot Type Selection
            Text(text = "Select Shot Type", style = MaterialTheme.typography.titleMedium)
            ExperimentalFlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (type in shotTypes) {
                    FilterChip(
                        selected = selectedShotType == type,
                        onClick = {
                            selectedShotType = type
                            coroutineScope.launch {
                                commentaryText = commentaryEngine.generateCommentary(selectedShotType, selectedRuns)
                                commentaryEngine.speak(commentaryText, customSound = customSound)
                            }
                        },
                        label = { Text(type) }
                    )
                }
            }

            // Runs Selection
            Text(text = "Runs Scored", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (runs in runsOptions) {
                    FilterChip(
                        selected = selectedRuns == runs,
                        onClick = {
                            selectedRuns = runs
                            coroutineScope.launch {
                                commentaryText = commentaryEngine.generateCommentary(selectedShotType, selectedRuns)
                                commentaryEngine.speak(commentaryText, customSound = customSound)
                            }
                        },
                        label = { Text("$runs") }
                    )
                }
            }

            // Direction Angle Slider
            Text(text = "Wagon Wheel Direction Angle: ${directionAngle.toInt()}°", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = directionAngle,
                onValueChange = { directionAngle = it },
                valueRange = 0f..360f,
                steps = 35
            )

            // Commentary Input & Auto-Generate & Instant Speak Button
            Text(text = "AI Commentary & Speech", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = commentaryText,
                onValueChange = { commentaryText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Enter or auto-generate commentary...") },
                maxLines = 4,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                commentaryText = commentaryEngine.generateCommentary(selectedShotType, selectedRuns)
                                commentaryEngine.speak(commentaryText, customSound = customSound)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Auto-Generate Commentary", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )

            Button(
                onClick = {
                    coroutineScope.launch {
                        val finalCommentary = if (commentaryText.isBlank()) {
                            commentaryEngine.generateCommentary(selectedShotType, selectedRuns)
                        } else {
                            commentaryText
                        }
                        commentaryEngine.speak(finalCommentary, customSound = customSound)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Instantly Generate & Speak Commentary")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExperimentalFlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable FlowRowScope.() -> Unit
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = content
    )
}

@Preview(showBackground = true)
@Composable
fun InteractiveModeScreenPreview() {
    MaterialTheme {
        InteractiveModeScreen(
            shots = emptyList(),
            onSaveShot = { _, _, _, _ -> }
        )
    }
}
