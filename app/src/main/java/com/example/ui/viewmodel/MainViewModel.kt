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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

private val SONG_NUMBER_REGEX = Regex("\\d+")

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

    val readingFontSp: StateFlow<Float> = repository.prefs.readingFontSp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 14.5f)

    val isTextBold: StateFlow<Boolean> = repository.prefs.isTextBold
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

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
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSongs: StateFlow<List<SongItem>> = combine(
        allSongs, categoryFilteredSongs, _songAlpha, _songSearchQuery
    ) { fullList, catList, alpha, rawQuery ->
        val q = rawQuery.trim().lowercase()
        val numericQuery = q.toIntOrNull()
        if (numericQuery != null) {
            fullList.filter { s ->
                val matchNum = SONG_NUMBER_REGEX.find(s.title)?.value?.toIntOrNull()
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
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    fun adjustReadingFont(deltaSp: Float) {
        viewModelScope.launch { repository.prefs.setReadingFontSp(readingFontSp.value + deltaSp) }
    }

    fun toggleTextBold() {
        viewModelScope.launch { repository.prefs.setTextBoldEnabled(!isTextBold.value) }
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

    fun setAllReadingsExpanded(expanded: Boolean) {
        _allReadingsExpanded.value = expanded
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

    fun syncFirebaseSongs(silent: Boolean = false, idToken: String? = null) {
        viewModelScope.launch {
            if (!silent) _syncState.value = SyncState.Syncing("Syncing songs from Firebase…")
            val result = repository.syncFirebaseSongs(idToken)
            result.onSuccess { count ->
                if (!silent) {
                    val msg = if (count > 0) "Synced $count song(s) from Firebase" else "Firebase songs: already up to date (0 new)"
                    _syncState.value = SyncState.Success(msg)
                    _snackbarMessage.value = msg
                }
            }.onFailure { err ->
                if (!silent) {
                    val msg = "Firebase sync failed: ${err.message ?: "Internet check karein"}"
                    _syncState.value = SyncState.Error(msg)
                    _snackbarMessage.value = msg
                }
            }
        }
    }

    fun clearSyncedFirebaseSongs() {
        viewModelScope.launch {
            repository.clearSyncedFirebaseSongs()
            _syncState.value = SyncState.Success("Synced Firebase songs removed")
            _snackbarMessage.value = "Synced Firebase songs removed"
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
