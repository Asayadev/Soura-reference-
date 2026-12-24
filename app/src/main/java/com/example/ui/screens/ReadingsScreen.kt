package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BroadcastOnPersonal
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
    var monthMenuOpen by remember { mutableStateOf(false) }
    var headerVisible by remember { mutableStateOf(true) }
    val selectedMonthLabel = remember(selectedMonth) {
        StaticChurchData.months.firstOrNull { it.first == selectedMonth }?.second ?: "All 2027"
    }

    val isAtTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 16
        }
    }

    // Re-sync expandedIds when filters change so single cards & Expand/Collapse All ALWAYS respond properly
    LaunchedEffect(query, selectedMonth, selectedRoyong, specialOnly, readings.isEmpty()) {
        expandedIds = when {
            readings.isEmpty() -> emptySet()
            query.isNotBlank() || selectedRoyong != "all" || allExpanded || readings.size <= 3 ->
                readings.map { it.id }.toSet()
            else -> emptySet()
        }
    }

    val areAllVisibleExpanded by remember(readings, expandedIds) {
        derivedStateOf { readings.isNotEmpty() && readings.all { it.id in expandedIds } }
    }

    LaunchedEffect(isAtTop) {
        if (isAtTop) headerVisible = true
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -14f && !isAtTop) {
                    headerVisible = false
                } else if (available.y > 14f) {
                    headerVisible = true
                }
                return Offset.Zero
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val royongs = remember(primaryColor) {
        listOf(
            Triple("all", "All (P+B+T)", primaryColor),
            Triple("P.", "P — Pasijanji", RoyongPColor),
            Triple("B.", "B — Buhanganji", RoyongBColor),
            Triple("T.", "T — Tonananji", RoyongTColor)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {
        // Collapsible Compact Header + Filter Strip
        AnimatedVisibility(
            visible = headerVisible,
            enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(160)),
            exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(140))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Compact Top Header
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Danardi Ol 2027",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "• SBCM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f),
                                    maxLines = 1
                                )
                            }
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clickable { jumpMenuOpen = true }
                                        .testTag("reading_date_jump_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DateRange,
                                            contentDescription = "Jump to date",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Jump",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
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

                        // Slim 40dp Search Bar
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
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
                                            text = "Search date, scripture, or theme…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = query,
                                        onValueChange = viewModel::setReadingSearchQuery,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.5.sp
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("reading_search_input")
                                    )
                                }
                                if (query.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clickable { viewModel.setReadingSearchQuery("") }
                                            .testTag("clear_reading_search"),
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

                        // Compact Quick Action Pills: Next Sunday, Special Days & Year/Month Dropdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactActionPill(
                                label = "Next Sunday",
                                icon = Icons.Rounded.Today,
                                selected = showNextSunday,
                                selectedBg = MaterialTheme.colorScheme.tertiary,
                                selectedFg = MaterialTheme.colorScheme.onTertiary,
                                unselectedBg = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                unselectedFg = MaterialTheme.colorScheme.onPrimary,
                                unselectedIconTint = MaterialTheme.colorScheme.tertiary,
                                onClick = { viewModel.toggleNextSundayCard() },
                                testTag = "next_sunday_chip"
                            )
                            CompactActionPill(
                                label = "Special Days",
                                icon = Icons.Rounded.Star,
                                selected = specialOnly,
                                selectedBg = SpecialAmber,
                                selectedFg = Color.White,
                                unselectedBg = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                unselectedFg = MaterialTheme.colorScheme.onPrimary,
                                unselectedIconTint = MaterialTheme.colorScheme.tertiary,
                                onClick = { viewModel.toggleSpecialOnly() },
                                testTag = "special_days_chip"
                            )
                            Box {
                                val isMonthFiltered = selectedMonth != "all"
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isMonthFiltered) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                                    },
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clickable { monthMenuOpen = true }
                                        .testTag("month_dropdown_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(start = 9.dp, end = 4.dp)
                                    ) {
                                        Text(
                                            text = selectedMonthLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isMonthFiltered) {
                                                MaterialTheme.colorScheme.onSecondary
                                            } else {
                                                MaterialTheme.colorScheme.onPrimary
                                            },
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = "Select month",
                                            tint = if (isMonthFiltered) {
                                                MaterialTheme.colorScheme.onSecondary
                                            } else {
                                                MaterialTheme.colorScheme.tertiary
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = monthMenuOpen,
                                    onDismissRequest = { monthMenuOpen = false }
                                ) {
                                    StaticChurchData.months.forEach { (mCode, mLabel) ->
                                        val active = selectedMonth == mCode
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = mLabel,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (active) {
                                                        MaterialTheme.colorScheme.secondary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                            },
                                            trailingIcon = if (active) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                monthMenuOpen = false
                                                viewModel.setSelectedMonth(mCode)
                                            },
                                            modifier = Modifier.testTag("month_option_$mCode")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Royong Filter Strip (Month row moved to top dropdown!)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    items(royongs) { (key, label, activeColor) ->
                        CompactFilterChip(
                            label = label,
                            selected = selectedRoyong == key,
                            selectedBg = activeColor,
                            selectedFg = Color.White,
                            onClick = { viewModel.setSelectedRoyong(key) },
                            testTag = "royong_chip_$key"
                        )
                    }
                }
            }
        }

        // Ultra-compact sticky status & expand bar
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = if (!headerVisible) 2.dp else 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total: ${readings.size} reading(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!headerVisible) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .height(26.dp)
                                .clickable { headerVisible = true }
                                .testTag("show_readings_header_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Show search and filters",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Search / Filters",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(26.dp)
                            .clickable {
                                if (areAllVisibleExpanded) {
                                    expandedIds = emptySet()
                                    viewModel.setAllReadingsExpanded(false)
                                } else {
                                    expandedIds = readings.map { it.id }.toSet()
                                    viewModel.setAllReadingsExpanded(true)
                                }
                            }
                            .testTag("expand_all_readings_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 9.dp)
                        ) {
                            Text(
                                text = if (areAllVisibleExpanded) "Collapse All" else "Expand All",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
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
                items(readings, key = { it.id }) { entry ->
                    val visibleItems = if (selectedRoyong == "all") entry.items else entry.items.filter { it.type == selectedRoyong }
                    val isOpen = entry.id in expandedIds
                    ReadingCard(
                        entry = entry,
                        visibleItems = visibleItems,
                        query = query,
                        expanded = isOpen,
                        isLiveHost = isLiveHost,
                        onToggleExpand = {
                            expandedIds = if (entry.id in expandedIds) expandedIds - entry.id else expandedIds + entry.id
                        },
                        onShare = { shareTextViaWhatsApp(context, formatReadingShareText(entry, selectedRoyong)) },
                        onFullscreen = { fullscreenEntry = entry },
                        onPushLive = {
                            onPushLive(formatReadingLiveText(entry, selectedRoyong))
                            viewModel.showMessage("Pushed ${entry.date} reading to Live Room")
                        }
                    )
                }
            }
        }
    }

    fullscreenEntry?.let { entry ->
        val visibleFullscreenItems = remember(entry, selectedRoyong) {
            if (selectedRoyong == "all") entry.items else entry.items.filter { it.type == selectedRoyong }
        }
        val activeRoyongLabel = StaticChurchData.royongNames[selectedRoyong]
        val fullscreenSubtitle = listOfNotNull(
            entry.occasion.takeIf { it.isNotBlank() },
            activeRoyongLabel
        ).joinToString(" • ").ifBlank { "Danardi Ol 2027" }

        FullscreenTextDialog(
            title = "${entry.date} — ${entry.no}",
            subtitle = fullscreenSubtitle,
            onDismiss = { fullscreenEntry = null }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (visibleFullscreenItems.isEmpty()) {
                    EmptyStateCard(
                        title = "Is filter ke liye koi part nahi hai",
                        subtitle = "Selected Royong (${selectedRoyong}) is reading mein available nahi hai.",
                        icon = Icons.Rounded.MenuBook
                    )
                } else {
                    visibleFullscreenItems.forEach { item ->
                        ReadingSubBox(item = item, query = query, large = true)
                    }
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

private fun formatReadingShareText(entry: ReadingEntry, selectedRoyong: String = "all"): String {
    val header = "${entry.date} ${entry.occasion.ifBlank { entry.no }}"
    val items = if (selectedRoyong == "all") entry.items else entry.items.filter { it.type == selectedRoyong }
    val body = items.joinToString("\n\n") { i ->
        val prefix = if (i.type == "-") "" else "${i.type} "
        "$prefix${i.ref}\n${i.pr}\n${i.h}"
    }
    return "$header\n\n$body"
}

private fun formatReadingLiveText(entry: ReadingEntry, selectedRoyong: String = "all"): String {
    val items = if (selectedRoyong == "all") entry.items else entry.items.filter { it.type == selectedRoyong }
    return entry.date + "\n\n" + items.joinToString("\n\n") { i ->
        listOf(i.ref, i.pr, i.h).filter { it.isNotBlank() }.joinToString("\n")
    }
}

@Composable
private fun CompactActionPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    selectedBg: Color,
    selectedFg: Color,
    unselectedBg: Color,
    unselectedFg: Color,
    unselectedIconTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) selectedBg else unselectedBg,
        modifier = Modifier
            .height(30.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) selectedFg else unselectedIconTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) selectedFg else unselectedFg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactFilterChip(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    selectedFg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) selectedBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) selectedBg else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .height(28.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) selectedFg else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

