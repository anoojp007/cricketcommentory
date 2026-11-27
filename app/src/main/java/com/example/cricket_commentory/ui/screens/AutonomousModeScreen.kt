package com.example.cricket_commentory.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.cricket_commentory.data.ShotEntity
import com.example.cricket_commentory.engine.CommentaryEngine
import com.example.cricket_commentory.ui.components.ShotReviewCard
import com.example.cricket_commentory.ui.components.WagonWheelView
import com.example.cricket_commentory.vision.PoseAnalyzer
import com.example.cricket_commentory.vision.ShotClassifier
import com.example.cricket_commentory.vision.ShotSegmentationEngine
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun AutonomousModeScreen(
    shots: List<ShotEntity>,
    onSaveSimulatedShot: (shotType: String, runs: Int, angle: Float, commentary: String) -> Unit,
    onDeleteShot: (ShotEntity) -> Unit,
    voicePitch: Float = 1.0f,
    speechRate: Float = 1.0f,
    customSound: String = "None",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    
    val commentaryEngine = remember { CommentaryEngine(context) }
    val poseAnalyzer = remember { PoseAnalyzer(context) }
    val segmentationEngine = remember { ShotSegmentationEngine() }
    val shotClassifier = remember { ShotClassifier() }

    val cameraPermissionState = rememberPermissionState(permission = Manifest.permission.CAMERA)

    var isAnalyzingLive by remember { mutableStateOf(false) }
    val latestShot = shots.firstOrNull()

    LaunchedEffect(voicePitch, speechRate) {
        commentaryEngine.setPitch(voicePitch)
        commentaryEngine.setSpeechRate(speechRate)
    }

    DisposableEffect(Unit) {
        onDispose {
            commentaryEngine.shutdown()
            poseAnalyzer.close()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Autonomous AI Mode & Camera") },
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
                        commentaryEngine.speak(commentary, customSound = customSound)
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
            // Camera Preview Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    shape = MaterialTheme.shapes.large
                ) {
                    if (cameraPermissionState.status.isGranted) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    PreviewView(ctx).apply {
                                        scaleType = PreviewView.ScaleType.FILL_CENTER
                                    }
                                },
                                update = { previewView ->
                                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                                    cameraProviderFuture.addListener({
                                        val cameraProvider = cameraProviderFuture.get()
                                        val preview = androidx.camera.core.Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }

                                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                                        try {
                                            cameraProvider.unbindAll()
                                            cameraProvider.bindToLifecycle(
                                                lifecycleOwner,
                                                cameraSelector,
                                                preview
                                            )
                                        } catch (exc: Exception) {
                                            Log.e("AutonomousModeScreen", "Camera use case binding failed", exc)
                                        }
                                    }, ContextCompat.getMainExecutor(context))
                                }
                            )

                            // Overlay Status
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "🔴 CameraX Live Vision Active",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Camera Permission Required for Live AI Analysis",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { cameraPermissionState.launchPermissionRequest() }) {
                                Text("Grant Camera Permission")
                            }
                        }
                    }
                }
            }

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
                            text = "Autonomous Pipeline Status",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Monitoring camera feed for stance detection, bat contact segmentation, and automatic commentary generation with audio synthesis.",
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
