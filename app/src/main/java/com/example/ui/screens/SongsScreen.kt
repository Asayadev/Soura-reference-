package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.BroadcastOnPersonal
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SongItem
import com.example.data.model.SongSource
import com.example.data.model.SyncState
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FullscreenTextDialog
import com.example.ui.components.copyToClipboard
import com.example.ui.components.highlightedAnnotatedString
import com.example.ui.components.shareTextViaWhatsApp
import com.example.ui.theme.FavoriteRose
import com.example.ui.theme.LoraDisplay
import com.example.ui.theme.RoyongBColor
import com.example.ui.theme.RoyongTColor
import com.example.ui.theme.SpecialAmber
import com.example.ui.viewmodel.MainViewModel

@Composable
fun SongsScreen(
    viewModel: MainViewModel,
    isLiveHost: Boolean,
    onPushLive: (String) -> Unit,
    onOpenFirebaseSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val categorySongs by viewModel.categoryFilteredSongs.collectAsStateWithLifecycle()
    val filteredSongs by viewModel.filteredSongs.collectAsStateWithLifecycle()
    val query by viewModel.songSearchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.songCategory.collectAsStateWithLifecycle()
    val selectedAlpha by viewModel.songAlpha.collectAsStateWithLifecycle()
    val fontSizeSp by viewModel.songFontSp.collectAsStateWithLifecycle()
    val isTextBold by viewModel.isTextBold.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    var expandedIds by remember { mutableStateOf(setOf<Int>()) }
    var fullscreenSong by remember { mutableStateOf<SongItem?>(null) }
    val listState = rememberLazyListState()

    val letterCounts = remember(categorySongs) {
        categorySongs.groupingBy { it.firstLetter }.eachCount()
    }
    val newCount = remember(allSongs) { allSongs.count { it.isNew } }
    val favCount = remember(allSongs) { allSongs.count { it.isFavorite } }
    val cats = remember(allSongs.size, newCount, favCount) {
        listOf(
            "all" to "All (${allSongs.size})",
            "new" to "New ($newCount)",
            "Songs" to "Songs",
            "Sanenken" to "Sanenken",
            "Special" to "Special",
            "fav" to "Favorites ($favCount)"
        )
    }
    val letters = remember { listOf("all") + ('A'..'Z').map { it.toString() } }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact Fixed Header + 38dp Search
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Saura Kaninkinan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "• ${allSongs.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(30.dp)
                                .clickable(onClick = onOpenFirebaseSync)
                                .testTag("songs_sync_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudSync,
                                    contentDescription = "Sync songs from Firebase",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isTextBold) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(30.dp)
                                .clickable(onClick = viewModel::toggleTextBold)
                                .testTag("song_bold_toggle")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "B",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isTextBold) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(30.dp)
                                .clickable { viewModel.adjustSongFont(-1.5f) }
                                .testTag("song_font_decrease")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.TextDecrease,
                                    contentDescription = "Decrease lyrics font size",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(30.dp)
                                .clickable { viewModel.adjustSongFont(1.5f) }
                                .testTag("song_font_increase")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.TextIncrease,
                                    contentDescription = "Increase lyrics font size",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                // Slim 38dp Search Bar
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search song no, title, or lyrics…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = viewModel::setSongSearchQuery,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.5.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("song_search_input")
                            )
                        }
                        if (query.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable { viewModel.setSongSearchQuery("") }
                                    .testTag("clear_song_search"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (syncState is SyncState.Syncing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Compact Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(
                items = cats,
                key = { it.first },
                contentType = { "song_cat_chip" }
            ) { (key, label) ->
                val selected = selectedCategory == key
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .height(28.dp)
                        .clickable { viewModel.setSongCategory(key) }
                        .testTag("song_cat_$key")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp)
                    ) {
                        if (key == "fav") {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else FavoriteRose
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Compact A–Z First-Letter Filter Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .testTag("song_alpha_bar")
        ) {
            items(
                items = letters,
                key = { it },
                contentType = { "song_alpha_chip" }
            ) { ch ->
                val isSelected = selectedAlpha == ch
                val count = if (ch == "all") categorySongs.size else (letterCounts[ch] ?: 0)
                val enabled = ch == "all" || count > 0
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.secondary
                        enabled -> MaterialTheme.colorScheme.surface
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .height(27.dp)
                        .clickable(enabled = enabled) { viewModel.setSongAlpha(ch) }
                        .testTag("alpha_chip_$ch")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = if (ch == "all") 9.dp else 8.dp)
                    ) {
                        Text(
                            text = if (ch == "all") "All" else ch,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onSecondary
                                enabled -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Compact Result Status Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val letterNote = if (selectedAlpha != "all" && query.toIntOrNull() == null) " • \"$selectedAlpha\"" else ""
            Text(
                text = "Showing ${filteredSongs.size} song(s)$letterNote",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${fontSizeSp.toInt()} sp",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Songs List
        if (filteredSongs.isEmpty()) {
            EmptyStateCard(
                title = "Koi matching song nahi mila",
                subtitle = if (selectedCategory == "fav") {
                    "Songs tab mein kisi bhi song par heart icon dabakar favorite banayein."
                } else {
                    "Search clear karke ya doosra letter choose karke dekhein."
                },
                icon = Icons.Rounded.MusicNote
            )
        } else {
            val autoExpand = query.isNotBlank() && filteredSongs.size <= 6
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = filteredSongs,
                    key = { it.id },
                    contentType = { "song_card" }
                ) { song ->
                    val isOpen = autoExpand || song.id in expandedIds
                    SongCard(
                        song = song,
                        query = query,
                        expanded = isOpen,
                        fontSizeSp = fontSizeSp,
                        isBold = isTextBold,
                        isLiveHost = isLiveHost,
                        onToggleExpand = {
                            expandedIds = if (song.id in expandedIds) expandedIds - song.id else expandedIds + song.id
                        },
                        onToggleFav = { viewModel.toggleFavorite(song) },
                        onCopy = {
                            copyToClipboard(context, song.title, "${song.title}\n\n${song.lyrics}")
                            viewModel.showMessage("${song.title} copied")
                        },
                        onShare = {
                            shareTextViaWhatsApp(context, "${song.title}\n\n${song.lyrics}")
                        },
                        onFullscreen = { fullscreenSong = song },
                        onPushLive = {
                            onPushLive(song.title)
                            viewModel.showMessage("Pushed ${song.title} to Live Room")
                        }
                    )
                }
            }
        }
    }

    fullscreenSong?.let { song ->
        FullscreenTextDialog(
            title = song.title,
            subtitle = song.category,
            onDismiss = { fullscreenSong = null },
            headerActions = {
                FullscreenHeaderToolPill(
                    label = "B",
                    active = isTextBold,
                    boldLabel = true,
                    onClick = viewModel::toggleTextBold,
                    testTag = "fullscreen_song_bold_toggle"
                )
                FullscreenHeaderToolPill(
                    label = "A-",
                    active = false,
                    boldLabel = false,
                    onClick = { viewModel.adjustSongFont(-1.5f) },
                    testTag = "fullscreen_song_font_decrease"
                )
                FullscreenHeaderToolPill(
                    label = "A+",
                    active = false,
                    boldLabel = false,
                    onClick = { viewModel.adjustSongFont(1.5f) },
                    testTag = "fullscreen_song_font_increase"
                )
            }
        ) {
            LyricsStanzas(
                lyrics = song.lyrics,
                query = query,
                fontSizeSp = (fontSizeSp + 3f).coerceAtMost(28f),
                isBold = isTextBold,
                accentColor = songAccentColor(song.category)
            )
        }
    }
}

@Composable
fun SongCard(
    song: SongItem,
    query: String,
    expanded: Boolean,
    fontSizeSp: Float,
    isBold: Boolean = false,
    isLiveHost: Boolean,
    onToggleExpand: () -> Unit,
    onToggleFav: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onFullscreen: () -> Unit,
    onPushLive: () -> Unit
) {
    val accent = songAccentColor(song.category)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("song_card_${song.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(start = 0.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(68.dp)
                        .background(accent)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryBadge(text = song.title, containerColor = accent)
                        if (song.source == SongSource.SHEETS.value) {
                            CategoryBadge(
                                text = "Sheet",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        } else if (song.source == SongSource.FIREBASE.value) {
                            CategoryBadge(
                                text = "Cloud",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = highlightedAnnotatedString(song.firstLine, query),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFav) {
                    Icon(
                        imageVector = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (song.isFavorite) "Remove favorite" else "Add favorite",
                        tint = if (song.isFavorite) FavoriteRose else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse song" else "Expand song",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    LyricsStanzas(
                        lyrics = song.lyrics,
                        query = query,
                        fontSizeSp = fontSizeSp,
                        isBold = isBold,
                        accentColor = accent
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLiveHost) {
                            IconButton(
                                onClick = onPushLive,
                                modifier = Modifier.testTag("push_song_live_${song.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BroadcastOnPersonal,
                                    contentDescription = "Push song to Live Room",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy lyrics",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onShare) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share via WhatsApp",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = onFullscreen) {
                            Icon(
                                imageVector = Icons.Outlined.Fullscreen,
                                contentDescription = "Open fullscreen lyrics",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

private val STANZA_SPLIT_REGEX = Regex("\\n\\s*\\n")
private val STANZA_NUMBER_REGEX = Regex("^(\\d+\\.)\\s+(.*)$")

private data class ParsedLyricLine(
    val numberPrefix: String?,
    val body: String
)

@Composable
fun LyricsStanzas(
    lyrics: String,
    query: String,
    fontSizeSp: Float,
    accentColor: Color,
    isBold: Boolean = false
) {
    val stanzas = remember(lyrics) {
        lyrics.split(STANZA_SPLIT_REGEX).mapNotNull { stanza ->
            val lines = stanza.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { line ->
                    val match = STANZA_NUMBER_REGEX.find(line)
                    if (match != null) {
                        ParsedLyricLine(match.groupValues[1], match.groupValues[2])
                    } else {
                        ParsedLyricLine(null, line)
                    }
                }
            lines.takeIf { it.isNotEmpty() }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        stanzas.forEach { lines ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    lines.forEach { line ->
                        if (line.numberPrefix != null) {
                            Row {
                                Text(
                                    text = line.numberPrefix + " ",
                                    fontFamily = LoraDisplay,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.52f).sp,
                                    color = accentColor
                                )
                                Text(
                                    text = highlightedAnnotatedString(line.body, query),
                                    fontFamily = LoraDisplay,
                                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.52f).sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Text(
                                text = highlightedAnnotatedString(line.body, query),
                                fontFamily = LoraDisplay,
                                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.52f).sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun songAccentColor(cat: String): Color = when {
    cat.equals("Sanenken", ignoreCase = true) -> RoyongBColor
    cat.equals("Special", ignoreCase = true) -> SpecialAmber
    else -> RoyongTColor
}
