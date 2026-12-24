package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BroadcastOnPersonal
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.BroadcastOnPersonal
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.SyncState
import com.example.ui.components.FloatingLiveBanner
import com.example.ui.components.SplashOverlay
import com.example.ui.screens.LiveRoomScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.ReadingsScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SongsScreen
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.SouraReferenceTheme
import com.example.ui.viewmodel.LiveRoomViewModel
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    READINGS("readings", "Readings", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    SONGS("songs", "Songs", Icons.Rounded.MusicNote, Icons.Outlined.MusicNote),
    LIVE("live", "Live", Icons.Rounded.BroadcastOnPersonal, Icons.Outlined.BroadcastOnPersonal),
    SCHEDULE("schedule", "Schedule", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    MORE("more", "More", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val liveViewModel: LiveRoomViewModel = viewModel()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()

            SouraReferenceTheme(themeMode = themeMode) {
                SouraReferenceApp(
                    mainViewModel = mainViewModel,
                    liveViewModel = liveViewModel
                )
            }
        }
    }
}

@Composable
fun SouraReferenceApp(
    mainViewModel: MainViewModel,
    liveViewModel: LiveRoomViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.READINGS) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var showFirebaseSyncDialog by remember { mutableStateOf(false) }

    val snackbarMessage by mainViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val activeRoomCode by liveViewModel.activeRoomCode.collectAsStateWithLifecycle()
    val isLiveHost by liveViewModel.isHost.collectAsStateWithLifecycle()
    val stageVerses by liveViewModel.stageVersesLatestFirst.collectAsStateWithLifecycle()
    val authSession by liveViewModel.authSession.collectAsStateWithLifecycle()
    val allSongs by mainViewModel.allSongs.collectAsStateWithLifecycle()
    val lastSyncText by mainViewModel.lastSyncText.collectAsStateWithLifecycle()
    val syncState by mainViewModel.syncState.collectAsStateWithLifecycle()
    val cloudSongsCount = remember(allSongs) {
        allSongs.count { it.source == com.example.data.model.SongSource.FIREBASE.value }
    }

    LaunchedEffect(Unit) {
        delay(1700)
        showSplash = false
    }

    LaunchedEffect(currentTab) {
        if (currentTab == AppTab.SONGS) {
            mainViewModel.syncFirebaseSongs(silent = true, idToken = authSession?.idToken)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearMessage()
    }

    // Back from secondary tabs returns to Readings tab
    BackHandler(enabled = currentTab != AppTab.READINGS && !showSplash) {
        currentTab = AppTab.READINGS
    }

    val isHostActive = activeRoomCode != null && isLiveHost

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (activeRoomCode != null && currentTab != AppTab.LIVE) {
                                FloatingLiveBanner(
                                    roomCode = activeRoomCode!!,
                                    verseCount = stageVerses.size,
                                    latestText = stageVerses.firstOrNull()?.text
                                        ?: "Waiting for speaker verse…",
                                    onClick = { currentTab = AppTab.LIVE }
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            if (tab == AppTab.LIVE && activeRoomCode != null) {
                                                BadgedBox(
                                                    badge = { Badge(containerColor = LiveEmerald) }
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        if (tab == AppTab.LIVE && activeRoomCode != null) {
                                            BadgedBox(
                                                badge = { Badge(containerColor = LiveEmerald) }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_tab_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                AppTab.READINGS -> ReadingsScreen(
                                    viewModel = mainViewModel,
                                    isLiveHost = isHostActive,
                                    onPushLive = { text -> liveViewModel.pushVerse(text, splitLines = false) }
                                )

                                AppTab.SONGS -> SongsScreen(
                                    viewModel = mainViewModel,
                                    isLiveHost = isHostActive,
                                    onPushLive = { title -> liveViewModel.pushVerse(title, splitLines = false) },
                                    onOpenFirebaseSync = { showFirebaseSyncDialog = true }
                                )

                                AppTab.LIVE -> LiveRoomScreen(
                                    liveViewModel = liveViewModel,
                                    mainViewModel = mainViewModel
                                )

                                AppTab.SCHEDULE -> ScheduleScreen()

                                AppTab.MORE -> MoreScreen(
                                    viewModel = mainViewModel,
                                    authIdToken = authSession?.idToken,
                                    onOpenFavorites = {
                                        mainViewModel.setSongCategory("fav")
                                        currentTab = AppTab.SONGS
                                    },
                                    onOpenFirebaseSyncDialog = { showFirebaseSyncDialog = true }
                                )
                            }
                        }

                        if (useRail && activeRoomCode != null && currentTab != AppTab.LIVE) {
                            FloatingLiveBanner(
                                roomCode = activeRoomCode!!,
                                verseCount = stageVerses.size,
                                latestText = stageVerses.firstOrNull()?.text
                                    ?: "Waiting for speaker verse…",
                                onClick = { currentTab = AppTab.LIVE },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        SplashOverlay(
            visible = showSplash,
            onDismiss = { showSplash = false }
        )
    }

    if (showFirebaseSyncDialog) {
        FirebaseSyncDialog(
            totalSongs = allSongs.size,
            syncedCount = cloudSongsCount,
            lastSyncText = lastSyncText,
            syncState = syncState,
            onSyncFirebase = {
                mainViewModel.syncFirebaseSongs(silent = false, idToken = authSession?.idToken)
            },
            onClearSynced = { mainViewModel.clearSyncedFirebaseSongs() },
            onDismiss = {
                showFirebaseSyncDialog = false
                if (syncState !is SyncState.Syncing) {
                    mainViewModel.clearSyncState()
                }
            }
        )
    }
}

@Composable
private fun FirebaseSyncDialog(
    totalSongs: Int,
    syncedCount: Int,
    lastSyncText: String,
    syncState: SyncState,
    onSyncFirebase: () -> Unit,
    onClearSynced: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Firebase Songs Sync",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Close sync dialog",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Naye songs seedhe Firebase se sync hokar phone ke offline Room database mein save ho jate hain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Songs Offline",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalSongs ($syncedCount Firebase)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (lastSyncText.isNotBlank()) {
                        Text(
                            text = "Last sync: $lastSyncText",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald
                        )
                    }

                    if (syncState !is SyncState.Idle) {
                        val (msg, tint) = when (syncState) {
                            is SyncState.Syncing -> syncState.message to MaterialTheme.colorScheme.primary
                            is SyncState.Success -> syncState.message to LiveEmerald
                            is SyncState.Error -> syncState.message to MaterialTheme.colorScheme.error
                            SyncState.Idle -> "" to Color.Unspecified
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (syncState is SyncState.Syncing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            }
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = tint,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Button(
                        onClick = onSyncFirebase,
                        enabled = syncState !is SyncState.Syncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dialog_sync_firebase_button")
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Now from Firebase")
                    }

                    if (syncedCount > 0) {
                        OutlinedButton(
                            onClick = onClearSynced,
                            enabled = syncState !is SyncState.Syncing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dialog_clear_firebase_button")
                        ) {
                            Text("Clear Synced Songs ($syncedCount)", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
