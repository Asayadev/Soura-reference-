package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BroadcastOnPersonal
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.BibleBook

@Composable
fun BiblePickerDialog(
    books: List<BibleBook>,
    onDismiss: () -> Unit,
    onPush: (text: String, splitLines: Boolean) -> Unit
) {
    var testamentFilter by remember { mutableStateOf("ALL") }
    val filteredBooks = remember(books, testamentFilter) {
        when (testamentFilter) {
            "OT" -> books.filter { it.testament.equals("OT", ignoreCase = true) }
            "NT" -> books.filter { it.testament.equals("NT", ignoreCase = true) }
            else -> books
        }
    }

    var selectedBook by remember(filteredBooks) {
        mutableStateOf(filteredBooks.firstOrNull())
    }
    var selectedChapter by remember(selectedBook) { mutableIntStateOf(1) }
    var startVerse by remember(selectedBook, selectedChapter) { mutableIntStateOf(1) }
    var endVerseText by remember { mutableStateOf("") }
    var queuedText by remember { mutableStateOf("") }

    var bookMenuOpen by remember { mutableStateOf(false) }
    var chapterMenuOpen by remember { mutableStateOf(false) }
    var verseMenuOpen by remember { mutableStateOf(false) }

    val chapterCount = selectedBook?.chapters?.size ?: 1
    val verseCount = selectedBook?.chapters?.getOrNull(selectedChapter - 1) ?: 1

    fun currentReference(): String {
        val bookName = selectedBook?.name ?: return ""
        val end = endVerseText.trim().toIntOrNull()
        return if (end != null && end > startVerse && end <= verseCount) {
            "$bookName $selectedChapter:$startVerse-$end"
        } else {
            "$bookName $selectedChapter:$startVerse"
        }
    }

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
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Bible Verse Picker",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Bible picker",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // OT / NT filter
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL" to "All (${books.size})", "OT" to "Old Test.", "NT" to "New Test.").forEach { (key, label) ->
                            FilterChip(
                                selected = testamentFilter == key,
                                onClick = { testamentFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }

                    // Book Dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { bookMenuOpen = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("bible_book_selector")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedBook?.name ?: "Select Book",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(
                            expanded = bookMenuOpen,
                            onDismissRequest = { bookMenuOpen = false },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            filteredBooks.forEach { book ->
                                DropdownMenuItem(
                                    text = { Text("${book.name} (${book.testament})") },
                                    onClick = {
                                        selectedBook = book
                                        selectedChapter = 1
                                        startVerse = 1
                                        endVerseText = ""
                                        bookMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Chapter / Start Verse / End Verse
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { chapterMenuOpen = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("bible_chapter_selector")
                            ) {
                                Text("Ch: $selectedChapter", maxLines = 1)
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = chapterMenuOpen,
                                onDismissRequest = { chapterMenuOpen = false }
                            ) {
                                (1..chapterCount).forEach { ch ->
                                    DropdownMenuItem(
                                        text = { Text("Chapter $ch") },
                                        onClick = {
                                            selectedChapter = ch
                                            startVerse = 1
                                            endVerseText = ""
                                            chapterMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { verseMenuOpen = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("bible_verse_selector")
                            ) {
                                Text("V: $startVerse", maxLines = 1)
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = verseMenuOpen,
                                onDismissRequest = { verseMenuOpen = false }
                            ) {
                                (1..verseCount).forEach { v ->
                                    DropdownMenuItem(
                                        text = { Text("Verse $v") },
                                        onClick = {
                                            startVerse = v
                                            verseMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = endVerseText,
                            onValueChange = { raw ->
                                endVerseText = raw.filter { it.isDigit() }.take(3)
                            },
                            label = { Text("Tak") },
                            placeholder = { Text("$verseCount") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("bible_end_verse_input")
                        )
                    }

                    // Preview & Queue Controls
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentReference(),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Max v.$verseCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val ref = currentReference()
                                if (ref.isNotBlank()) {
                                    queuedText = if (queuedText.isBlank()) ref else "$queuedText\n$ref"
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("bible_add_list_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("List me jodein")
                        }
                        if (queuedText.isNotBlank()) {
                            OutlinedButton(
                                onClick = { queuedText = "" },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("bible_clear_list_button")
                            ) {
                                Icon(Icons.Rounded.ClearAll, contentDescription = "Clear queued verses", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (queuedText.isNotBlank()) {
                        OutlinedTextField(
                            value = queuedText,
                            onValueChange = { queuedText = it },
                            label = { Text("Queued references (har line alag verse)") },
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val toPush = queuedText.trim().ifBlank { currentReference() }
                            if (toPush.isNotBlank()) {
                                onPush(toPush, queuedText.isNotBlank())
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("bible_push_live_button")
                    ) {
                        Icon(Icons.Rounded.BroadcastOnPersonal, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (queuedText.isNotBlank()) "Push Queued Verses to Live" else "Push Verse to Live",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
