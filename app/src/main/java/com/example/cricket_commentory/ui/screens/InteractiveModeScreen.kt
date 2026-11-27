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
import com.example.cricket_commentory.engine.CommentaryEngine
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveModeScreen(
    onSaveShot: (shotType: String, runs: Int, angle: Float, commentary: String) -> Unit,
    modifier: Modifier = Modifier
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Interactive Mode - Record Shot") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val finalCommentary = if (commentaryText.isBlank()) {
                        "Solid shot played down to the ground."
                    } else {
                        commentaryText
                    }
                    onSaveShot(selectedShotType, selectedRuns, directionAngle, finalCommentary)
                    commentaryEngine.speak("Shot saved: $finalCommentary")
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
                        onClick = { selectedShotType = type },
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
                        onClick = { selectedRuns = runs },
                        label = { Text("$runs") }
                    )
                }
            }

            // Direction Angle Slider
            Text(text = "Wagon Wheel Angle: ${directionAngle.toInt()}°", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = directionAngle,
                onValueChange = { directionAngle = it },
                valueRange = 0f..360f,
                steps = 35
            )

            // Commentary Input & Auto-Generate
            Text(text = "Commentary Text", style = MaterialTheme.typography.titleMedium)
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
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Auto-Generate Commentary", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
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
            onSaveShot = { _, _, _, _ -> }
        )
    }
}
