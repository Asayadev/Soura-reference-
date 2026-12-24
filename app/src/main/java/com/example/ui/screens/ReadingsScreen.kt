package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.BroadcastOnPersonal
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ReadingEntry
import com.example.data.model.ReadingItem
import com.example.data.model.StaticChurchData
import com.example.ui.components.CategoryBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FullscreenTextDialog
import com.example.ui.components.highlightedAnnotatedString
import com.example.ui.components.shareTextViaWhatsApp
import com.example.ui.theme.LoraDisplay
import com.example.ui.theme.NotoSansOriya
import com.example.ui.theme.RoyongBColor
import com.example.ui.theme.RoyongPColor
import com.example.ui.theme.RoyongTColor
import com.example.ui.theme.SpecialAmber
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun ReadingsScreen(
    viewModel: MainViewModel,
    isLiveHost: Boolean,
    onPushLive: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val readings by viewModel.filteredReadings.collectAsStateWithLifecycle()
    val query by viewModel.readingSearchQuery.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val selectedRoyong by viewModel.selectedRoyong.collectAsStateWithLifecycle()
    val specialOnly by viewModel.specialOnly.collectAsStateWithLifecycle()
    val allExpanded by viewModel.allReadingsExpanded.collectAsStateWithLifecycle()
    val showNextSunday by viewModel.showNextSundayCard.collectAsStateWithLifecycle()
    val nextSunday by viewModel.nextSundayReading.collectAsStateWithLifecycle()

    var expandedIds by remember { mutableStateOf(setOf<Int>()) }
    var fullscreenEntry by remember { mutableStateOf<ReadingEntry?>(null) }
    var jumpMenuOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Danardi Ol 2027",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "Soura Baptist Christian Mandali",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { jumpMenuOpen = true },
                            modifier = Modifier.testTag("reading_date_jump_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DateRange,
                                contentDescription = "Jump to date",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        DropdownMenu(
                            expanded = jumpMenuOpen,
                            onDismissRequest = { jumpMenuOpen = false }
                        ) {
                            readings.forEachIndexed { idx, entry ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${entry.date} — ${entry.no}" +
                                                if (entry.occasion.isNotBlank()) " (${entry.occasion})" else "",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        jumpMenuOpen = false
                                        expandedIds = expandedIds + entry.id
                                        scope.launch {
                                            listState.animateScrollToItem(idx)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::setReadingSearchQuery,
                    placeholder = {
                        Text("Search date, scripture, or theme…", style = MaterialTheme.typography.bodyMedium)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setReadingSearchQuery("") },
                                modifier = Modifier.testTag("clear_reading_search")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reading_search_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = showNextSunday,
                        onClick = { viewModel.toggleNextSundayCard() },
                        label = { Text("Next Sunday") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                            labelColor = MaterialTheme.colorScheme.onPrimary,
                            iconColor = MaterialTheme.colorScheme.tertiary,
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        border = null,
                        modifier = Modifier.testTag("next_sunday_chip")
                    )
                    FilterChip(
                        selected = specialOnly,
                        onClick = { viewModel.toggleSpecialOnly() },
                        label = { Text("Special Days") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                            labelColor = MaterialTheme.colorScheme.onPrimary,
                            iconColor = MaterialTheme.colorScheme.tertiary,
                            selectedContainerColor = SpecialAmber,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        border = null,
                        modifier = Modifier.testTag("special_days_chip")
                    )
                }
            }
        }

        // Month Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(StaticChurchData.months) { (mCode, mLabel) ->
                FilterChip(
                    selected = selectedMonth == mCode,
                    onClick = { viewModel.setSelectedMonth(mCode) },
                    label = { Text(mLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("month_chip_$mCode")
                )
            }
        }

        // Royong Filter Chips (P / B / T)
        val primaryColor = MaterialTheme.colorScheme.primary
        val royongs = remember(primaryColor) {
            listOf(
                Triple("all", "All (P+B+T)", primaryColor),
                Triple("P.", "P — Pasijanji", RoyongPColor),
                Triple("B.", "B — Buhanganji", RoyongBColor),
                Triple("T.", "T — Tonananji", RoyongTColor)
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(royongs) { (key, label, activeColor) ->
                FilterChip(
                    selected = selectedRoyong == key,
                    onClick = { viewModel.setSelectedRoyong(key) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = activeColor,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("royong_chip_$key")
                )
            }
        }

        // Status row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Total: ${readings.size} reading(s)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = viewModel::toggleAllReadingsExpanded,
                modifier = Modifier.testTag("expand_all_readings_button")
            ) {
                Text(if (allExpanded) "Collapse All" else "Expand All")
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Next Sunday spotlight card
            if (showNextSunday && nextSunday != null) {
                val entry = nextSunday!!
                item(key = "next_sunday_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Next Sunday • ${entry.date}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                IconButton(onClick = viewModel::hideNextSundayCard) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Hide next Sunday card",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            entry.items.forEach { it ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${if (it.type != "-") it.type + " " else ""}${it.ref}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = it.pr,
                                    fontFamily = NotoSansOriya,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = it.h,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { shareTextViaWhatsApp(context, formatReadingShareText(entry)) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share on WhatsApp")
                            }
                        }
                    }
                }
            }

            if (readings.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Koi matching reading nahi mili",
                        subtitle = "Search ya month filter clear karke dobara dekhein.",
                        icon = Icons.Rounded.MenuBook
                    )
                }
            } else {
                val autoOpen = query.isNotBlank() || allExpanded || selectedRoyong != "all" || readings.size <= 3
                items(readings, key = { it.id }) { entry ->
                    val visibleItems = if (selectedRoyong == "all") entry.items else entry.items.filter { it.type == selectedRoyong }
                    val isOpen = autoOpen || entry.id in expandedIds
                    ReadingCard(
                        entry = entry,
                        visibleItems = visibleItems,
                        query = query,
                        expanded = isOpen,
                        isLiveHost = isLiveHost,
                        onToggleExpand = {
                            expandedIds = if (entry.id in expandedIds) expandedIds - entry.id else expandedIds + entry.id
                        },
                        onShare = { shareTextViaWhatsApp(context, formatReadingShareText(entry)) },
                        onFullscreen = { fullscreenEntry = entry },
                        onPushLive = {
                            onPushLive(formatReadingLiveText(entry))
                            viewModel.showMessage("Pushed ${entry.date} reading to Live Room")
                        }
                    )
                }
            }
        }
    }

    fullscreenEntry?.let { entry ->
        FullscreenTextDialog(
            title = "${entry.date} — ${entry.no}",
            subtitle = entry.occasion.ifBlank { "Danardi Ol 2027" },
            onDismiss = { fullscreenEntry = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                entry.items.forEach { item ->
                    ReadingSubBox(item = item, query = query, large = true)
                }
            }
        }
    }
}

