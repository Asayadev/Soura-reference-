package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.OwnerProfile
import com.example.data.model.SongSource
import com.example.data.model.SyncState
import com.example.data.model.ThemeMode
import com.example.ui.theme.FavoriteRose
import com.example.ui.theme.LiveEmerald
import com.example.ui.viewmodel.MainViewModel

@Composable
fun MoreScreen(
    viewModel: MainViewModel,
    onOpenFavorites: () -> Unit,
    onOpenSheetsSyncDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val ownerProfile by viewModel.ownerProfile.collectAsStateWithLifecycle()
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val sheetsUrl by viewModel.sheetsUrl.collectAsStateWithLifecycle()
    val lastSyncText by viewModel.lastSyncText.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    val favCount = remember(allSongs) { allSongs.count { it.isFavorite } }
    val sheetsCount = remember(allSongs) { allSongs.count { it.source == SongSource.SHEETS.value } }
    val cloudCount = remember(allSongs) { allSongs.count { it.source == SongSource.FIREBASE.value } }

    var ahiman by rememberSaveable { mutableStateOf(ownerProfile.ahiman) }
    var ranukkun by rememberSaveable { mutableStateOf(ownerProfile.ranukkun) }
    var pallin by rememberSaveable { mutableStateOf(ownerProfile.pallin) }
    var urlInput by rememberSaveable { mutableStateOf(sheetsUrl) }

    var showNotesDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(ownerProfile) {
        if (ahiman.isBlank() && ownerProfile.ahiman.isNotBlank()) ahiman = ownerProfile.ahiman
        if (ranukkun.isBlank() && ownerProfile.ranukkun.isNotBlank()) ranukkun = ownerProfile.ranukkun
        if (pallin.isBlank() && ownerProfile.pallin.isNotBlank()) pallin = ownerProfile.pallin
    }
    LaunchedEffect(sheetsUrl) {
        if (urlInput.isBlank() && sheetsUrl.isNotBlank()) urlInput = sheetsUrl
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Hero Banner Card
        item(key = "hero_banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sanctuary_banner),
                    contentDescription = "Soura Reference sanctuary banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Soura Reference",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Adiaran A Danardi Ol 2027 • ${allSongs.size} Offline Songs",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Theme Mode Switcher
        item(key = "theme_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Appearance Theme",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                            Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode),
                            Triple(ThemeMode.SYSTEM, "System", Icons.Rounded.BrightnessAuto)
                        ).forEach { (mode, label, icon) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(label) },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions (Favorites & Notes)
        item(key = "quick_actions") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MoreMenuRow(
                        icon = Icons.Rounded.Favorite,
                        iconTint = FavoriteRose,
                        title = "Favorite Songs",
                        subtitle = "$favCount saved favorite(s)",
                        onClick = onOpenFavorites,
                        testTag = "more_favorites_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MoreMenuRow(
                        icon = Icons.Rounded.NoteAlt,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        title = "My Offline Notes",
                        subtitle = "${notes.size} note(s) stored on device",
                        onClick = { showNotesDialog = true },
                        testTag = "more_notes_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MoreMenuRow(
                        icon = Icons.Rounded.TableView,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        title = "Google Sheets Sync Dialog",
                        subtitle = if (sheetsCount > 0) "$sheetsCount synced from Sheets" else "Import songs from Google Sheets URL",
                        onClick = onOpenSheetsSyncDialog,
                        testTag = "more_sheets_dialog_row"
                    )
                }
            }
        }

        // Google Sheets & Firebase Cloud Sync Panel
        item(key = "sync_panel") {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column {
                            Text(
                                text = "Songs Sync (Offline Room DB)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Bundled + $cloudCount Cloud + $sheetsCount Google Sheets",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Google Sheets URL or Sheet ID") },
                        placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("more_sheets_url_input")
                    )

                    if (lastSyncText.isNotBlank()) {
                        Text(
                            text = "Last sync: $lastSyncText",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald
                        )
                    }

                    if (syncState !is SyncState.Idle) {
                        val (msg, color) = when (syncState) {
                            is SyncState.Syncing -> (syncState as SyncState.Syncing).message to MaterialTheme.colorScheme.primary
                            is SyncState.Success -> (syncState as SyncState.Success).message to LiveEmerald
                            is SyncState.Error -> (syncState as SyncState.Error).message to MaterialTheme.colorScheme.error
                            SyncState.Idle -> "" to Color.Unspecified
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (syncState is SyncState.Syncing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            }
                            Text(text = msg, style = MaterialTheme.typography.bodySmall, color = color)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.syncGoogleSheetsSongs(urlInput.trim()) },
                            enabled = syncState !is SyncState.Syncing && urlInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("more_sync_sheets_button")
                        ) {
                            Text("Sync Sheets")
                        }
                        OutlinedButton(
                            onClick = { viewModel.syncFirebaseSongs(silent = false) },
                            enabled = syncState !is SyncState.Syncing,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("more_sync_cloud_button")
                        ) {
                            Text("Cloud Sync")
                        }
                    }

                    if (sheetsCount > 0) {
                        TextButton(
                            onClick = viewModel::clearSyncedSheetsSongs,
                            modifier = Modifier.testTag("clear_sheets_songs_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(4.dp))
                            Text("Clear Google Sheets Songs ($sheetsCount)", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Owner Cover Profile
        item(key = "owner_profile") {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Owner Profile (Cover)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedTextField(
                        value = ahiman,
                        onValueChange = { ahiman = it },
                        label = { Text("Ahiman (Name)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ranukkun,
                        onValueChange = { ranukkun = it },
                        label = { Text("Ranukkun (Area / Circle)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pallin,
                        onValueChange = { pallin = it },
                        label = { Text("Pallin (Village / Church)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.saveOwnerProfile(OwnerProfile(ahiman.trim(), ranukkun.trim(), pallin.trim()))
                            viewModel.showMessage("Owner profile saved")
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_owner_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Profile")
                    }
                }
            }
        }

        // Community & About Links
        item(key = "about_links") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MoreMenuRow(
                        icon = Icons.Rounded.PlayCircle,
                        iconTint = Color(0xFFDC2626),
                        title = "YouTube Channel",
                        subtitle = "Soura Tech (@souratech5767)",
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://youtube.com/@souratech5767?si=HngKDWnfp7lVpvzw")
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        testTag = "more_youtube_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MoreMenuRow(
                        icon = Icons.Rounded.Chat,
                        iconTint = LiveEmerald,
                        title = "WhatsApp Support",
                        subtitle = "Contact Asayadev Gamango (+91 7847853652)",
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/917847853652"))
                            runCatching { context.startActivity(intent) }
                        },
                        testTag = "more_whatsapp_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MoreMenuRow(
                        icon = Icons.Rounded.Info,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = "About Soura Reference",
                        subtitle = "Soura Baptist Christian Mandali Sammilani",
                        onClick = { showAboutDialog = true },
                        testTag = "more_about_row"
                    )
                }
            }
        }
    }

    if (showNotesDialog) {
        NotesDialog(
            notes = notes,
            onSaveNote = viewModel::saveNote,
            onDeleteNote = viewModel::deleteNote,
            onDismiss = { showNotesDialog = false }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Soura Reference") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Adiaran A Danardi Ol (Jan – Dec 2027) & Saura Kaninkinan",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Soura Baptist Christian Mandali Sammilani, Serango, Gajapati, Odisha.")
                    Text("Regd No.: 8445/798")
                    Spacer(Modifier.height(4.dp))
                    Text("Developer: Asayadev Gamango", fontWeight = FontWeight.Medium)
                    Text("Ranaku: Muri • Palli: Luhangar")
                    Text("Phone / WhatsApp: 7847853652")
                    Spacer(Modifier.height(4.dp))
                    Text("Gen Secy: 6815295501")
                    Text("Timolmar: 8895019957")
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
