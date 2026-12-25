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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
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
    val readingFontSp by viewModel.readingFontSp.collectAsStateWithLifecycle()
    val isTextBold by viewModel.isTextBold.collectAsStateWithLifecycle()

    var expandedIds by remember { mutableStateOf(setOf<Int>()) }
    var fullscreenEntry by remember { mutableStateOf<ReadingEntry?>(null) }
    var jumpMenuOpen by remember { mutableStateOf(false) }
    var monthMenuOpen by remember { mutableStateOf(false) }
    var pendingScrollToTop by remember { mutableStateOf(false) }
    val selectedMonthLabel = remember(selectedMonth) {
        StaticChurchData.months.firstOrNull { it.first == selectedMonth }?.second ?: "All 2027"
    }

    LaunchedEffect(showNextSunday, pendingScrollToTop, nextSunday) {
        if (pendingScrollToTop && showNextSunday) {
            listState.animateScrollToItem(0)
            pendingScrollToTop = false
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

    val primaryColor = MaterialTheme.colorScheme.primary
    val royongs = remember(primaryColor) {
        listOf(
            Triple("all", "All (P+B+T)", primaryColor),
            Triple("P.", "P — Pasijanji", RoyongPColor),
            Triple("B.", "B — Buhanganji", RoyongBColor),
            Triple("T.", "T — Tonananji", RoyongTColor)
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Fixed (Pinned) Compact Top Header + Filter Strip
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
                                onClick = {
                                    val willShow = !showNextSunday
                                    if (willShow) {
                                        pendingScrollToTop = true
                                    }
                                    viewModel.toggleNextSundayCard()
                                },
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
                    items(
                        items = royongs,
                        key = { it.first },
                        contentType = { "royong_chip" }
                    ) { (key, label, activeColor) ->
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

        // Ultra-compact fixed status & expand bar
        Surface(
            color = MaterialTheme.colorScheme.background,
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
                    text = "${readings.size} readings",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactTextToolPill(
                        label = "B",
                        active = isTextBold,
                        boldLabel = true,
                        onClick = viewModel::toggleTextBold,
                        testTag = "reading_bold_toggle"
                    )
                    CompactTextToolPill(
                        label = "A-",
                        active = false,
                        boldLabel = false,
                        onClick = { viewModel.adjustReadingFont(-1f) },
                        testTag = "reading_font_decrease"
                    )
                    CompactTextToolPill(
                        label = "A+",
                        active = false,
                        boldLabel = false,
                        onClick = { viewModel.adjustReadingFont(1f) },
                        testTag = "reading_font_increase"
                    )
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
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = if (areAllVisibleExpanded) "Collapse All" else "Expand All",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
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
                item(key = "next_sunday_banner", contentType = "spotlight_banner") {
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
                                    fontSize = readingFontSp.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = it.pr,
                                    fontFamily = NotoSansOriya,
                                    fontSize = readingFontSp.sp,
                                    lineHeight = (readingFontSp * 1.48f).sp,
                                    fontWeight = if (isTextBold) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = it.h,
                                    fontSize = readingFontSp.sp,
                                    lineHeight = (readingFontSp * 1.45f).sp,
                                    fontWeight = if (isTextBold) FontWeight.Bold else FontWeight.Normal,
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
                item(key = "readings_empty", contentType = "empty_state") {
                    EmptyStateCard(
                        title = "Koi matching reading nahi mili",
                        subtitle = "Search ya month filter clear karke dobara dekhein.",
                        icon = Icons.Rounded.MenuBook
                    )
                }
            } else {
                items(
                    items = readings,
                    key = { it.id },
                    contentType = { "reading_card" }
                ) { entry ->
                    val visibleItems = remember(entry.items, selectedRoyong) {
                        if (selectedRoyong == "all") entry.items else entry.items.filter { it.type == selectedRoyong }
                    }
                    val isOpen = entry.id in expandedIds
                    ReadingCard(
                        entry = entry,
                        visibleItems = visibleItems,
                        query = query,
                        expanded = isOpen,
                        fontSizeSp = readingFontSp,
                        isBold = isTextBold,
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
            onDismiss = { fullscreenEntry = null },
            headerActions = {
                FullscreenHeaderToolPill(
                    label = "B",
                    active = isTextBold,
                    boldLabel = true,
                    onClick = viewModel::toggleTextBold,
                    testTag = "fullscreen_reading_bold_toggle"
                )
                FullscreenHeaderToolPill(
                    label = "A-",
                    active = false,
                    boldLabel = false,
                    onClick = { viewModel.adjustReadingFont(-1f) },
                    testTag = "fullscreen_reading_font_decrease"
                )
                FullscreenHeaderToolPill(
                    label = "A+",
                    active = false,
                    boldLabel = false,
                    onClick = { viewModel.adjustReadingFont(1f) },
                    testTag = "fullscreen_reading_font_increase"
                )
            }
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
                        ReadingSubBox(
                            item = item,
                            query = query,
                            large = true,
                            fontSizeSp = readingFontSp,
                            isBold = isTextBold
                        )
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
    fontSizeSp: Float,
    isBold: Boolean,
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
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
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
                        ReadingSubBox(
                            item = item,
                            query = query,
                            large = false,
                            fontSizeSp = fontSizeSp,
                            isBold = isBold
                        )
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
    large: Boolean,
    fontSizeSp: Float,
    isBold: Boolean
) {
    val badgeColor = when (item.type) {
        "P." -> RoyongPColor
        "B." -> RoyongBColor
        "T." -> RoyongTColor
        else -> MaterialTheme.colorScheme.primary
    }
    val effectiveSizeSp = if (large) (fontSizeSp + 2.5f).coerceAtMost(28f) else fontSizeSp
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
                        fontSize = (effectiveSizeSp + 1f).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = highlightedAnnotatedString(item.rb, query),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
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
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = effectiveSizeSp.sp,
                lineHeight = (effectiveSizeSp * 1.48f).sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = highlightedAnnotatedString("ପ୍ର- ${item.pr}", query),
                fontFamily = NotoSansOriya,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                fontSize = (effectiveSizeSp + 0.5f).sp,
                lineHeight = ((effectiveSizeSp + 0.5f) * 1.48f).sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
            )
            Text(
                text = highlightedAnnotatedString("Theme- ${item.theme}", query),
                fontStyle = FontStyle.Italic,
                fontWeight = if (isBold) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = (effectiveSizeSp - 1f).coerceAtLeast(12f).sp,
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

@Composable
internal fun CompactTextToolPill(
    label: String,
    active: Boolean,
    boldLabel: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .height(26.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.5.sp,
                fontWeight = if (active || boldLabel) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun FullscreenHeaderToolPill(
    label: String,
    active: Boolean,
    boldLabel: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
        modifier = Modifier
            .height(30.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 12.sp,
                fontWeight = if (active || boldLabel) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (active) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                maxLines = 1
            )
        }
    }
}

