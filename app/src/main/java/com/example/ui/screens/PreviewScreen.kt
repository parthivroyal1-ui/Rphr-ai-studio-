package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VideoGeneration
import com.example.ui.viewmodel.VideoViewModel
import com.example.utils.AudioManager
import com.example.utils.LanguageManager
import com.example.utils.TTSManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    videoId: Long,
    viewModel: VideoViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language by viewModel.activeLanguage.collectAsState()
    
    val videoState = viewModel.getVideoFlowById(videoId).collectAsState(initial = null)
    val video = videoState.value

    val scope = rememberCoroutineScope()

    // Player States
    var isPlaying by remember { mutableStateOf(false) }
    var currentProgressSeconds by remember { mutableStateOf(0.0) }
    var isDownloaded by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0f) }
    var isDownloading by remember { mutableStateOf(false) }

    // Reset playback and download state when videoId changes
    LaunchedEffect(videoId) {
        isPlaying = false
        currentProgressSeconds = 0.0
        isDownloaded = false
        isDownloading = false
        downloadProgress = 0f
    }

    // Audio & TTS management
    val ttsManager = remember { TTSManager(context.applicationContext) }
    val audioManager = remember { AudioManager() }

    // Lifecycle cleanups
    DisposableEffect(Unit) {
        onDispose {
            ttsManager.stop()
            ttsManager.shutdown()
            audioManager.release()
        }
    }

    // Tick flow for progress
    LaunchedEffect(isPlaying, video) {
        if (video == null) return@LaunchedEffect
        val maxDuration = video.durationSeconds
        if (isPlaying) {
            // Trigger TTS speech on start
            ttsManager.speak(video.voiceoverText, video.language)
            audioManager.playProceduralMusic(video.backgroundMusic)

            while (currentProgressSeconds < maxDuration && isPlaying) {
                delay(50)
                currentProgressSeconds += 0.05
                if (currentProgressSeconds >= maxDuration) {
                    currentProgressSeconds = maxDuration.toDouble()
                    isPlaying = false
                    audioManager.stop()
                }
            }
        } else {
            audioManager.stop()
            ttsManager.stop()
        }
    }

    if (video == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val finalVideo = video
    val totalDuration = finalVideo.durationSeconds

    // Parse scenes
    val parsedScenes = remember(finalVideo.sceneDescription) {
        finalVideo.sceneDescription.split("\n---\n").filter { it.trim().isNotEmpty() }
    }

    // Determine current scene caption
    val currentSceneCaption = remember(currentProgressSeconds, parsedScenes) {
        if (parsedScenes.isEmpty()) {
            finalVideo.prompt
        } else {
            val sceneCount = parsedScenes.size
            val ratio = currentProgressSeconds / totalDuration.toDouble()
            val index = (ratio * sceneCount).toInt().coerceIn(0, sceneCount - 1)
            parsedScenes[index]
        }
    }

    // Style colors for Canvas procedural renderings
    val canvasBgColors = remember(finalVideo.style) {
        when (finalVideo.style.lowercase()) {
            "cinematic", "cinematic శైలి" -> listOf(Color(0xFF130924), Color(0xFF26103A))
            "anime", "యానిమే కార్టూన్" -> listOf(Color(0xFF0F1E36), Color(0xFF1E4620))
            "realistic", "yదార్థ రూపు (రియలిస్టిక్)" -> listOf(Color(0xFF0B1220), Color(0xFF14243C))
            "cartoon", "లఘుచిత్ర శైలి (కార్టూన్)" -> listOf(Color(0xFF2D1414), Color(0xFF4C241B))
            "3d mesh" -> listOf(Color(0xFF07090E), Color(0xFF121824))
            else -> listOf(Color(0xFF141414), Color(0xFF242424))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top app bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("preview_back_btn")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = LanguageManager.getString("preview_title", language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Box(
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = finalVideo.style.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- HIGH FIDELITY PROCEDURAL GENERATIVE VIDEO MONITOR PLAYER ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    .testTag("procedural_video_player"),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Procedural Canvas animation frame loop
                val progressFloat = (currentProgressSeconds / totalDuration.toDouble()).toFloat()
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    // Draw Background Gradient
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = canvasBgColors,
                            center = Offset(canvasWidth / 2f, canvasHeight / 2f),
                            radius = canvasWidth * 0.8f
                        )
                    )

                    // Render gorgeous procedural visual geometry depending on selected style!
                    when (finalVideo.style.lowercase()) {
                        "cinematic", "cinematic శైలి" -> {
                            // Cinematic Mountains & Moving Warm Sun Flares
                            val offsetSun = Offset(
                                canvasWidth * 0.2f + (progressFloat * canvasWidth * 0.6f),
                                canvasHeight * 0.3f
                            )
                            drawCircle(
                                color = Color(0xFFFFD466).copy(alpha = 0.25f),
                                radius = 90.dp.toPx() + (sin(progressFloat * 5f) * 10.dp.toPx()),
                                center = offsetSun
                            )
                            // Sun flare rings
                            drawCircle(
                                color = Color(0xFFFF7C66).copy(alpha = 0.08f),
                                radius = 200.dp.toPx(),
                                center = offsetSun
                            )

                            // Silhouette mountains
                            val path = Path()
                            path.moveTo(0f, canvasHeight)
                            path.lineTo(canvasWidth * 0.3f, canvasHeight * 0.6f)
                            path.lineTo(canvasWidth * 0.7f, canvasHeight * 0.8f)
                            path.lineTo(canvasWidth, canvasHeight * 0.5f)
                            path.lineTo(canvasWidth, canvasHeight)
                            path.close()
                            drawPath(path, Color(0xFF0F071D).copy(alpha = 0.9f))

                            // Golden dust particles drifting upwards
                            for (i in 1..8) {
                                val seedRand = finalVideo.seed + i
                                val particleX = (canvasWidth * ((seedRand * 31 % 100) / 100f) + (progressFloat * 50.dp.toPx())) % canvasWidth
                                val particleY = (canvasHeight * ((seedRand * 17 % 100) / 100f) - (progressFloat * 120.dp.toPx())) % canvasHeight
                                drawCircle(
                                    color = Color(0xFFFFEFA6).copy(alpha = 0.4f),
                                    radius = 4.dp.toPx(),
                                    center = Offset(particleX, if(particleY < 0) particleY + canvasHeight else particleY)
                                )
                            }
                        }

                        "anime", "యానిమే కార్టూన్" -> {
                            // Dynamic action energy patterns & twinkling star particles
                            val pulseRadius = 50.dp.toPx() + (progressFloat * canvasWidth * 0.5f)
                            drawCircle(
                                color = Color(0xFF3BA9FF).copy(alpha = 0.15f),
                                radius = pulseRadius % (canvasWidth * 0.6f),
                                center = Offset(canvasWidth / 2f, canvasHeight / 2f),
                                style = Stroke(width = 4.dp.toPx())
                            )

                            // Speedlines projecting from center
                            for (angle in 0..360 step 30) {
                                val rad = Math.toRadians((angle + (progressFloat * 40)).toDouble())
                                val startDist = canvasHeight * 0.3f
                                val endDist = canvasHeight * 0.6f + (sin(progressFloat * 15f + angle) * 20.dp.toPx())
                                val startX = (canvasWidth / 2f) + (startDist * cos(rad)).toFloat()
                                val startY = (canvasHeight / 2f) + (startDist * sin(rad)).toFloat()
                                val endX = (canvasWidth / 2f) + (endDist * cos(rad)).toFloat()
                                val endY = (canvasHeight / 2f) + (endDist * sin(rad)).toFloat()
                                drawLine(
                                    color = Color.White.copy(alpha = 0.35f),
                                    start = Offset(startX, startY),
                                    end = Offset(endX, endY),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                            
                            // Glowing core
                            drawCircle(
                                color = Color(0xFFE84393).copy(alpha = 0.8f),
                                radius = 18.dp.toPx(),
                                center = Offset(canvasWidth / 2f, canvasHeight / 2f)
                            )
                        }

                        "realistic", "yదార్థ రూపు (రియలిస్టిక్)" -> {
                            // Photorealistic ambient mist and reflective sea waves
                            val pathWave = Path()
                            pathWave.moveTo(0f, canvasHeight * 0.7f)
                            
                            for (x in 0..canvasWidth.toInt() step 20) {
                                val angle = (x / canvasWidth.toFloat() * 2f * Math.PI) + (progressFloat * 2f * Math.PI)
                                val y = canvasHeight * 0.75f + (sin(angle).toFloat() * 12.dp.toPx())
                                pathWave.lineTo(x.toFloat(), y)
                            }
                            pathWave.lineTo(canvasWidth, canvasHeight)
                            pathWave.lineTo(0f, canvasHeight)
                            pathWave.close()
                            drawPath(pathWave, Color(0xFF1E3C72).copy(alpha = 0.75f))

                            // Clouds drifting in sky
                            drawOval(
                                color = Color.White.copy(alpha = 0.12f),
                                topLeft = Offset(canvasWidth * 0.1f + (progressFloat * 50.dp.toPx()), canvasHeight * 0.15f),
                                size = Size(180.dp.toPx(), 45.dp.toPx())
                            )
                        }

                        "cartoon", "లఘుచిత్ర శైలి (కార్టూన్)" -> {
                            // Bouncy stylized cartoon structures
                            val bouncyY = canvasHeight * 0.5f + (sin(progressFloat * 10f) * 30.dp.toPx())
                            drawCircle(
                                color = Color(0xFFFF7979),
                                radius = 35.dp.toPx(),
                                center = Offset(canvasWidth * 0.3f, bouncyY)
                            )
                            drawCircle(
                                color = Color(0xFFF9CA24),
                                radius = 25.dp.toPx(),
                                center = Offset(canvasWidth * 0.65f, canvasHeight * 0.55f - (cos(progressFloat * 10f) * 20.dp.toPx()))
                            )
                            // Playful rings
                            drawCircle(
                                color = Color(0xFF6C5CE7).copy(alpha = 0.3f),
                                radius = 80.dp.toPx(),
                                center = Offset(canvasWidth / 2f, canvasHeight / 2f),
                                style = Stroke(width = 10.dp.toPx())
                            )
                        }

                        else -> {
                            // "3d mesh" wireframe or cyber polygon structure
                            val originX = canvasWidth / 2f
                            val originY = canvasHeight / 2f
                            val radiusBase = 120.dp.toPx()

                            // Render geometric rotating rings
                            for (ringIdx in 1..3) {
                                val scaleRing = ringIdx * 0.6f
                                val phase = progressFloat * 2 * Math.PI + (ringIdx * 1.5)
                                val pathMesh = Path()
                                pathMesh.moveTo(originX + (scaleRing * radiusBase * cos(phase)).toFloat(), originY + (scaleRing * radiusBase * sin(phase) * 0.3f).toFloat())
                                
                                for (angle in 0..360 step 45) {
                                    val rad = Math.toRadians((angle).toDouble())
                                    val ringX = originX + (scaleRing * radiusBase * cos(rad + phase)).toFloat()
                                    val ringY = originY + (scaleRing * radiusBase * sin(rad + phase) * 0.4f).toFloat()
                                    pathMesh.lineTo(ringX, ringY)
                                }
                                pathMesh.close()
                                drawPath(
                                    pathMesh,
                                    color = Color(0xFF00FFCC).copy(alpha = 0.5f),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }

                    // Simulated Scanline Overlay for retro vibe
                    for (y in 0 until canvasHeight.toInt() step 12) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.05f),
                            start = Offset(0f, y.toFloat()),
                            end = Offset(canvasWidth, y.toFloat()),
                            strokeWidth = 1f
                        )
                    }
                }

                // SUBTITLE TEXT OVERLAY (SYNCHRONIZED CAPTION)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentSceneCaption,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 22.sp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                // Loading video indicator
                if (currentProgressSeconds == 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.7f))
                                .clickable { isPlaying = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }

            // VIDEO PLAYBACK PROGRESS BAR SLIDER
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Slider(
                    value = currentProgressSeconds.toFloat().coerceIn(0f, totalDuration.toFloat().coerceAtLeast(1f)),
                    onValueChange = {
                        currentProgressSeconds = it.toDouble()
                    },
                    valueRange = 0f..totalDuration.toFloat().coerceAtLeast(1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playback_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTime(currentProgressSeconds),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                    Text(
                        text = formatTime(totalDuration.toDouble()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            }

            // PLAYER CONTROLS (PLAY/PAUSE/TTS SPEAK/DOWNLOAD)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Play / Pause Button
                Button(
                    onClick = { isPlaying = !isPlaying },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("play_pause_btn")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Playback Control"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) {
                            if (language == "te") "ఆపు (పాజ్)" else "Pause"
                        } else {
                            if (language == "te") "ప్లే చేయి" else "Play Video"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                // Voiceover Repeat Trigger
                FilledIconButton(
                    onClick = {
                        ttsManager.speak(finalVideo.voiceoverText, finalVideo.language)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Voiceover",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                // Music toggle trigger
                FilledTonalIconButton(
                    onClick = {
                        audioManager.playProceduralMusic(finalVideo.backgroundMusic)
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = "BGM Trigger",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            // Export / Download
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDownloaded) {
                                if (language == "te") "గ్యాలరీలో నిల్వ ఉంది" else "Saved Offline!"
                            } else {
                                if (language == "te") "MP4 ఫార్మటులో డౌన్‌లోడ్" else "Export File"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (isDownloaded) {
                                "FlowAI_${finalVideo.seed}.mp4"
                            } else {
                                if (language == "te") "ప్రివ్యూ క్వాలిటీ 1080p" else "HQ MP4 Video Codec"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                        )
                    }

                    if (isDownloading) {
                        CircularProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.size(36.dp)
                        )
                    } else {
                        Button(
                            onClick = {
                                if (isDownloaded) {
                                    Toast.makeText(context, "File already exported!", Toast.LENGTH_SHORT).show()
                                } else {
                                    isDownloading = true
                                    downloadProgress = 0f
                                    // Simulated download loading percent using CoroutineScope
                                    scope.launch {
                                        for (i in 1..10) {
                                            delay(250)
                                            downloadProgress += 0.1f
                                        }
                                        isDownloading = false
                                        isDownloaded = true
                                        Toast.makeText(
                                            context,
                                            LanguageManager.getString("downloaded_toast", language) + "${finalVideo.seed}.mp4",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            modifier = Modifier.testTag("download_video_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Default.Check else Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isDownloaded) {
                                    if (language == "te") "పూర్తి అయింది" else "Downloaded"
                                } else {
                                    LanguageManager.getString("download_btn", language)
                                }
                            )
                        }
                    }
                }
            }

            // --- CINEMATOGRAPHY INSIGHTS / GENERATOR SCRIPTS ---
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = LanguageManager.getString("storyboard_panel", language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    parsedScenes.forEachIndexed { index, scene ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (index + 1).toString(),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = scene,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // VOICE CORES SCREENSHOT
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = LanguageManager.getString("voiceover_panel", language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = finalVideo.voiceoverText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 22.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

private fun formatTime(seconds: Double): String {
    val mins = (seconds / 60).toInt()
    val secs = (seconds % 60).toInt()
    return String.format("%02d:%02d", mins, secs)
}
