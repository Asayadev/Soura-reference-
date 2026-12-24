package com.example.ui.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.media.ToneGenerator
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.AuthSession
import com.example.data.model.LiveMember
import com.example.data.model.LiveRoom
import com.example.data.model.StageVerse
import com.example.data.remote.FirebaseLiveService
import com.example.data.remote.GoogleSheetsSyncService
import com.example.data.repository.SouraRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class AuthPanelTab { GUEST, HOST }
enum class HostAuthMode { LOGIN, REGISTER }

class LiveRoomViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SouraRepository(
        context = application,
        db = AppDatabase.getInstance(application),
        prefs = PreferencesManager(application),
        firebaseService = FirebaseLiveService(),
        sheetsService = GoogleSheetsSyncService()
    )
    private val firebase = repository.firebaseService
    private val prefs = repository.prefs

    val authSession: StateFlow<AuthSession?> = prefs.authSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val hasRegistered: StateFlow<Boolean> = prefs.hasRegistered
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val lastEmail: StateFlow<String> = prefs.lastEmail
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val savedGuestName: StateFlow<String> = prefs.guestName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val recentRooms: StateFlow<List<String>> = prefs.recentRooms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stageFontSp: StateFlow<Float> = prefs.stageFontSp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 17f)

    val alertEnabled: StateFlow<Boolean> = prefs.stageAlertEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Clean auth UI state: after registration, strictly show ONLY the Login screen!
    private val _authPanel = MutableStateFlow(AuthPanelTab.GUEST)
    val authPanel: StateFlow<AuthPanelTab> = _authPanel.asStateFlow()

    private val _hostAuthMode = MutableStateFlow(HostAuthMode.LOGIN)
    val hostAuthMode: StateFlow<HostAuthMode> = _hostAuthMode.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage: StateFlow<String?> = _authMessage.asStateFlow()

    private val _authIsSuccess = MutableStateFlow(false)
    val authIsSuccess: StateFlow<Boolean> = _authIsSuccess.asStateFlow()

    // Live rooms feed & filters
    private val _allActiveRooms = MutableStateFlow<List<LiveRoom>>(emptyList())
    private val _selectedArea = MutableStateFlow("ALL")
    val selectedArea: StateFlow<String> = _selectedArea.asStateFlow()

    private val _maxRadiusKm = MutableStateFlow(9999)
    val maxRadiusKm: StateFlow<Int> = _maxRadiusKm.asStateFlow()

    private val _userLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val userLocation: StateFlow<Pair<Double, Double>?> = _userLocation.asStateFlow()

    val filteredActiveRooms: StateFlow<List<LiveRoom>> = combine(
        _allActiveRooms, _selectedArea, _maxRadiusKm, _userLocation
    ) { rooms, area, maxKm, loc ->
        rooms.filter { room ->
            val areaOk = area == "ALL" || room.area.equals(area, ignoreCase = true)
            val distOk = if (loc != null && maxKm < 999 && room.lat != null && room.lng != null) {
                distanceKm(loc.first, loc.second, room.lat, room.lng) <= maxKm
            } else true
            areaOk && distOk
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active joined room state
    private val _activeRoomCode = MutableStateFlow<String?>(null)
    val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

    private val _activeRoomArea = MutableStateFlow<String>("")
    val activeRoomArea: StateFlow<String> = _activeRoomArea.asStateFlow()

    private val _isHost = MutableStateFlow(false)
    val isHost: StateFlow<Boolean> = _isHost.asStateFlow()

    private val _stageVerses = MutableStateFlow<List<StageVerse>>(emptyList())
    // Latest first!
    val stageVersesLatestFirst: StateFlow<List<StageVerse>> = _stageVerses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _members = MutableStateFlow<List<LiveMember>>(emptyList())
    val members: StateFlow<List<LiveMember>> = _members.asStateFlow()

    private val _statusText = MutableStateFlow("Not connected")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _roomBusy = MutableStateFlow(false)
    val roomBusy: StateFlow<Boolean> = _roomBusy.asStateFlow()

    private var roomsFeedJob: Job? = null
    private var roomObserveJob: Job? = null
    private var lastLatestVerseId: String? = null
    private var isFirstRoomSnapshot = true

    init {
        viewModelScope.launch {
            val registered = prefs.hasRegistered.first()
            if (registered) {
                _authPanel.value = AuthPanelTab.HOST
                _hostAuthMode.value = HostAuthMode.LOGIN
            }
            val existing = prefs.authSession.first()
            if (existing != null && existing.refreshToken.isNotBlank()) {
                firebase.refreshSession(existing).onSuccess { refreshed ->
                    prefs.saveAuthSession(refreshed)
                }
            }
            startRoomsFeed()
        }
    }

    fun setAuthPanel(tab: AuthPanelTab) {
        _authPanel.value = tab
        _authMessage.value = null
        _authIsSuccess.value = false
    }

    fun setHostAuthMode(mode: HostAuthMode) {
        _hostAuthMode.value = mode
        _authMessage.value = null
        _authIsSuccess.value = false
    }

    fun setSelectedArea(area: String) {
        _selectedArea.value = area
    }

    fun setMaxRadiusKm(km: Int) {
        _maxRadiusKm.value = km
    }

    fun adjustStageFont(deltaSp: Float) {
        viewModelScope.launch { prefs.setStageFontSp(stageFontSp.value + deltaSp) }
    }

    fun toggleAlertEnabled() {
        viewModelScope.launch { prefs.setStageAlertEnabled(!alertEnabled.value) }
    }

    fun continueAsGuest(name: String) {
        val cleanName = name.trim().ifBlank { "Member" }
        viewModelScope.launch {
            _authBusy.value = true
            _authMessage.value = null
            _authIsSuccess.value = false
            prefs.setGuestName(cleanName)
            val result = firebase.signInAnonymously(cleanName)
            result.onSuccess { session ->
                prefs.saveAuthSession(session)
                _statusText.value = "Ready as member: $cleanName"
                startRoomsFeed()
            }.onFailure { err ->
                _authMessage.value = firebase.friendlyAuthError(err)
            }
            _authBusy.value = false
        }
    }

    fun loginHost(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _authMessage.value = "Sahi email aur kam se kam 6 akshar ka password daalein."
            _authIsSuccess.value = false
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            _authMessage.value = null
            _authIsSuccess.value = false
            val result = firebase.signInWithEmail(email, password)
            result.onSuccess { session ->
                prefs.saveAuthSession(session)
                _statusText.value = "Logged in as Host: ${session.displayName}"
                startRoomsFeed()
            }.onFailure { err ->
                _authMessage.value = firebase.friendlyAuthError(err)
            }
            _authBusy.value = false
        }
    }

    /**
     * Clean Registration Flow:
     * After registering successfully, do NOT auto-log in or keep registration visible.
     * Persist `hasRegistered = true`, save the email, and switch directly to ONLY the Login screen!
     */
    fun registerHost(name: String, email: String, password: String) {
        if (name.isBlank()) {
            _authMessage.value = "Apna naam likhein."
            _authIsSuccess.value = false
            return
        }
        if (email.isBlank() || password.length < 6) {
            _authMessage.value = "Sahi email aur kam se kam 6 akshar ka password daalein."
            _authIsSuccess.value = false
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            _authMessage.value = null
            _authIsSuccess.value = false
            val result = firebase.registerWithEmail(name, email, password)
            result.onSuccess {
                prefs.setHasRegistered(true, email)
                prefs.saveAuthSession(null)
                _hostAuthMode.value = HostAuthMode.LOGIN
                _authPanel.value = AuthPanelTab.HOST
                _authIsSuccess.value = true
                _authMessage.value = "Account ban gaya! Ab apne email aur password se Login karein."
            }.onFailure { err ->
                val msg = firebase.friendlyAuthError(err)
                if (err.message?.contains("EMAIL_EXISTS") == true) {
                    prefs.setHasRegistered(true, email)
                    _hostAuthMode.value = HostAuthMode.LOGIN
                }
                _authIsSuccess.value = false
                _authMessage.value = msg
            }
            _authBusy.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            leaveRoomInternal("Logged out")
            prefs.saveAuthSession(null)
            if (prefs.hasRegistered.first()) {
                _authPanel.value = AuthPanelTab.HOST
                _hostAuthMode.value = HostAuthMode.LOGIN
            }
            _authMessage.value = null
            _authIsSuccess.value = false
        }
    }

    fun startRoomsFeed() {
        roomsFeedJob?.cancel()
        roomsFeedJob = viewModelScope.launch {
            val token = prefs.authSession.first()?.idToken
            firebase.observeActiveRooms(token).collect { res ->
                res.onSuccess { list -> _allActiveRooms.value = list }
            }
        }
    }

    fun refreshActiveRoomsOnce() {
        viewModelScope.launch {
            val token = prefs.authSession.first()?.idToken
            runCatching { firebase.fetchActiveRooms(token) }
                .onSuccess { _allActiveRooms.value = it }
        }
    }

    @SuppressLint("MissingPermission")
    fun captureDeviceLocation(): Pair<Double, Double>? {
        val ctx = getApplication<Application>()
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) best = loc
        }
        return best?.let {
            val pair = it.latitude to it.longitude
            _userLocation.value = pair
            pair
        }
    }

    fun createRoom(rawCode: String, areaKey: String, useGps: Boolean) {
        val code = sanitizeCode(rawCode)
        val session = authSession.value
        if (session == null) {
            _statusText.value = "Pehle login karein."
            return
        }
        if (session.isGuest) {
            _statusText.value = "Room create karne ke liye Host / Pastor Login karein."
            return
        }
        if (code.length < 4) {
            _statusText.value = "Room code kam se kam 4 letter/number ka rakhein (e.g. SERANGO27)."
            return
        }
        viewModelScope.launch {
            _roomBusy.value = true
            _statusText.value = "Creating room $code…"
            val loc = if (useGps) captureDeviceLocation() else null
            val trimmedArea = areaKey.trim()
            val areaFinal = if (trimmedArea.isBlank() || trimmedArea.equals("ALL", ignoreCase = true)) {
                "nuagada"
            } else {
                trimmedArea
            }
            val result = firebase.createRoom(code, session, areaFinal, loc?.first, loc?.second)
            result.onSuccess {
                _statusText.value = "Hosting Room: $code ($areaFinal)"
                attachRoom(code, areaFinal, true, session)
                refreshActiveRoomsOnce()
            }.onFailure { err ->
                _statusText.value = "Create failed: ${err.message ?: "Firebase rules check karein"}"
            }
            _roomBusy.value = false
        }
    }

    fun joinRoom(rawCode: String) {
        val code = sanitizeCode(rawCode)
        val session = authSession.value
        if (session == null) {
            _statusText.value = "Pehle Member ya Host login karein."
            return
        }
        if (code.length < 4) {
            _statusText.value = "Room code kam se kam 4 letter/number ka rakhein."
            return
        }
        viewModelScope.launch {
            _roomBusy.value = true
            _statusText.value = "Joining $code…"
            val detail = firebase.fetchRoomDetail(code, session.idToken)
            detail.onSuccess { snap ->
                if (snap == null) {
                    prefs.removeRecentRoom(code)
                    _statusText.value = "Room nahi mila (shayad remove ho gaya)."
                } else {
                    val hostFlag = !session.isGuest && snap.room.uid == session.uid
                    _statusText.value = if (hostFlag) "Rejoined as Host: $code" else "Connected to Room: $code"
                    attachRoom(code, snap.room.area, hostFlag, session)
                }
            }.onFailure { err ->
                _statusText.value = "Join failed: ${err.message ?: "Internet check karein"}"
            }
            _roomBusy.value = false
        }
    }

    fun leaveRoom() {
        viewModelScope.launch { leaveRoomInternal("Not connected") }
    }

    fun deleteActiveRoom() {
        val code = _activeRoomCode.value ?: return
        val session = authSession.value ?: return
        if (!_isHost.value) {
            _statusText.value = "Sirf room host room remove kar sakta hai."
            return
        }
        viewModelScope.launch {
            _roomBusy.value = true
            _statusText.value = "Removing room $code…"
            val res = firebase.deleteRoom(code, session.idToken)
            res.onSuccess {
                prefs.removeRecentRoom(code)
                leaveRoomInternal("Room removed: $code")
                refreshActiveRoomsOnce()
            }.onFailure { err ->
                _statusText.value = "Remove failed: ${err.message ?: "Permission error"}"
            }
            _roomBusy.value = false
        }
    }

    fun pushVerse(text: String, splitLines: Boolean = false) {
        val code = _activeRoomCode.value ?: return
        val session = authSession.value ?: return
        if (!_isHost.value) {
            _statusText.value = "Sirf room host verse push kar sakta hai."
            return
        }
        val clean = text.trim()
        if (clean.isEmpty()) return
        val chunks = if (splitLines) {
            clean.lines().map { it.trim() }.filter { it.isNotEmpty() }
        } else {
            listOf(clean)
        }
        val now = System.currentTimeMillis()
        val currentChrono = _stageVerses.value.reversed() // stored latest-first in UI
        val additions = chunks.mapIndexed { idx, line ->
            StageVerse(
                id = "v_${now}_${idx}_${(100..999).random()}",
                text = line,
                updatedAt = now
            )
        }
        val updatedChrono = currentChrono + additions
        viewModelScope.launch {
            val res = firebase.saveStageVerses(code, updatedChrono, session.uid, session.idToken)
            res.onSuccess {
                _stageVerses.value = updatedChrono.reversed()
                lastLatestVerseId = updatedChrono.lastOrNull()?.id
                _statusText.value = "Pushed to $code (${updatedChrono.size} active)"
            }.onFailure { err ->
                _statusText.value = "Push failed: ${err.message ?: "Permission error"}"
            }
        }
    }

    fun removeStageVerse(verseId: String) {
        val code = _activeRoomCode.value ?: return
        val session = authSession.value ?: return
        if (!_isHost.value) return
        val remainingChrono = _stageVerses.value.reversed().filterNot { it.id == verseId }
        viewModelScope.launch {
            firebase.saveStageVerses(code, remainingChrono, session.uid, session.idToken).onSuccess {
                _stageVerses.value = remainingChrono.reversed()
            }
        }
    }

    fun clearAllStageVerses() {
        val code = _activeRoomCode.value ?: return
        val session = authSession.value ?: return
        if (!_isHost.value) return
        viewModelScope.launch {
            firebase.saveStageVerses(code, emptyList(), session.uid, session.idToken).onSuccess {
                _stageVerses.value = emptyList()
            }
        }
    }

    fun removeRecentRoom(code: String) {
        viewModelScope.launch { prefs.removeRecentRoom(code) }
    }

    fun distanceFromUserKm(room: LiveRoom): Int? {
        val loc = _userLocation.value ?: return null
        if (room.lat == null || room.lng == null) return null
        return distanceKm(loc.first, loc.second, room.lat, room.lng).toInt()
    }

    private suspend fun attachRoom(
        code: String,
        area: String,
        hostFlag: Boolean,
        session: AuthSession
    ) {
        roomObserveJob?.cancel()
        _activeRoomCode.value = code
        _activeRoomArea.value = area
        _isHost.value = hostFlag
        isFirstRoomSnapshot = true
        lastLatestVerseId = null
        prefs.addRecentRoom(code)

        val memberUid = session.uid.ifBlank { prefs.getOrCreateMemberKey() }
        firebase.joinMember(code, memberUid, session.displayName, hostFlag, session.idToken)

        roomObserveJob = viewModelScope.launch {
            firebase.observeRoom(code, session.idToken).collect { snap ->
                if (snap == null) {
                    prefs.removeRecentRoom(code)
                    leaveRoomInternal("Room host dwara remove kar diya gaya hai.")
                    return@collect
                }
                val latestChrono = snap.verses
                val newLatestId = latestChrono.lastOrNull()?.id
                if (!isFirstRoomSnapshot && newLatestId != null && newLatestId != lastLatestVerseId &&
                    !_isHost.value && alertEnabled.value
                ) {
                    playVerseAlert()
                }
                lastLatestVerseId = newLatestId
                isFirstRoomSnapshot = false
                _stageVerses.value = latestChrono.reversed() // Latest verse on TOP
                _members.value = snap.members
                _activeRoomArea.value = snap.room.area
            }
        }
    }

    private suspend fun leaveRoomInternal(message: String) {
        val oldCode = _activeRoomCode.value
        val session = authSession.value
        roomObserveJob?.cancel()
        roomObserveJob = null
        if (oldCode != null && session != null) {
            val memberUid = session.uid.ifBlank { prefs.getOrCreateMemberKey() }
            runCatching { firebase.removeMember(oldCode, memberUid, session.idToken) }
        }
        _activeRoomCode.value = null
        _activeRoomArea.value = ""
        _isHost.value = false
        _stageVerses.value = emptyList()
        _members.value = emptyList()
        lastLatestVerseId = null
        isFirstRoomSnapshot = true
        _statusText.value = message
    }

    private fun playVerseAlert() {
        runCatching {
            val ctx = getApplication<Application>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 80, 60, 80), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                @Suppress("DEPRECATION")
                v.vibrate(longArrayOf(0, 80, 60, 80), -1)
            }
        }
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 180)
        }
    }

    private fun sanitizeCode(input: String): String {
        return input.uppercase().replace(Regex("[^A-Z0-9_-]"), "")
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = Math.PI / 180.0
        val h = sin((lat2 - lat1) * r / 2).pow(2) +
            cos(lat1 * r) * cos(lat2 * r) * sin((lon2 - lon1) * r / 2).pow(2)
        return 12742.0 * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }
}
