package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.LocalSong
import com.example.data.model.PlaylistSong
import com.example.ui.ChatMessage
import com.example.ui.PlayerState
import com.example.ui.SongViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val CosmicPrimary: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

val CosmicSecondary: Color
    @Composable
    get() = MaterialTheme.colorScheme.secondary

val CosmicTertiary: Color
    @Composable
    get() = MaterialTheme.colorScheme.tertiary

val CosmicBackground: Color
    @Composable
    get() = MaterialTheme.colorScheme.background

val CosmicSurface: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface

val CosmicSurfaceCard: Color
    @Composable
    get() = MaterialTheme.colorScheme.surfaceVariant

val CosmicTextPrimary: Color
    @Composable
    get() = MaterialTheme.colorScheme.onBackground

val CosmicTextSecondary: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val GlassBorder: Color
    @Composable
    get() = MaterialTheme.colorScheme.outlineVariant

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Dashboard", Icons.Rounded.Dashboard)
    object Library : Screen("library", "Library", Icons.Rounded.MusicNote)
    object Playlist : Screen("playlist", "Sync Playlist", Icons.Rounded.Sync)
    object Assistant : Screen("assistant", "AI Agent", Icons.Rounded.SmartToy)
    object Settings : Screen("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
fun SongVaultApp(viewModel: SongViewModel = viewModel()) {
    val navController = rememberNavController()
    val isDarkMode by viewModel.isDarkMode.collectAsState()

    MyApplicationTheme(darkTheme = isDarkMode) {
        Scaffold(
            bottomBar = {
                Column {
                    MiniPlayerBar(viewModel = viewModel)
                    SongVaultBottomNavigation(navController = navController)
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Background Gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (isDarkMode) {
                                    listOf(CosmicBackground, CosmicBackground, Color(0xFF121212))
                                } else {
                                    listOf(LightBackground, LightBackground, Color(0xFFE3E5EE))
                                }
                            )
                        )
                )

                NavHost(
                    navController = navController,
                    startDestination = Screen.Dashboard.route
                ) {
                    composable(Screen.Dashboard.route) {
                        DashboardScreen(viewModel = viewModel)
                    }
                    composable(Screen.Library.route) {
                        LibraryScreen(viewModel = viewModel)
                    }
                    composable(Screen.Playlist.route) {
                        PlaylistScreen(viewModel = viewModel)
                    }
                    composable(Screen.Assistant.route) {
                        AssistantScreen(viewModel = viewModel)
                    }
                    composable(Screen.Settings.route) {
                        SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun SongVaultBottomNavigation(navController: NavController) {
    val items = listOf(
        Screen.Dashboard,
        Screen.Library,
        Screen.Playlist,
        Screen.Assistant,
        Screen.Settings
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        tonalElevation = 8.dp,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        items.forEach { screen ->
            val selected = currentRoute == screen.route
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.title,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                label = {
                    Text(
                        text = screen.title,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp
                    )
                },
                selected = selected,
                onClick = {
                    if (currentRoute != screen.route) {
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                ),
                modifier = Modifier.testTag("nav_${screen.route}")
            )
        }
    }
}

// --- DASHBOARD SCREEN ---
@Composable
fun DashboardScreen(viewModel: SongViewModel) {
    val songs by viewModel.allSongs.collectAsState()
    val duplicates by viewModel.duplicateSongs.collectAsState()
    val uniques by viewModel.uniqueSongs.collectAsState()
    val scanState by viewModel.scanState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HeaderSection()
        }

        item {
            ScanProgressCard(scanState = scanState, onStartScan = { viewModel.startFolderScan() }, onCancelScan = { viewModel.cancelScan() })
        }

        item {
            MetricsGrid(
                totalCount = songs.size,
                duplicateCount = duplicates.size,
                uniqueCount = uniques.size
            )
        }

        item {
            StorageSavedCard(songs = songs, duplicates = duplicates, viewModel = viewModel)
        }

        item {
            DashboardChartsSection(songs = songs)
        }
    }
}

@Composable
fun HeaderSection() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "SongVault AI",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 0.5.sp
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Intelligent Offline Music Manager",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ScanProgressCard(
    scanState: com.example.ui.ScanState,
    onStartScan: () -> Unit,
    onCancelScan: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Scanner,
                        contentDescription = "Scanner",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = if (scanState.isScanning) "Scanning Music Folders" else "Offline Music Scanner",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (scanState.isScanning) {
                    IconButton(
                        onClick = onCancelScan,
                        modifier = Modifier.testTag("cancel_scan_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel Scan", tint = Color.Red)
                    }
                }
            }

            if (scanState.isScanning) {
                LinearProgressIndicator(
                    progress = { scanState.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Scanned: ${scanState.scannedCount}/${scanState.totalCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Remaining: ~${scanState.remainingSeconds}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Current: ${scanState.currentSongName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "Perform an incremental scan on your SD card, Downloads, and local folders to automatically group and deduplicate songs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onStartScan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("start_scan_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Scan icon")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Internal Storage & SD Card")
                }
            }
        }
    }
}

@Composable
fun MetricsGrid(
    totalCount: Int,
    duplicateCount: Int,
    uniqueCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MetricItem(
            label = "Total Songs",
            value = totalCount.toString(),
            icon = Icons.Rounded.MusicNote,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        MetricItem(
            label = "Duplicates",
            value = duplicateCount.toString(),
            icon = Icons.Rounded.FileCopy,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        MetricItem(
            label = "Unique Songs",
            value = uniqueCount.toString(),
            icon = Icons.Rounded.CheckCircle,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun MetricItem(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun StorageSavedCard(
    songs: List<LocalSong>,
    duplicates: List<LocalSong>,
    viewModel: SongViewModel
) {
    val totalWastedBytes = duplicates.sumOf { it.fileSize }
    val wastedMb = (totalWastedBytes.toDouble() / (1024.0 * 1024.0)).roundToInt()
    val localTertiary = CosmicTertiary
    
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Draw a Custom Gauge using Canvas
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .drawBehind {
                        val strokeWidth = 8.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        drawArc(
                            color = Color(0x20FF007F),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                            size = Size(diameter, diameter),
                            style = Stroke(strokeWidth, cap = StrokeCap.Round)
                        )
                        // progress indicator (say, 75% saved)
                        drawArc(
                            color = localTertiary,
                            startAngle = -90f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                            size = Size(diameter, diameter),
                            style = Stroke(strokeWidth, cap = StrokeCap.Round)
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${wastedMb}MB",
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = localTertiary
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Storage Recovery Hub",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "You can recover ${wastedMb}MB of storage space by wiping duplicate files and retaining only the highest quality copies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                if (duplicates.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Smart Pruning Strategies:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CosmicSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.pruneDuplicatesByPolicy("QUALITY") },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPrimary),
                            modifier = Modifier.weight(1f).testTag("keep_quality_btn"),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HighQuality, 
                                contentDescription = null, 
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Quality", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.pruneDuplicatesByPolicy("NEWEST") },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary),
                            modifier = Modifier.weight(1f).testTag("keep_newest_btn"),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FiberNew, 
                                contentDescription = null, 
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Newest", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.pruneDuplicatesByPolicy("OLDEST") },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicTertiary),
                            modifier = Modifier.weight(1f).testTag("keep_oldest_btn"),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History, 
                                contentDescription = null, 
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Oldest", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardChartsSection(songs: List<LocalSong>) {
    val languages = songs.groupBy { it.language }.mapValues { it.value.size }
    val movies = songs.groupBy { it.movie }.mapValues { it.value.size }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "Library Insights & Analytics",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Language distribution card
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Language Split", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (languages.isEmpty()) {
                        Text("No data available", style = MaterialTheme.typography.bodySmall)
                    } else {
                        languages.forEach { (lang, count) ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(lang, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    Text("$count songs", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                LinearProgressIndicator(
                                    progress = { count.toFloat() / songs.size },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .height(4.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // Movies distribution card
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Top Movies", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (movies.isEmpty()) {
                        Text("No data available", style = MaterialTheme.typography.bodySmall)
                    } else {
                        movies.entries.sortedByDescending { it.value }.take(4).forEach { (movie, count) ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(movie, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$count", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                LinearProgressIndicator(
                                    progress = { count.toFloat() / songs.size },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .height(4.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- LIBRARY SCREEN ---
@Composable
fun LibraryScreen(viewModel: SongViewModel) {
    val songs by viewModel.filteredSongs.collectAsState()
    val allSongsCount by viewModel.allSongs.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    
    val selectedLang by viewModel.filterLanguage.collectAsState()
    val selectedMovie by viewModel.filterMovie.collectAsState()
    val showDuplicates by viewModel.showDuplicatesOnly.collectAsState()
    val showFavorites by viewModel.showFavoritesOnly.collectAsState()

    var showEditorForSong by remember { mutableStateOf<LocalSong?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // AI Title & Scanner Row
        val suggestions by viewModel.metadataSuggestions.collectAsState()
        val isEnriching by viewModel.isEnriching.collectAsState()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Library",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Button(
                onClick = { viewModel.autoScanAndEnrichAll() },
                colors = ButtonDefaults.buttonColors(containerColor = CosmicTertiary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("ai_enrich_all_button"),
                enabled = !isEnriching
            ) {
                if (isEnriching) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Auto-Enrich", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (isEnriching) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                color = CosmicSecondary
            )
        }

        // Suggestions Tray
        if (suggestions.isNotEmpty()) {
            Text(
                text = "AI Metadata Suggestions (${suggestions.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = CosmicSecondary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(suggestions.values.toList(), key = { it.filePath }) { suggestion ->
                    GlassCard(
                        modifier = Modifier
                            .width(280.dp)
                            .testTag("suggestion_card_${suggestion.title}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SmartToy, 
                                        contentDescription = null, 
                                        tint = CosmicSecondary, 
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("AI MATCH", fontSize = 9.sp, fontWeight = FontWeight.Black, color = CosmicSecondary)
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = CosmicTertiary.copy(alpha = 0.15f)
                                ) {
                                    val pct = (suggestion.confidenceScore * 100).roundToInt()
                                    Text(
                                        text = "$pct% CONFIDENCE",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        color = CosmicTertiary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AsyncImage(
                                    model = suggestion.albumArtworkUri,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = suggestion.title, 
                                        fontWeight = FontWeight.Bold, 
                                        fontSize = 13.sp, 
                                        maxLines = 1, 
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = suggestion.artist, 
                                        style = MaterialTheme.typography.bodySmall, 
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, 
                                        fontSize = 11.sp, 
                                        maxLines = 1, 
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${suggestion.movie} • ${suggestion.year}", 
                                        fontSize = 10.sp, 
                                        color = CosmicTertiary, 
                                        maxLines = 1, 
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { viewModel.acceptSuggestion(suggestion.filePath) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CosmicSecondary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).height(28.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Accept", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.rejectSuggestion(suggestion.filePath) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).height(28.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search bar
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.searchQuery.value = it },
            placeholder = { Text("Search songs, movies, artists, singer...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
            )
        )

        // Filter chips list
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = showDuplicates,
                    onClick = { viewModel.showDuplicatesOnly.value = !showDuplicates },
                    label = { Text("Duplicates Only") },
                    leadingIcon = { if (showDuplicates) Icon(Icons.Rounded.Check, contentDescription = "Check") }
                )
            }

            item {
                FilterChip(
                    selected = showFavorites,
                    onClick = { viewModel.showFavoritesOnly.value = !showFavorites },
                    label = { Text("Favorites") },
                    leadingIcon = { if (showFavorites) Icon(Icons.Rounded.Star, contentDescription = "Star") }
                )
            }

            // Quick languages filters
            val uniqueLanguages = allSongsCount.map { it.language }.distinct()
            items(uniqueLanguages) { lang ->
                val isSelected = selectedLang == lang
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.filterLanguage.value = if (isSelected) null else lang },
                    label = { Text(lang) }
                )
            }

            // Movies filters
            val uniqueMovies = allSongsCount.map { it.movie }.distinct().filter { it.isNotEmpty() && it != "N/A" }
            items(uniqueMovies) { movie ->
                val isSelected = selectedMovie == movie
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.filterMovie.value = if (isSelected) null else movie },
                    label = { Text(movie) }
                )
            }
        }

        // Active filters banner
        if (selectedLang != null || selectedMovie != null || showDuplicates || showFavorites) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Active Filters applied",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = {
                    viewModel.filterLanguage.value = null
                    viewModel.filterMovie.value = null
                    viewModel.showDuplicatesOnly.value = false
                    viewModel.showFavoritesOnly.value = false
                    viewModel.filterArtist.value = null
                }) {
                    Text("Clear All Filters", color = CosmicTertiary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Songs list
        if (songs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicOff,
                        contentDescription = "No songs",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        "No songs matched your filters",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Try triggering a scanner scan or clear active filters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(songs, key = { it.filePath }) { song ->
                    SongRowItem(
                        song = song,
                        onPlay = { viewModel.playSong(song) },
                        onEdit = { showEditorForSong = song },
                        onToggleFavorite = { viewModel.toggleFavorite(song) },
                        onDelete = { viewModel.deleteSong(song.filePath) }
                    )
                }
            }
        }
    }

    if (showEditorForSong != null) {
        MetadataEditorDialog(
            song = showEditorForSong!!,
            viewModel = viewModel,
            onDismiss = { showEditorForSong = null },
            onSave = { title, artist, movie, album, genre, year, language ->
                viewModel.updateSongMetadata(
                    filePath = showEditorForSong!!.filePath,
                    title = title,
                    artist = artist,
                    movie = movie,
                    album = album,
                    genre = genre,
                    year = year,
                    language = language
                )
                showEditorForSong = null
            }
        )
    }
}

@Composable
fun SongRowItem(
    song: LocalSong,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    var expandedMenu by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .testTag("song_item_${song.filePath.substringAfterLast("/")}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Album Cover / Vinyl Artwork Indicator
            if (song.albumArtworkUri != null && song.albumArtworkUri.isNotEmpty() && song.albumArtworkUri.startsWith("http")) {
                AsyncImage(
                    model = song.albumArtworkUri,
                    contentDescription = "Song Artwork",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Song Artwork",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = song.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (song.isDuplicate) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        ) {
                            val pct = (song.confidenceScore * 100).roundToInt()
                            Text(
                                text = "DUPLICATE ($pct% MATCH)",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "${song.artist} • ${song.movie}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quick favorite action
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (song.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite icon",
                    tint = if (song.isFavorite) CosmicSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(onClick = { expandedMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options")
                }
                DropdownMenu(
                    expanded = expandedMenu,
                    onDismissRequest = { expandedMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Metadata") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            expandedMenu = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Song") },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = Color.Red) },
                        onClick = {
                            expandedMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

// --- METADATA EDITOR DIALOG ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetadataEditorDialog(
    song: LocalSong,
    viewModel: SongViewModel,
    onDismiss: () -> Unit,
    onSave: (title: String, artist: String, movie: String, album: String, genre: String, year: String, language: String) -> Unit
) {
    var title by remember { mutableStateOf(song.title) }
    var artist by remember { mutableStateOf(song.artist) }
    var movie by remember { mutableStateOf(song.movie) }
    var album by remember { mutableStateOf(song.album) }
    var genre by remember { mutableStateOf(song.genre) }
    var year by remember { mutableStateOf(song.year) }
    var language by remember { mutableStateOf(song.language) }

    var isAILoading by remember { mutableStateOf(false) }
    var aiConfidenceScore by remember { mutableStateOf<Float?>(null) }
    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit Metadata", fontWeight = FontWeight.Bold)
                if (aiConfidenceScore != null) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = CosmicSecondary.copy(alpha = 0.15f)
                    ) {
                        val pct = (aiConfidenceScore!! * 100).roundToInt()
                        Text(
                            text = "AI Match ($pct%)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CosmicSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // AI Smart Tag Autofill Trigger
                Button(
                    onClick = {
                        coroutineScope.launch {
                            isAILoading = true
                            try {
                                val suggestion = viewModel.queryEnrichmentSuggestion(song.filePath, title, artist)
                                title = suggestion.title
                                artist = suggestion.artist
                                movie = suggestion.movie
                                album = suggestion.album
                                genre = suggestion.genre
                                year = suggestion.year
                                language = suggestion.language
                                aiConfidenceScore = suggestion.confidenceScore
                            } catch (e: Exception) {
                                e.printStackTrace()
                            } finally {
                                isAILoading = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicTertiary),
                    modifier = Modifier.fillMaxWidth().testTag("ai_fill_metadata_button"),
                    enabled = !isAILoading
                ) {
                    if (isAILoading) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Querying online databases...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Smart Fill Tags (AcoustID / MusicBrainz)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = movie, onValueChange = { movie = it }, label = { Text("Movie") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Year") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, artist, movie, album, genre, year, language) }) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// --- PLAYLIST COMPARE SCREEN ---
@Composable
fun PlaylistScreen(viewModel: SongViewModel) {
    val playlistUrl by viewModel.playlistUrl.collectAsState()
    val isComparing by viewModel.isComparingPlaylist.collectAsState()
    val localSongs by viewModel.allSongs.collectAsState()
    val playlistSongs by viewModel.allPlaylistSongs.collectAsState()

    val currentPlaylistSongs = playlistSongs.filter { it.playlistUrl == playlistUrl }

    // Identify state categories based on cross referencing
    val matchedSongs = currentPlaylistSongs.filter { cloudSong ->
        localSongs.any { local -> local.title.equals(cloudSong.title, ignoreCase = true) }
    }
    
    val missingSongs = currentPlaylistSongs.filter { cloudSong ->
        localSongs.none { local -> local.title.equals(cloudSong.title, ignoreCase = true) }
    }

    val extraSongs = localSongs.filter { local ->
        currentPlaylistSongs.none { cloud -> cloud.title.equals(local.title, ignoreCase = true) }
    }

    val completionPercentage = if (currentPlaylistSongs.isNotEmpty()) {
        (matchedSongs.size.toFloat() / currentPlaylistSongs.size.toFloat() * 100f).roundToInt()
    } else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Playlist Cloud Linker",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = playlistUrl,
                    onValueChange = { viewModel.playlistUrl.value = it },
                    label = { Text("YouTube / YouTube Music Playlist URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.comparePlaylist()
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (isComparing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Sync & Compare Library")
                }
            }
        }

        // Completion & Statistics Overview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(modifier = Modifier.weight(1.3f)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Completion Index", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$completionPercentage%", fontSize = 28.sp, fontWeight = FontWeight.Black, color = CosmicSecondary)
                    
                    LinearProgressIndicator(
                        progress = { completionPercentage.toFloat() / 100f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = CosmicSecondary
                    )
                    Text("Found ${matchedSongs.size} of ${currentPlaylistSongs.size} tracks", fontSize = 11.sp)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricsMiniCard(label = "Missing Items", count = missingSongs.size.toString(), color = Color.Red)
                MetricsMiniCard(label = "Extra Local", count = extraSongs.size.toString(), color = CosmicTertiary)
            }
        }

        // Dedicated Tab-content for Sync results
        var selectedResultTab by remember { mutableStateOf(0) }
        TabRow(selectedTabIndex = selectedResultTab, containerColor = Color.Transparent) {
            Tab(selected = selectedResultTab == 0, onClick = { selectedResultTab = 0 }) {
                Text("Missing Songs (${missingSongs.size})", modifier = Modifier.padding(vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = selectedResultTab == 1, onClick = { selectedResultTab = 1 }) {
                Text("Extra Offline (${extraSongs.size})", modifier = Modifier.padding(vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Tab Content Lists
        Box(modifier = Modifier.weight(1f)) {
            if (selectedResultTab == 0) {
                if (missingSongs.isEmpty()) {
                    Text("Fantastic! You have zero missing songs locally.", modifier = Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(missingSongs) { cloudSong ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cloudSong.title, fontWeight = FontWeight.Bold)
                                        Text("${cloudSong.artist} • ${cloudSong.album}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.downloadMissingSong(cloudSong)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Download missing", tint = CosmicSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (extraSongs.isEmpty()) {
                    Text("Your library is clean! No extra local songs found.", modifier = Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(extraSongs) { localSong ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(localSong.title, fontWeight = FontWeight.Bold)
                                        Text("${localSong.artist} • Extra Offline", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { viewModel.deleteSong(localSong.filePath) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete extra", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricsMiniCard(label: String, count: String, color: Color) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(count, fontSize = 16.sp, fontWeight = FontWeight.Black, color = color)
        }
    }
}

// --- AI CHAT ASSISTANT SCREEN ---
@Composable
fun AssistantScreen(viewModel: SongViewModel) {
    val chatHistory by viewModel.chatHistory.collectAsState()
    val isTyping by viewModel.isChatTyping.collectAsState()
    var messageText by remember { mutableStateOf("") }

    val shortcutCommands = listOf(
        "Find duplicate songs",
        "Show Leo songs",
        "Show Tamil songs",
        "Organize my library"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SongVault AI Assistant", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        // Shortcut Command Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shortcutCommands) { cmd ->
                SuggestionChip(
                    onClick = { viewModel.sendChatMessage(cmd) },
                    label = { Text(cmd, fontSize = 11.sp) },
                    modifier = Modifier.testTag("ai_chip_$cmd")
                )
            }
        }

        // Chats lists
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            reverseLayout = false
        ) {
            items(chatHistory) { msg ->
                ChatBubble(message = msg)
            }

            if (isTyping) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI Assistant is typing...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                placeholder = { Text("Ask anything...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_text"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )
            )

            FloatingActionButton(
                onClick = {
                    if (messageText.trim().isNotEmpty()) {
                        viewModel.sendChatMessage(messageText)
                        messageText = ""
                    }
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White)
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.sender == "user"
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val bgBrush = if (isUser) {
        Brush.linearGradient(colors = listOf(CosmicPrimary, CosmicTertiary))
    } else {
        Brush.linearGradient(colors = listOf(Color(0xFF232742), Color(0xFF1D2136)))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 0.dp,
                        bottomEnd = if (isUser) 0.dp else 16.dp
                    )
                )
                .background(bgBrush)
                .padding(12.dp)
        ) {
            Text(
                text = message.text,
                color = Color.White,
                fontSize = 13.sp,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// --- SETTINGS SCREEN ---
@Composable
fun SettingsScreen(viewModel: SongViewModel) {
    var backupStatusText by remember { mutableStateOf("") }
    val sensitivity by viewModel.duplicateSensitivity.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val automaticScan by viewModel.automaticScan.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Settings & Configurations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        // Scanner settings
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Duplicate Sensitivity", fontWeight = FontWeight.Bold)
                    Text("Adjust tolerance sensitivity scoring of matching fingerprints and metadata text similarity.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = sensitivity,
                        onValueChange = { viewModel.duplicateSensitivity.value = it },
                        onValueChangeFinished = { viewModel.runDuplicateDetection() },
                        valueRange = 0.5f..0.95f,
                        modifier = Modifier.testTag("sensitivity_slider")
                    )
                    Text("Sensitivity Rating: ${(sensitivity * 100).roundToInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CosmicSecondary)
                }
            }
        }

        // Sync & Mode options
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Preferences", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isDarkMode) "Theme Color Mode (Dark Mode)" else "Theme Color Mode (Light Mode)", fontSize = 13.sp)
                        Switch(checked = isDarkMode, onCheckedChange = { viewModel.isDarkMode.value = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Incremental Automatic Scan", fontSize = 13.sp)
                        Switch(checked = automaticScan, onCheckedChange = { viewModel.automaticScan.value = it })
                    }
                }
            }
        }

        // Backup & Database
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Database Administration", fontWeight = FontWeight.Bold)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { backupStatusText = viewModel.backupDatabase() },
                            modifier = Modifier.weight(1f).testTag("backup_button")
                        ) {
                            Text("Backup Database", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { backupStatusText = viewModel.restoreDatabase() },
                            modifier = Modifier.weight(1f).testTag("restore_button")
                        ) {
                            Text("Restore Database", fontSize = 12.sp)
                        }
                    }

                    if (backupStatusText.isNotEmpty()) {
                        Text(
                            text = backupStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = CosmicSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Privacy card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Lock", tint = CosmicSecondary, modifier = Modifier.size(20.dp))
                        Text("On-Device Privacy Assured", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Text(
                        "SongVault AI does not transmit files or audio data from your phone. AI indexing processes completely offline on-device.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// --- MINI PLAYER BAR ---
@Composable
fun MiniPlayerBar(viewModel: SongViewModel) {
    val playerState by viewModel.playerState.collectAsState()
    val song = playerState.currentSong ?: return
    var showFullPlayer by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable { showFullPlayer = true }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CosmicPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = "Playing", tint = Color.White)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.togglePlayback() }) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause"
                    )
                }
                IconButton(onClick = { viewModel.nextSong() }) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next")
                }
            }
        }
    }

    if (showFullPlayer) {
        FullMusicPlayerDialog(
            playerState = playerState,
            onDismiss = { showFullPlayer = false },
            onTogglePlayback = { viewModel.togglePlayback() },
            onNext = { viewModel.nextSong() },
            onPrev = { viewModel.prevSong() },
            onToggleShuffle = { viewModel.toggleShuffle() },
            onToggleRepeat = { viewModel.toggleRepeat() },
            onSeek = { viewModel.seekTo(it) }
        )
    }
}

// --- FULL MUSIC PLAYER DIALOG ---
@Composable
fun FullMusicPlayerDialog(
    playerState: PlayerState,
    onDismiss: () -> Unit,
    onTogglePlayback: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val song = playerState.currentSong ?: return
    var showLyrics by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0E13)),
        confirmButton = {},
        text = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header dismiss bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize", tint = Color.White)
                    }
                    Text("Now Playing", fontWeight = FontWeight.Bold, color = Color.White)
                    IconButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = "Lyrics Toggle",
                            tint = if (showLyrics) CosmicSecondary else Color.White
                        )
                    }
                }

                if (showLyrics) {
                    // Lyrics View panel
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = song.title,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            color = CosmicSecondary
                        )
                        Text(
                            text = song.lyrics.ifEmpty { "Lyrics not available for this song." },
                            textAlign = TextAlign.Center,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 28.sp,
                            color = Color.White
                        )
                    }
                } else {
                    // Huge Animated Record Artwork representation
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        colors = listOf(CosmicPrimary, CosmicTertiary, CosmicSecondary, CosmicPrimary)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black)
                            )
                        }

                        Spacer(modifier = Modifier.height(36.dp))

                        Text(
                            text = song.title,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${song.artist} • ${song.album}",
                            fontSize = 14.sp,
                            color = CosmicTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Controls and Slider section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Progress Slider
                    Column {
                        Slider(
                            value = playerState.positionMs.toFloat(),
                            onValueChange = { onSeek(it.toLong()) },
                            valueRange = 0f..playerState.durationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = CosmicSecondary,
                                activeTrackColor = CosmicSecondary
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(formatDuration(playerState.positionMs), color = Color.White, fontSize = 11.sp)
                            Text(formatDuration(playerState.durationMs), color = Color.White, fontSize = 11.sp)
                        }
                    }

                    // Playing Action Bar controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (playerState.isShuffle) CosmicSecondary else Color.White
                            )
                        }

                        IconButton(onClick = onPrev) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Prev", tint = Color.White, modifier = Modifier.size(36.dp))
                        }

                        IconButton(
                            onClick = onTogglePlayback,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        ) {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        IconButton(onClick = onNext) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(36.dp))
                        }

                        IconButton(onClick = onToggleRepeat) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                tint = if (playerState.isRepeat) CosmicSecondary else Color.White
                            )
                        }
                    }
                }
            }
        }
    )
}

// --- CORE UTILITY VIEWS ---
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, GlassBorder),
        tonalElevation = 0.dp
    ) {
        content()
    }
}

fun formatDuration(ms: Long): String {
    val sec = (ms / 1000) % 60
    val min = (ms / (1000 * 60)) % 60
    return String.format("%d:%02d", min, sec)
}
