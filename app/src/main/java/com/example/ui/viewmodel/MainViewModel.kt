package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.BibleBook
import com.example.data.model.OwnerProfile
import com.example.data.model.ReadingEntry
import com.example.data.model.SongItem
import com.example.data.model.SyncState
import com.example.data.model.ThemeMode
import com.example.data.model.UserNote
import com.example.data.remote.FirebaseLiveService
import com.example.data.remote.GoogleSheetsSyncService
import com.example.data.repository.SouraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val repository: SouraRepository = SouraRepository(
        context = application,
        db = AppDatabase.getInstance(application),
        prefs = PreferencesManager(application),
        firebaseService = FirebaseLiveService(),
        sheetsService = GoogleSheetsSyncService()
    )

    val themeMode: StateFlow<ThemeMode> = repository.prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val songFontSp: StateFlow<Float> = repository.prefs.songFontSp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 16f)

    val ownerProfile: StateFlow<OwnerProfile> = repository.prefs.ownerProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OwnerProfile())

    val sheetsUrl: StateFlow<String> = repository.prefs.sheetsUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val lastSyncText: StateFlow<String> = repository.prefs.lastSyncText
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val allSongs: StateFlow<List<SongItem>> = repository.songsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReadings: StateFlow<List<ReadingEntry>> = repository.readingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<UserNote>> = repository.notesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _bibleBooks = MutableStateFlow<List<BibleBook>>(emptyList())
    val bibleBooks: StateFlow<List<BibleBook>> = _bibleBooks.asStateFlow()

    private val _isSeedReady = MutableStateFlow(false)
    val isSeedReady: StateFlow<Boolean> = _isSeedReady.asStateFlow()

    // Song filters
    private val _songSearchQuery = MutableStateFlow("")
    val songSearchQuery: StateFlow<String> = _songSearchQuery.asStateFlow()

    private val _songCategory = MutableStateFlow("all")
    val songCategory: StateFlow<String> = _songCategory.asStateFlow()

    private val _songAlpha = MutableStateFlow("all")
    val songAlpha: StateFlow<String> = _songAlpha.asStateFlow()

    // Reading filters
    private val _readingSearchQuery = MutableStateFlow("")
    val readingSearchQuery: StateFlow<String> = _readingSearchQuery.asStateFlow()

    private val _selectedMonth = MutableStateFlow("all")
    val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

    private val _selectedRoyong = MutableStateFlow("all")
    val selectedRoyong: StateFlow<String> = _selectedRoyong.asStateFlow()

    private val _specialOnly = MutableStateFlow(false)
    val specialOnly: StateFlow<Boolean> = _specialOnly.asStateFlow()

    private val _allReadingsExpanded = MutableStateFlow(false)
    val allReadingsExpanded: StateFlow<Boolean> = _allReadingsExpanded.asStateFlow()

    private val _showNextSundayCard = MutableStateFlow(false)
    val showNextSundayCard: StateFlow<Boolean> = _showNextSundayCard.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Base songs filtered by category (used to compute A-Z letter counts)
    val categoryFilteredSongs: StateFlow<List<SongItem>> = combine(
        allSongs, _songCategory
    ) { songs, cat ->
        songs.filter { song ->
            when (cat) {
                "all" -> true
                "fav" -> song.isFavorite
                "new" -> song.isNew
                else -> song.category.equals(cat, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSongs: StateFlow<List<SongItem>> = combine(
        allSongs, categoryFilteredSongs, _songAlpha, _songSearchQuery
    ) { fullList, catList, alpha, rawQuery ->
        val q = rawQuery.trim().lowercase()
        val numericQuery = q.toIntOrNull()
        if (numericQuery != null) {
            fullList.filter { s ->
                val matchNum = Regex("\\d+").find(s.title)?.value?.toIntOrNull()
                matchNum == numericQuery || s.title.lowercase().contains(q)
            }
        } else {
            catList.filter { s ->
                val alphaOk = alpha == "all" || s.firstLetter == alpha
                val queryOk = q.isEmpty() ||
                    s.title.lowercase().contains(q) ||
                    s.lyrics.lowercase().contains(q)
                alphaOk && queryOk
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredReadings: StateFlow<List<ReadingEntry>> = combine(
        allReadings, _selectedMonth, _selectedRoyong, _specialOnly, _readingSearchQuery
    ) { readings, month, royong, specOnly, rawQuery ->
        val q = rawQuery.trim().lowercase()
        readings.filter { entry ->
            if (month != "all" && entry.month != month) return@filter false
            if (specOnly && !entry.isSpecial) return@filter false
            if (royong != "all" && entry.items.none { it.type == royong }) return@filter false
            if (q.isEmpty()) return@filter true
            val itemsToSearch = if (royong == "all") entry.items else entry.items.filter { it.type == royong }
            val haystack = buildString {
                append(entry.no).append(' ')
                append(entry.date).append(' ')
                append(entry.occasion).append(' ')
                itemsToSearch.forEach { it ->
                    append(it.type).append(' ')
                    append(it.ref).append(' ')
                    append(it.rb).append(' ')
                    append(it.h).append(' ')
                    append(it.pr).append(' ')
                    append(it.theme).append(' ')
                }
            }.lowercase()
            haystack.contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nextSundayReading: StateFlow<ReadingEntry?> = allReadings.combine(_isSeedReady) { list, _ ->
        if (list.isEmpty()) return@combine null
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        list.firstOrNull { entry ->
            val parts = entry.date.split(".")
            if (parts.size != 3) return@firstOrNull false
            val cal = Calendar.getInstance().apply {
                set(parts[2].toInt(), parts[1].toInt() - 1, parts[0].toInt(), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis >= today && cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        } ?: list.firstOrNull { !it.isSpecial }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            repository.ensureBundledDataSeeded()
            _bibleBooks.value = repository.loadBibleBooks()
            _isSeedReady.value = true
            // Silently attempt Firebase cloud song sync when online
            syncFirebaseSongs(silent = true)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.prefs.setThemeMode(mode) }
    }

    fun adjustSongFont(deltaSp: Float) {
        viewModelScope.launch { repository.prefs.setSongFontSp(songFontSp.value + deltaSp) }
    }

    fun setSongSearchQuery(q: String) {
        _songSearchQuery.value = q
    }

    fun setSongCategory(cat: String) {
        _songCategory.value = cat
        _songAlpha.value = "all"
    }

    fun setSongAlpha(letter: String) {
        _songAlpha.value = if (_songAlpha.value == letter && letter != "all") "all" else letter
    }

    fun setReadingSearchQuery(q: String) {
        _readingSearchQuery.value = q
    }

    fun setSelectedMonth(month: String) {
        _selectedMonth.value = month
    }

    fun setSelectedRoyong(royong: String) {
        _selectedRoyong.value = royong
    }

    fun toggleSpecialOnly() {
        _specialOnly.value = !_specialOnly.value
    }

    fun toggleAllReadingsExpanded() {
        _allReadingsExpanded.value = !_allReadingsExpanded.value
    }

    fun toggleNextSundayCard() {
        _showNextSundayCard.value = !_showNextSundayCard.value
    }

    fun hideNextSundayCard() {
        _showNextSundayCard.value = false
    }

    fun toggleFavorite(song: SongItem) {
        viewModelScope.launch {
            repository.toggleFavorite(song.id, song.isFavorite)
        }
    }

    fun saveOwnerProfile(profile: OwnerProfile) {
        viewModelScope.launch { repository.prefs.setOwnerProfile(profile) }
    }

    fun saveNote(id: Long, text: String) {
        viewModelScope.launch {
            repository.saveNote(id, text)
            _snackbarMessage.value = if (id == 0L) "Note saved offline" else "Note updated"
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            repository.deleteNote(id)
            _snackbarMessage.value = "Note deleted"
        }
    }

    fun syncFirebaseSongs(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _syncState.value = SyncState.Syncing("Syncing Firebase cloud songs…")
            val result = repository.syncFirebaseSongs()
            result.onSuccess { count ->
                if (!silent) {
                    val msg = if (count > 0) "Synced $count cloud song(s)" else "Already up to date"
                    _syncState.value = SyncState.Success(msg)
                    _snackbarMessage.value = msg
                }
            }.onFailure { err ->
                if (!silent) {
                    val msg = "Cloud sync failed: ${err.message ?: "Check internet"}"
                    _syncState.value = SyncState.Error(msg)
                    _snackbarMessage.value = msg
                }
            }
        }
    }

    fun syncGoogleSheetsSongs(rawUrl: String) {
        viewModelScope.launch {
            _syncState.value = SyncState.Syncing("Downloading songs from Google Sheets…")
            val result = repository.syncGoogleSheetsSongs(rawUrl)
            result.onSuccess { count ->
                val msg = "Synced $count song(s) from Google Sheets"
                _syncState.value = SyncState.Success(msg)
                _snackbarMessage.value = msg
            }.onFailure { err ->
                val msg = err.message ?: "Google Sheets sync failed"
                _syncState.value = SyncState.Error(msg)
                _snackbarMessage.value = msg
            }
        }
    }

    fun clearSyncedSheetsSongs() {
        viewModelScope.launch {
            repository.clearSyncedSheetsSongs()
            _syncState.value = SyncState.Success("Google Sheets songs removed")
            _snackbarMessage.value = "Google Sheets songs removed"
        }
    }

    fun clearSyncState() {
        _syncState.value = SyncState.Idle
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }
}
