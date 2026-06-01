package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.VideoViewModel
import com.example.utils.LanguageManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: VideoViewModel,
    onNavigateToDashboard: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onSelectVideo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val language by viewModel.activeLanguage.collectAsState()
    val videos by viewModel.allVideos.collectAsState()
    val activeUser by viewModel.activeUser.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = LanguageManager.getString("recent_title", language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (language == "te") "${videos.size} సృష్టించిన దృశ్యాలు నిల్వ ఉన్నాయి" else "${videos.size} total visual clips compiled",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Quick back home shortcut icon
            IconButton(
                onClick = onNavigateToDashboard,
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Video",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Gallery Stream
        if (videos.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MovieFilter,
                        contentDescription = "Blank Gallery",
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                    )
                    Text(
                        text = if (language == "te") "ఇంకా వీడియోలు ఏవీ సృష్టించబడలేదు!" else "Your creation gallery is empty!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (language == "te") "ప్రాంప్ట్ బాక్స్ లో మీ ఆలోచనను రాసి సృష్టించు బటన్ నొక్కండి." else "Enter some visual text instructions on the main workspace screen to compile cinematic frames.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Button(
                        onClick = onNavigateToDashboard,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (language == "te") "వీడియోను రచించు" else "Open Creative Desk")
                    }
                }
            }
        } else {
            // Adaptive Responsive LazyVerticalGrid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(videos) { video ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectVideo(video.id) }
                            .testTag("gallery_card_${video.id}"),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column {
                            // Video Thumbnail Placeholder
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .background(
                                        Brush.linearGradient(
                                            colors = when (video.style.lowercase()) {
                                                "cinematic", "cinematic శైలి" -> listOf(Color(0xFF26103A), Color(0xFFA155FF))
                                                "anime", "యానిమే కార్టూన్" -> listOf(Color(0xFF0F1E36), Color(0xFF3885FF))
                                                "realistic", "yదార్థ రూపు (రియలిస్టిక్)", "realistic" -> listOf(Color(0xFF14243C), Color(0xFF00FFCC))
                                                "cartoon", "లఘుచిత్ర శైలి (కార్టూన్)" -> listOf(Color(0xFF4C241B), Color(0xFFFF7979))
                                                "3d mesh" -> listOf(Color(0xFF121824), Color(0xFFE84393))
                                                else -> listOf(Color(0xFF242424), Color(0xFF4A4A4A))
                                            }
                                        )
                                    )
                                    .padding(8.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = video.style,
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${video.durationSeconds}s",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Dynamic prompt and timestamp
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = video.prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val dateStr = remember(video.timestamp) {
                                        val df = SimpleDateFormat("MMM dd", Locale.getDefault())
                                        df.format(Date(video.timestamp))
                                    }

                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )

                                    // Quick Delete Button
                                    IconButton(
                                        onClick = { viewModel.deleteVideoRecord(video) },
                                        modifier = Modifier
                                            .size(24.dp)
                                            .testTag("delete_btn_${video.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Nav Bar representation
        NavigationBar(
            tonalElevation = 8.dp
        ) {
            NavigationBarItem(
                selected = false,
                onClick = onNavigateToDashboard,
                icon = { Icon(Icons.Default.AddCircle, contentDescription = null) },
                label = { Text(LanguageManager.getString("nav_create", language)) }
            )
            NavigationBarItem(
                selected = true,
                onClick = { },
                icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                label = { Text(LanguageManager.getString("nav_history", language)) }
            )
            if (activeUser?.role == "admin") {
                NavigationBarItem(
                    selected = false,
                    onClick = onNavigateToAdmin,
                    icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                    label = { Text(LanguageManager.getString("nav_admin", language)) }
                )
            }
            NavigationBarItem(
                selected = false,
                onClick = { viewModel.handleLogout() },
                icon = { Icon(Icons.Default.ExitToApp, contentDescription = null) },
                label = { Text(LanguageManager.getString("logout", language)) }
            )
        }
    }
}
