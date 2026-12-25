package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BroadcastOnPersonal
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LiveMember
import com.example.data.model.LiveRoom
import com.example.data.model.ReadingEntry
import com.example.data.model.SongItem
import com.example.data.model.StageVerse
import com.example.data.model.StaticChurchData
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FullscreenTextDialog
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareTextViaWhatsApp
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LiveEmeraldBg
import com.example.ui.theme.LiveEmeraldBgDark
import com.example.ui.theme.LoraDisplay
import com.example.ui.theme.NotoSansOriya
import com.example.ui.viewmodel.LiveRoomViewModel
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRoomScreen(
    liveViewModel: LiveRoomViewModel,
    mainViewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val session by liveViewModel.authSession.collectAsStateWithLifecycle()
    val authPanel by liveViewModel.authPanel.collectAsStateWithLifecycle()
    val hostAuthMode by liveViewModel.hostAuthMode.collectAsStateWithLifecycle()
    val hasRegistered by liveViewModel.hasRegistered.collectAsStateWithLifecycle()
    val lastEmail by liveViewModel.lastEmail.collectAsStateWithLifecycle()
    val savedGuestName by liveViewModel.savedGuestName.collectAsStateWithLifecycle()
    val authBusy by liveViewModel.authBusy.collectAsStateWithLifecycle()
    val authMessage by liveViewModel.authMessage.collectAsStateWithLifecycle()
    val authIsSuccess by liveViewModel.authIsSuccess.collectAsStateWithLifecycle()

    val activeRooms by liveViewModel.filteredActiveRooms.collectAsStateWithLifecycle()
    val selectedArea by liveViewModel.selectedArea.collectAsStateWithLifecycle()
    val maxRadiusKm by liveViewModel.maxRadiusKm.collectAsStateWithLifecycle()
    val userLocation by liveViewModel.userLocation.collectAsStateWithLifecycle()
    val recentRooms by liveViewModel.recentRooms.collectAsStateWithLifecycle()
    val activeRoomCode by liveViewModel.activeRoomCode.collectAsStateWithLifecycle()
    val activeRoomArea by liveViewModel.activeRoomArea.collectAsStateWithLifecycle()
    val isHost by liveViewModel.isHost.collectAsStateWithLifecycle()
    val stageVerses by liveViewModel.stageVersesLatestFirst.collectAsStateWithLifecycle()
    val members by liveViewModel.members.collectAsStateWithLifecycle()
    val statusText by liveViewModel.statusText.collectAsStateWithLifecycle()
    val roomBusy by liveViewModel.roomBusy.collectAsStateWithLifecycle()
    val stageFontSp by liveViewModel.stageFontSp.collectAsStateWithLifecycle()
    val alertEnabled by liveViewModel.alertEnabled.collectAsStateWithLifecycle()

    val allSongs by mainViewModel.allSongs.collectAsStateWithLifecycle()
    val allReadings by mainViewModel.allReadings.collectAsStateWithLifecycle()
    val bibleBooks by mainViewModel.bibleBooks.collectAsStateWithLifecycle()

    var roomCodeInput by rememberSaveable { mutableStateOf("") }
    var createAreaInput by rememberSaveable { mutableStateOf("Nuagada") }
    var useGpsForCreate by rememberSaveable { mutableStateOf(false) }
    var manualVerseInput by rememberSaveable { mutableStateOf("") }
    var roomsFeedExpanded by rememberSaveable { mutableStateOf(true) }
    var showMembersSheet by remember { mutableStateOf(false) }
    var showBiblePicker by remember { mutableStateOf(false) }
    var showReadingPickerMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    var showFullscreenStage by remember { mutableStateOf(false) }
    var filterAreaMenu by remember { mutableStateOf(false) }
    var createAreaMenu by remember { mutableStateOf(false) }
    var radiusMenu by remember { mutableStateOf(false) }
    var pendingGpsAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val listState = rememberLazyListState()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = liveViewModel.captureDeviceLocation()
            if (loc != null) {
                mainViewModel.showMessage("GPS captured for nearby rooms filter")
            } else {
                mainViewModel.showMessage("GPS location unavailable — showing all areas")
            }
            pendingGpsAction?.invoke()
        } else {
            mainViewModel.showMessage("Location permission denied — filter by Area dropdown")
        }
        pendingGpsAction = null
    }

    fun requestGpsAndRun(action: () -> Unit = {}) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            val loc = liveViewModel.captureDeviceLocation()
            if (loc != null) {
                mainViewModel.showMessage("Nearby filter updated via GPS")
            } else {
                mainViewModel.showMessage("GPS location unavailable — showing all areas")
            }
            action()
        } else {
            pendingGpsAction = action
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val areaLabel = remember(selectedArea) {
        StaticChurchData.roomAreas.firstOrNull { it.first == selectedArea }?.second ?: "All Areas"
    }
    val displayActiveRoomArea = remember(activeRoomArea) {
        formatRoomArea(activeRoomArea)
    }
    val localLocationOptions = remember {
        StaticChurchData.roomAreas.filter { it.first != "ALL" }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact Header Bar
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Church Room",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    if (activeRoomCode == null) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (session != null) {
                    IconButton(
                        onClick = liveViewModel::logout,
                        modifier = Modifier.testTag("live_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Logout",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (roomBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1) Auth Gate if not logged in
            if (session == null) {
                item(key = "auth_gate", contentType = "auth_gate") {
                    LiveAuthSection(
                        authPanel = authPanel,
                        hostAuthMode = hostAuthMode,
                        hasRegistered = hasRegistered,
                        lastEmail = lastEmail,
                        savedGuestName = savedGuestName,
                        busy = authBusy,
                        authMessage = authMessage,
                        authIsSuccess = authIsSuccess,
                        onSelectTab = liveViewModel::setAuthPanel,
                        onSelectHostMode = liveViewModel::setHostAuthMode,
                        onContinueAsGuest = liveViewModel::continueAsGuest,
                        onLoginHost = liveViewModel::loginHost,
                        onRegisterHost = liveViewModel::registerHost
                    )
                }
            } else if (activeRoomCode == null) {
                val user = session!!
                // Compact signed-in profile strip (shown only before joining a room)
                item(key = "user_strip") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (user.isGuest) MaterialTheme.colorScheme.secondaryContainer
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = user.displayName.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (user.isGuest) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Column {
                                    Text(
                                        text = user.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (user.isGuest) "Member / Attendee" else "Host / Pastor • ${user.email}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            CategoryBadge(
                                text = if (user.isGuest) "GUEST" else "HOST",
                                containerColor = if (user.isGuest) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 2) Active Room Stage (Combined compact header + compact controls + verses focus)
            if (activeRoomCode != null) {
                val roomCode = activeRoomCode!!
                val currentUser = session
                item(key = "active_room_controls") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.25.dp, LiveEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(LiveEmerald)
                                    )
                                    Text(
                                        text = roomCode,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val profileAndRole = if (currentUser != null) {
                                    "${currentUser.displayName} (${if (isHost) "HOST" else "GUEST"})"
                                } else {
                                    if (isHost) "HOST" else "MEMBER"
                                }
                                Text(
                                    text = "$profileAndRole • $displayActiveRoomArea",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        shareTextViaWhatsApp(
                                            context,
                                            "Join Soura Reference Live Room!\nRoom Code: $roomCode\nLocation: $displayActiveRoomArea"
                                        )
                                    },
                                    modifier = Modifier.testTag("share_room_code_button")
                                ) {
                                    Icon(
                                        Icons.Outlined.Share,
                                        contentDescription = "Share room code",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { liveViewModel.toggleAlertEnabled() },
                                    modifier = Modifier.testTag("toggle_stage_alert_button")
                                ) {
                                    Icon(
                                        imageVector = if (alertEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                                        contentDescription = if (alertEnabled) "Mute verse alert" else "Enable verse alert",
                                        tint = if (alertEnabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = liveViewModel::leaveRoom,
                                    modifier = Modifier.testTag("leave_room_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.ExitToApp,
                                        contentDescription = "Leave room",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (isHost) {
                                    IconButton(
                                        onClick = { showDeleteConfirm = true },
                                        modifier = Modifier.testTag("remove_room_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteForever,
                                            contentDescription = "Remove room",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Host Speaker Controls
                if (isHost) {
                    item(key = "speaker_controls") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Single compact line text input
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 10.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (manualVerseInput.isEmpty()) {
                                                Text(
                                                    text = "Verse, Song No., ya announcement…",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            BasicTextField(
                                                value = manualVerseInput,
                                                onValueChange = { manualVerseInput = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 13.5.sp
                                                ),
                                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("manual_verse_input")
                                            )
                                        }
                                        if (manualVerseInput.isNotEmpty()) {
                                            IconButton(onClick = { manualVerseInput = "" }) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Clear verse input",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Tight Action Row: Push to Live + Bible
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            if (manualVerseInput.isNotBlank()) {
                                                liveViewModel.pushVerse(manualVerseInput, splitLines = false)
                                                manualVerseInput = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .testTag("push_verse_button")
                                    ) {
                                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Push to Live",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showBiblePicker = true },
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("open_bible_picker_button")
                                    ) {
                                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Bible",
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Compact Quick Sunday / Special Reading Picker
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { showReadingPickerMenu = true },
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .testTag("reading_picker_button")
                                    ) {
                                        Text(
                                            text = "Push Sunday / Special Reading",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    DropdownMenu(
                                        expanded = showReadingPickerMenu,
                                        onDismissRequest = { showReadingPickerMenu = false },
                                        modifier = Modifier.fillMaxWidth(0.88f)
                                    ) {
                                        allReadings.take(30).forEach { entry ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "${entry.date} • ${entry.no}" +
                                                            if (entry.occasion.isNotBlank()) " (${entry.occasion})" else "",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                onClick = {
                                                    showReadingPickerMenu = false
                                                    val text = entry.date + "\n\n" + entry.items.joinToString("\n\n") { i ->
                                                        listOf(i.ref, i.pr, i.h).filter { it.isNotBlank() }.joinToString("\n")
                                                    }
                                                    liveViewModel.pushVerse(text, splitLines = false)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Stage Verses Header with Joined Members chip/badge (Latest on TOP!)
                item(key = "stage_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Verses (${stageVerses.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showMembersSheet = true }
                                    .testTag("joined_members_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Groups,
                                        contentDescription = "Joined Members: ${members.size}",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${members.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { liveViewModel.adjustStageFont(-1.5f) },
                                modifier = Modifier.testTag("stage_font_decrease")
                            ) {
                                Icon(
                                    Icons.Rounded.TextDecrease,
                                    contentDescription = "Decrease stage font",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { liveViewModel.adjustStageFont(1.5f) },
                                modifier = Modifier.testTag("stage_font_increase")
                            ) {
                                Icon(
                                    Icons.Rounded.TextIncrease,
                                    contentDescription = "Increase stage font",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (stageVerses.isNotEmpty()) {
                                IconButton(
                                    onClick = { showFullscreenStage = true },
                                    modifier = Modifier.testTag("stage_fullscreen_button")
                                ) {
                                    Icon(
                                        Icons.Outlined.Fullscreen,
                                        contentDescription = "Fullscreen live verses",
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            if (isHost && stageVerses.isNotEmpty()) {
                                IconButton(
                                    onClick = { showClearAllConfirm = true },
                                    modifier = Modifier.testTag("stage_clear_all_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Clear all active verses",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (stageVerses.isEmpty()) {
                    item(key = "stage_empty", contentType = "empty_state") {
                        EmptyStateCard(
                            title = "Abhi koi verse push nahi hua hai",
                            subtitle = if (isHost) {
                                "Upar se verse, song number, ya Bible reading push karein."
                            } else {
                                "Speaker ke naye verse ka intezaar karein — live update apne aap aayega."
                            },
                            icon = Icons.Rounded.BroadcastOnPersonal
                        )
                    }
                } else {
                    val latestVerseId = stageVerses.firstOrNull()?.id
                    items(
                        items = stageVerses,
                        key = { it.id },
                        contentType = { "stage_verse" }
                    ) { verse ->
                        val isLatest = verse.id == latestVerseId
                        StageVerseCard(
                            verse = verse,
                            isLatest = isLatest,
                            isHost = isHost,
                            fontSp = stageFontSp,
                            allSongs = allSongs,
                            onCopy = {
                                copyToClipboard(context, "Live Verse", verse.text)
                                mainViewModel.showMessage("Verse copied")
                            },
                            onShare = { shareTextViaWhatsApp(context, verse.text) },
                            onRemove = { liveViewModel.removeStageVerse(verse.id) }
                        )
                    }
                }
            }

            // 3) Create / Join Room Panel (ONLY when NOT currently in a room)
            if (session != null && activeRoomCode == null) {
                item(key = "create_join_panel") {
                    val isHostAccount = !session!!.isGuest
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isHostAccount) "Create or Join Room" else "Join a Live Room",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedTextField(
                                value = roomCodeInput,
                                onValueChange = { roomCodeInput = it.uppercase().replace(Regex("[^A-Z0-9_-]"), "") },
                                label = { Text("Room Code") },
                                placeholder = { Text("e.g. NUAGADA12 or BERHAMPUR27") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_code_input")
                            )

                            if (isHostAccount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("create_room_area_selector")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(start = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Box(modifier = Modifier.weight(1f)) {
                                                    if (createAreaInput.isEmpty()) {
                                                        Text(
                                                            text = "Location (Nuagada)",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = createAreaInput,
                                                        onValueChange = { createAreaInput = it },
                                                        singleLine = true,
                                                        textStyle = TextStyle(
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Medium
                                                        ),
                                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("create_room_area_input")
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { createAreaMenu = true },
                                                    modifier = Modifier.testTag("create_room_area_dropdown_button")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.ArrowDropDown,
                                                        contentDescription = "Choose location",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = createAreaMenu,
                                            onDismissRequest = { createAreaMenu = false }
                                        ) {
                                            localLocationOptions.forEach { (_, label) ->
                                                val isSelected = createAreaInput.trim().equals(label, ignoreCase = true)
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = label,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    },
                                                    trailingIcon = if (isSelected) {
                                                        {
                                                            Icon(
                                                                Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    } else null,
                                                    onClick = {
                                                        createAreaInput = label
                                                        createAreaMenu = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            useGpsForCreate = !useGpsForCreate
                                            if (useGpsForCreate) requestGpsAndRun()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (useGpsForCreate) LiveEmerald else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("create_room_gps_toggle")
                                    ) {
                                        Icon(
                                            Icons.Rounded.MyLocation,
                                            contentDescription = "Attach GPS to room",
                                            tint = if (useGpsForCreate) LiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (useGpsForCreate) "GPS On" else "GPS")
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isHostAccount) {
                                    Button(
                                        onClick = {
                                            val chosenLocation = createAreaInput.trim().ifBlank { "Nuagada" }
                                            if (useGpsForCreate) {
                                                requestGpsAndRun {
                                                    liveViewModel.createRoom(roomCodeInput, chosenLocation, true)
                                                }
                                            } else {
                                                liveViewModel.createRoom(roomCodeInput, chosenLocation, false)
                                            }
                                        },
                                        enabled = !roomBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("create_room_button")
                                    ) {
                                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Create")
                                    }
                                }
                                Button(
                                    onClick = { liveViewModel.joinRoom(roomCodeInput) },
                                    enabled = !roomBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("join_room_button")
                                ) {
                                    Icon(Icons.Rounded.BroadcastOnPersonal, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Join")
                                }
                            }

                            // Recent Rooms Chips
                            if (recentRooms.isNotEmpty()) {
                                Text(
                                    text = "Recent Rooms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(recentRooms, key = { it }) { code ->
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable {
                                                        roomCodeInput = code
                                                        liveViewModel.joinRoom(code)
                                                    }
                                                    .padding(start = 12.dp, end = 4.dp)
                                            ) {
                                                Text(
                                                    text = code,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                IconButton(
                                                    onClick = { liveViewModel.removeRecentRoom(code) }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "Remove recent room $code",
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
                }
            }

            // 4) Active Church Rooms Auto-Feed (ONLY when NOT currently in a room)
            if (activeRoomCode == null) {
                item(key = "rooms_feed_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { roomsFeedExpanded = !roomsFeedExpanded }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(if (activeRooms.isNotEmpty()) LiveEmerald else MaterialTheme.colorScheme.outline)
                                    )
                                    Text(
                                        text = "Active Church Rooms (${activeRooms.size})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = liveViewModel::refreshActiveRoomsOnce,
                                        modifier = Modifier.testTag("refresh_rooms_feed_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh live rooms")
                                    }
                                    Icon(
                                        imageVector = if (roomsFeedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (roomsFeedExpanded) "Collapse rooms feed" else "Expand rooms feed"
                                    )
                                }
                            }

                            AnimatedVisibility(visible = roomsFeedExpanded) {
                                Column(
                                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    // Filter bar: Area + Radius + GPS
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1.2f)) {
                                            OutlinedButton(
                                                onClick = { filterAreaMenu = true },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("filter_area_dropdown")
                                            ) {
                                                Text(areaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                            }
                                            DropdownMenu(
                                                expanded = filterAreaMenu,
                                                onDismissRequest = { filterAreaMenu = false }
                                            ) {
                                                StaticChurchData.roomAreas.forEach { (key, label) ->
                                                    DropdownMenuItem(
                                                        text = { Text(label) },
                                                        onClick = {
                                                            liveViewModel.setSelectedArea(key)
                                                            filterAreaMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        Box(modifier = Modifier.weight(0.85f)) {
                                            OutlinedButton(
                                                onClick = { radiusMenu = true },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                            ) {
                                                Text(if (maxRadiusKm >= 999) "Any km" else "${maxRadiusKm}km", maxLines = 1)
                                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                            }
                                            DropdownMenu(
                                                expanded = radiusMenu,
                                                onDismissRequest = { radiusMenu = false }
                                            ) {
                                                listOf(9999 to "Any km", 10 to "10 km", 25 to "25 km", 50 to "50 km", 150 to "150 km").forEach { (km, label) ->
                                                    DropdownMenuItem(
                                                        text = { Text(label) },
                                                        onClick = {
                                                            liveViewModel.setMaxRadiusKm(km)
                                                            radiusMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = { requestGpsAndRun() },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (userLocation != null) LiveEmerald else MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("gps_filter_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.MyLocation,
                                                contentDescription = "Filter by GPS",
                                                tint = if (userLocation != null) LiveEmerald else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    if (activeRooms.isEmpty()) {
                                        Text(
                                            text = "Is area mein abhi koi live room active nahi hai.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 12.dp)
                                        )
                                    } else {
                                        activeRooms.forEach { room ->
                                            ActiveRoomFeedRow(
                                                room = room,
                                                distanceKm = liveViewModel.distanceFromUserKm(room),
                                                isCurrent = room.code == activeRoomCode,
                                                onJoin = {
                                                    roomCodeInput = room.code
                                                    if (session == null) {
                                                        mainViewModel.showMessage("Pehle Member ya Host login karein")
                                                    } else {
                                                        liveViewModel.joinRoom(room.code)
                                                    }
                                                }
                                            )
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

    if (showMembersSheet && activeRoomCode != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMembersSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Joined Members (${members.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Room $activeRoomCode • $displayActiveRoomArea",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (members.isEmpty()) {
                    Text(
                        text = "Abhi koi member listed nahi hai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    members.forEach { member ->
                        MemberRow(member)
                    }
                }
            }
        }
    }

    if (showBiblePicker) {
        BiblePickerDialog(
            books = bibleBooks,
            onDismiss = { showBiblePicker = false },
            onPush = { text, splitLines ->
                liveViewModel.pushVerse(text, splitLines)
            }
        )
    }

    if (showDeleteConfirm && activeRoomCode != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Room Remove Karein?") },
            text = { Text("Room \"${activeRoomCode}\" aur iske saare live verses permanently remove ho jayenge.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        liveViewModel.deleteActiveRoom()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Remove Room") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("Saare Verses Clear Karein?") },
            text = { Text("Active room mein dikh rahe saare verses clear ho jayenge.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllConfirm = false
                        liveViewModel.clearAllStageVerses()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showFullscreenStage && activeRoomCode != null) {
        FullscreenTextDialog(
            title = "LIVE • $activeRoomCode",
            subtitle = "${stageVerses.size} active verse(s) — Latest on top",
            onDismiss = { showFullscreenStage = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                stageVerses.forEachIndexed { idx, verse ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (idx == 0) {
                            if (MaterialTheme.colorScheme.background.luminance() < 0.5f) LiveEmeraldBgDark else LiveEmeraldBg
                        } else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (idx == 0) 2.dp else 1.dp,
                            if (idx == 0) LiveEmerald else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            if (idx == 0) {
                                CategoryBadge(text = "LATEST", containerColor = LiveEmerald)
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = verse.text,
                                fontFamily = if (verse.text.any { it in '\u0B00'..'\u0B7F' }) NotoSansOriya else LoraDisplay,
                                fontSize = (stageFontSp + 4f).coerceAtMost(32f).sp,
                                lineHeight = ((stageFontSp + 4f).coerceAtMost(32f) * 1.48f).sp,
                                fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveRoomFeedRow(
    room: LiveRoom,
    distanceKm: Int?,
    isCurrent: Boolean,
    onJoin: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (isCurrent) LiveEmerald else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feed_room_${room.code}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.code,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CategoryBadge(
                        text = formatRoomArea(room.area),
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = buildString {
                        append("Host: ${room.host} • ${room.memberCount} joined")
                        if (distanceKm != null) append(" • ${distanceKm} km")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!room.latestVerse.isNullOrBlank()) {
                    Text(
                        text = room.latestVerse.lineSequence().firstOrNull().orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onJoin,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCurrent) LiveEmerald else MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isCurrent) "Joined" else "Join")
            }
        }
    }
}

@Composable
private fun StageVerseCard(
    verse: StageVerse,
    isLatest: Boolean,
    isHost: Boolean,
    fontSp: Float,
    allSongs: List<SongItem>,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRemove: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val matchedSong = remember(verse.text, allSongs) {
        val t = verse.text.trim().lowercase()
        allSongs.firstOrNull { it.title.lowercase() == t }
            ?: SONG_REF_REGEX.find(t)?.let { m ->
                val num = m.groupValues[1]
                allSongs.firstOrNull { it.title.lowercase().contains(num) }
            }
    }
    var showMatchedLyrics by remember { mutableStateOf(false) }

    val cardBg = if (isLatest) {
        if (isDark) LiveEmeraldBgDark else LiveEmeraldBg
    } else MaterialTheme.colorScheme.surface

    val containsOriya = remember(verse.text) {
        verse.text.any { it in '\u0B00'..'\u0B7F' }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(
            if (isLatest) 2.dp else 1.dp,
            if (isLatest) LiveEmerald else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stage_verse_${verse.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLatest) {
                    CategoryBadge(text = "LATEST", containerColor = LiveEmerald)
                } else {
                    Text(
                        text = "Earlier Verse",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopy) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = "Copy verse",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            Icons.Outlined.Share,
                            contentDescription = "Share verse",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (isHost) {
                        IconButton(onClick = onRemove) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove verse",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = verse.text,
                fontFamily = if (containsOriya) NotoSansOriya else LoraDisplay,
                fontSize = fontSp.sp,
                lineHeight = (fontSp * 1.48f).sp,
                fontWeight = if (isLatest) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Expandable local lyrics if speaker pushed a Song title/number
            if (matchedSong != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showMatchedLyrics = !showMatchedLyrics },
                    modifier = Modifier.testTag("toggle_matched_song_${verse.id}")
                ) {
                    Text(
                        if (showMatchedLyrics) "Hide ${matchedSong.title} Lyrics"
                        else "Open ${matchedSong.title} Lyrics (Offline)"
                    )
                }
                AnimatedVisibility(visible = showMatchedLyrics) {
                    Text(
                        text = matchedSong.lyrics,
                        fontFamily = LoraDisplay,
                        fontSize = (fontSp - 1f).coerceAtLeast(13f).sp,
                        lineHeight = (fontSp * 1.45f).sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberRow(member: LiveMember) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = member.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (member.role.equals("speaker", ignoreCase = true)) {
            CategoryBadge(text = "HOST", containerColor = MaterialTheme.colorScheme.primary)
        } else {
            Text(
                text = "Member",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val SONG_REF_REGEX = Regex("^(?:song|sanenken)\\s+(\\d+)")

private fun formatRoomArea(area: String): String {
    val clean = area.trim()
    if (clean.isEmpty()) return "Nuagada"
    return StaticChurchData.roomAreas.firstOrNull { it.first.equals(clean, ignoreCase = true) }?.second
        ?: clean.replaceFirstChar { it.uppercase() }
}
