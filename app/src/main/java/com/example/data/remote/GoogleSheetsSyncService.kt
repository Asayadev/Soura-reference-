package com.example.data.remote

import com.example.data.local.SongEntity
import com.example.data.model.SongSource
import com.example.data.model.extractSongFirstLetter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Syncs Soura songs from any Google Sheets link (shared edit URL, published CSV,
 * or raw CSV endpoint) and parses RFC-4180 CSV with multiline quoted lyrics.
 */
class GoogleSheetsSyncService {

    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    fun normalizeToCsvUrl(rawInput: String): String {
        val url = rawInput.trim()
        if (url.isBlank()) throw IllegalArgumentException("Google Sheets URL ya Sheet ID daalein.")
        if (url.contains("output=csv") || url.contains("format=csv") || url.contains("tqx=out:csv")) {
            return url
        }
        // Standard Google Sheets link: https://docs.google.com/spreadsheets/d/{SHEET_ID}/...
        val idRegex = Regex("""/spreadsheets/d/([a-zA-Z0-9-_]+)""")
        val match = idRegex.find(url)
        if (match != null) {
            val sheetId = match.groupValues[1]
            val gidMatch = Regex("""gid=(\d+)""").find(url)
            val gid = gidMatch?.groupValues?.get(1)
            return if (gid != null) {
                "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv&gid=$gid"
            } else {
                "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv"
            }
        }
        // Published /e/2PACX-... URL
        if (url.contains("/spreadsheets/d/e/")) {
            val base = url.substringBefore("?").substringBefore("/pubhtml").substringBefore("/pub")
            return "$base/pub?output=csv"
        }
        // If user pasted only the Sheet ID
        if (url.matches(Regex("^[a-zA-Z0-9-_]{20,}$"))) {
            return "https://docs.google.com/spreadsheets/d/$url/export?format=csv"
        }
        return url
    }

    suspend fun fetchSongsFromSheet(rawUrl: String): Result<List<SongEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val csvUrl = normalizeToCsvUrl(rawUrl)
                val request = Request.Builder()
                    .url(csvUrl)
                    .header("User-Agent", "SouraReferenceAndroid/1.0")
                    .get()
                    .build()
                val csvText = client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IOException("Sheet load failed (HTTP ${response.code}). Sheet public / Anyone with link set karein.")
                    }
                    if (body.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
                        body.trimStart().startsWith("<html", ignoreCase = true)
                    ) {
                        throw IOException("Ye private sheet lag rahi hai. Google Sheets mein 'Anyone with the link can view' enable karein.")
                    }
                    body
                }

                val rows = parseCsv(csvText).filter { r -> r.any { it.isNotBlank() } }
                if (rows.isEmpty()) throw IOException("Sheet khali hai ya valid CSV rows nahi mili.")

                val header = rows.first().map { it.trim().lowercase() }
                val hasHeader = header.any {
                    it.contains("title") || it.contains("song") || it.contains("name") ||
                        it.contains("lyric") || it.contains("cat")
                }

                val dataRows = if (hasHeader) rows.drop(1) else rows
                val titleIdx = if (hasHeader) {
                    header.indexOfFirst { it.contains("title") || it.contains("song") || it.contains("name") }
                        .takeIf { it >= 0 } ?: 0
                } else 0
                val catIdx = if (hasHeader) {
                    header.indexOfFirst { it.contains("cat") || it.contains("type") || it.contains("group") }
                } else if (rows.first().size >= 3) 1 else -1
                val lyricsIdx = if (hasHeader) {
                    header.indexOfFirst { it.contains("lyric") || it.contains("text") || it.contains("body") || it.contains("word") }
                        .takeIf { it >= 0 } ?: if (rows.first().size >= 3) 2 else 1
                } else if (rows.first().size >= 3) 2 else 1

                val songs = mutableListOf<SongEntity>()
                dataRows.forEachIndexed { idx, row ->
                    val title = row.getOrNull(titleIdx)?.trim().orEmpty()
                    val lyrics = row.getOrNull(lyricsIdx)?.trim().orEmpty()
                    if (title.isBlank() && lyrics.isBlank()) return@forEachIndexed
                    val rawCat = if (catIdx >= 0) row.getOrNull(catIdx)?.trim().orEmpty() else "Songs"
                    val normalizedCat = when {
                        rawCat.contains("sanen", ignoreCase = true) || rawCat.contains("psalm", ignoreCase = true) -> "Sanenken"
                        rawCat.contains("special", ignoreCase = true) || rawCat.contains("chorus", ignoreCase = true) -> "Special"
                        else -> "Songs"
                    }
                    songs.add(
                        SongEntity(
                            id = 200000 + idx,
                            title = title.ifBlank { "Sheet Song ${idx + 1}" },
                            category = normalizedCat,
                            lyrics = lyrics.replace("\\n", "\n"),
                            firstLetter = extractSongFirstLetter(lyrics),
                            isFavorite = false,
                            source = SongSource.SHEETS.value
                        )
                    )
                }
                if (songs.isEmpty()) throw IOException("Sheet mein koi valid song row nahi mili.")
                songs
            }
        }

    /**
     * RFC-4180 compliant CSV parser handling quoted fields, escaped quotes (""),
     * CRLF/LF newlines, and UTF-8 BOM.
     */
    internal fun parseCsv(input: String): List<List<String>> {
        val text = input.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow)
        }
        return rows
    }
}