@Composable
private fun ReadingCard(
    entry: ReadingEntry,
    visibleItems: List<ReadingItem>,
    query: String,
    expanded: Boolean,
    isLiveHost: Boolean,
    onToggleExpand: () -> Unit,
    onShare: () -> Unit,
    onFullscreen: () -> Unit,
    onPushLive: () -> Unit
) {
    val accent = when {
        entry.isSpecial -> SpecialAmber
        entry.id % 3 == 0 -> RoyongTColor
        entry.id % 2 == 0 -> RoyongBColor
        else -> RoyongPColor
    }
    val previewRefs = remember(visibleItems) {
        visibleItems.joinToString(" • ") {
            (if (it.type != "-") "[${it.type.removeSuffix(".")}] " else "") + it.ref
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reading_card_${entry.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(74.dp)
                        .background(accent)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryBadge(text = entry.no, containerColor = accent)
                        Text(
                            text = highlightedAnnotatedString(entry.date, query),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (entry.occasion.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        CategoryBadge(
                            text = entry.occasion,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = highlightedAnnotatedString(previewRefs, query),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse reading" else "Expand reading",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleItems.forEach { item ->
                        ReadingSubBox(item = item, query = query, large = false)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLiveHost) {
                            IconButton(
                                onClick = onPushLive,
                                modifier = Modifier.testTag("push_reading_live_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BroadcastOnPersonal,
                                    contentDescription = "Push reading to Live Room",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        IconButton(onClick = onShare) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share reading via WhatsApp",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = onFullscreen) {
                            Icon(
                                imageVector = Icons.Outlined.Fullscreen,
                                contentDescription = "Open fullscreen reading",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingSubBox(
    item: ReadingItem,
    query: String,
    large: Boolean
) {
    val badgeColor = when (item.type) {
        "P." -> RoyongPColor
        "B." -> RoyongBColor
        "T." -> RoyongTColor
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.type != "-") {
                        CategoryBadge(text = item.type, containerColor = badgeColor)
                    }
                    Text(
                        text = highlightedAnnotatedString(item.ref, query),
                        fontFamily = LoraDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (large) 19.sp else 15.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = highlightedAnnotatedString(item.rb, query),
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyongPColor
                )
            }
            val fullName = StaticChurchData.royongNames[item.type]
            if (fullName != null) {
                Text(
                    text = fullName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = highlightedAnnotatedString("H- ${item.h}", query),
                fontWeight = FontWeight.SemiBold,
                fontSize = if (large) 17.sp else 14.5.sp,
                lineHeight = if (large) 25.sp else 21.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = highlightedAnnotatedString("ପ୍ର- ${item.pr}", query),
                fontFamily = NotoSansOriya,
                fontSize = if (large) 18.sp else 15.sp,
                lineHeight = if (large) 26.sp else 22.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
            )
            Text(
                text = highlightedAnnotatedString("Theme- ${item.theme}", query),
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (large) 15.5.sp else 13.5.sp,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

private fun formatReadingShareText(entry: ReadingEntry): String {
    val header = "${entry.date} ${entry.occasion.ifBlank { entry.no }}"
    val body = entry.items.joinToString("\n\n") { i ->
        val prefix = if (i.type == "-") "" else "${i.type} "
        "$prefix${i.ref}\n${i.pr}\n${i.h}"
    }
    return "$header\n\n$body"
}

private fun formatReadingLiveText(entry: ReadingEntry): String {
    return entry.date + "\n\n" + entry.items.joinToString("\n\n") { i ->
        listOf(i.ref, i.pr, i.h).filter { it.isNotBlank() }.joinToString("\n")
    }
}
