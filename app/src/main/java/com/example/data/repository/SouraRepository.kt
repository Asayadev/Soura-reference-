package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ReadingEntity
import com.example.data.local.SongEntity
import com.example.data.model.BibleBook
import com.example.data.model.ReadingEntry
import com.example.data.model.ReadingItem
import com.example.data.model.SongItem
import com.example.data.model.SongSource
import com.example.data.model.UserNote
import com.example.data.model.extractSongFirstLetter
import com.example.data.remote.FirebaseLiveService
import com.example.data.remote.GoogleSheetsSyncService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SouraRepository(
    private val context: Context,
    private val db: AppDatabase,
    val prefs: PreferencesManager,
    val firebaseService: FirebaseLiveService,
    val sheetsService: GoogleSheetsSyncService
) {

    private val songDao = db.songDao()
    private val readingDao = db.readingDao()
    private val noteDao = db.noteDao()

    val songsFlow: Flow<List<SongItem>> = songDao.observeAll().map { list ->
        list.map {
            SongItem(
                id = it.id,
                title = it.title,
                category = it.category,
                lyrics = it.lyrics,
                firstLetter = it.firstLetter,
                isFavorite = it.isFavorite,
                source = it.source
            )
        }
    }

    val readingsFlow: Flow<List<ReadingEntry>> = readingDao.observeAll().map { list ->
        list.map { entity ->
            ReadingEntry(
                id = entity.id,
                page = entity.page,
                no = entity.no,
                date = entity.date,
                month = entity.month,
                occasion = entity.occasion,
                items = parseReadingItems(entity.itemsJson)
            )
        }
    }

    val notesFlow: Flow<List<UserNote>> = noteDao.observeAll().map { list ->
        list.map { UserNote(id = it.id, text = it.text, updatedAt = it.updatedAt) }
    }

    suspend fun ensureBundledDataSeeded() = withContext(Dispatchers.IO) {
        if (songDao.countAll() == 0) {
            val songsJson = context.assets.open("songs.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(songsJson)
            val entities = mutableListOf<SongEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val lyrics = obj.optString("lyrics")
                entities.add(
                    SongEntity(
                        id = obj.optInt("id", i + 1),
                        title = obj.optString("title", "Song ${i + 1}"),
                        category = obj.optString("cat", "Songs"),
                        lyrics = lyrics,
                        firstLetter = extractSongFirstLetter(lyrics),
                        isFavorite = false,
                        source = SongSource.BUNDLED.value
                    )
                )
            }
            songDao.insertAll(entities)
        }

        if (readingDao.countAll() == 0) {
            val readingsJson = context.assets.open("readings.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(readingsJson)
            val entities = mutableListOf<ReadingEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                entities.add(
                    ReadingEntity(
                        id = i + 1,
                        page = obj.optString("page", ""),
                        no = obj.optString("no", ""),
                        date = obj.optString("date", ""),
                        month = obj.optString("month", ""),
                        occasion = obj.optString("occasion", ""),
                        itemsJson = obj.optJSONArray("items")?.toString() ?: "[]"
                    )
                )
            }
            readingDao.insertAll(entities)
        }
    }

    suspend fun loadBibleBooks(): List<BibleBook> = withContext(Dispatchers.IO) {
        val raw = context.assets.open("bible_books.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val chapArr = obj.getJSONArray("chapters")
                val chapters = List(chapArr.length()) { c -> chapArr.getInt(c) }
                add(
                    BibleBook(
                        index = obj.optInt("index", i),
                        name = obj.optString("name"),
                        testament = obj.optString("testament", "OT"),
                        chapters = chapters
                    )
                )
            }
        }
    }

    suspend fun toggleFavorite(songId: Int, currentFavorite: Boolean) {
        songDao.setFavorite(songId, !currentFavorite)
    }

    suspend fun saveNote(id: Long, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        noteDao.upsert(
            NoteEntity(
                id = id,
                text = clean,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteNote(id: Long) {
        noteDao.deleteById(id)
    }

    suspend fun syncFirebaseSongs(): Result<Int> = withContext(Dispatchers.IO) {
        val result = firebaseService.fetchCloudSongs()
        result.map { incoming ->
            val favIds = songDao.getFavoriteIds().toSet()
            songDao.deleteBySource(SongSource.FIREBASE.value)
            if (incoming.isNotEmpty()) {
                val merged = incoming.map { it.copy(isFavorite = it.id in favIds) }
                songDao.insertAll(merged)
            }
            val time = formatTimeNow()
            prefs.setLastSync("Cloud: ${incoming.size} new song(s) • $time")
            incoming.size
        }
    }

    suspend fun syncGoogleSheetsSongs(url: String): Result<Int> = withContext(Dispatchers.IO) {
        prefs.setSheetsUrl(url)
        val result = sheetsService.fetchSongsFromSheet(url)
        result.map { incoming ->
            val favIds = songDao.getFavoriteIds().toSet()
            songDao.deleteBySource(SongSource.SHEETS.value)
            val merged = incoming.map { it.copy(isFavorite = it.id in favIds) }
            songDao.insertAll(merged)
            val time = formatTimeNow()
            prefs.setLastSync("Sheets: ${merged.size} song(s) synced • $time")
            merged.size
        }
    }

    suspend fun clearSyncedSheetsSongs() = withContext(Dispatchers.IO) {
        songDao.deleteBySource(SongSource.SHEETS.value)
        prefs.setLastSync("Cleared Google Sheets songs • ${formatTimeNow()}")
    }

    private fun parseReadingItems(jsonStr: String): List<ReadingItem> {
        return runCatching {
            val arr = JSONArray(jsonStr)
            buildList {
                for (i in 0 until arr.length()) {
                    val o: JSONObject = arr.getJSONObject(i)
                    add(
                        ReadingItem(
                            type = o.optString("type", "-"),
                            ref = o.optString("ref"),
                            rb = o.optString("rb"),
                            h = o.optString("h"),
                            pr = o.optString("pr"),
                            theme = o.optString("theme")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun formatTimeNow(): String {
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
    }
}
