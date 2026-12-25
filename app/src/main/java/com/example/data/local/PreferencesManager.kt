package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AuthSession
import com.example.data.model.OwnerProfile
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "soura_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SONG_FONT_SP = floatPreferencesKey("song_font_sp")
        val READING_FONT_SP = floatPreferencesKey("reading_font_sp")
        val TEXT_BOLD_ENABLED = booleanPreferencesKey("text_bold_enabled")
        val STAGE_FONT_SP = floatPreferencesKey("stage_font_sp")
        val STAGE_ALERT_ENABLED = booleanPreferencesKey("stage_alert_enabled")
        val OWNER_AHIMAN = stringPreferencesKey("owner_ahiman")
        val OWNER_RANUKKUN = stringPreferencesKey("owner_ranukkun")
        val OWNER_PALLIN = stringPreferencesKey("owner_pallin")
        val SHEETS_URL = stringPreferencesKey("sheets_url")
        val LAST_SYNC_TEXT = stringPreferencesKey("last_sync_text")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
        val HAS_REGISTERED = booleanPreferencesKey("has_registered")
        val LAST_EMAIL = stringPreferencesKey("last_email")
        val GUEST_NAME = stringPreferencesKey("guest_name")
        val RECENT_ROOMS = stringPreferencesKey("recent_rooms")
        val MEMBER_KEY = stringPreferencesKey("member_key")
        val AUTH_UID = stringPreferencesKey("auth_uid")
        val AUTH_NAME = stringPreferencesKey("auth_name")
        val AUTH_EMAIL = stringPreferencesKey("auth_email")
        val AUTH_ID_TOKEN = stringPreferencesKey("auth_id_token")
        val AUTH_REFRESH_TOKEN = stringPreferencesKey("auth_refresh_token")
        val AUTH_IS_GUEST = booleanPreferencesKey("auth_is_guest")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { p ->
        runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    val songFontSp: Flow<Float> = context.dataStore.data.map { p -> p[Keys.SONG_FONT_SP] ?: 16f }
    val readingFontSp: Flow<Float> = context.dataStore.data.map { p -> p[Keys.READING_FONT_SP] ?: 14.5f }
    val isTextBold: Flow<Boolean> = context.dataStore.data.map { p -> p[Keys.TEXT_BOLD_ENABLED] ?: false }
    val stageFontSp: Flow<Float> = context.dataStore.data.map { p -> p[Keys.STAGE_FONT_SP] ?: 17f }
    val stageAlertEnabled: Flow<Boolean> = context.dataStore.data.map { p -> p[Keys.STAGE_ALERT_ENABLED] ?: true }
    val hasRegistered: Flow<Boolean> = context.dataStore.data.map { p -> p[Keys.HAS_REGISTERED] ?: false }
    val lastEmail: Flow<String> = context.dataStore.data.map { p -> p[Keys.LAST_EMAIL].orEmpty() }
    val guestName: Flow<String> = context.dataStore.data.map { p -> p[Keys.GUEST_NAME].orEmpty() }
    val sheetsUrl: Flow<String> = context.dataStore.data.map { p -> p[Keys.SHEETS_URL].orEmpty() }
    val lastSyncText: Flow<String> = context.dataStore.data.map { p -> p[Keys.LAST_SYNC_TEXT].orEmpty() }
    val lastSyncTime: Flow<Long> = context.dataStore.data.map { p -> p[Keys.LAST_SYNC_TIME] ?: 0L }

    val ownerProfile: Flow<OwnerProfile> = context.dataStore.data.map { p ->
        OwnerProfile(
            ahiman = p[Keys.OWNER_AHIMAN].orEmpty(),
            ranukkun = p[Keys.OWNER_RANUKKUN].orEmpty(),
            pallin = p[Keys.OWNER_PALLIN].orEmpty()
        )
    }

    val recentRooms: Flow<List<String>> = context.dataStore.data.map { p ->
        p[Keys.RECENT_ROOMS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.length >= 4 }
            .orEmpty()
    }

    val authSession: Flow<AuthSession?> = context.dataStore.data.map { p ->
        val uid = p[Keys.AUTH_UID].orEmpty()
        val name = p[Keys.AUTH_NAME].orEmpty()
        if (uid.isBlank() || name.isBlank()) null
        else AuthSession(
            uid = uid,
            displayName = name,
            email = p[Keys.AUTH_EMAIL].orEmpty(),
            idToken = p[Keys.AUTH_ID_TOKEN].orEmpty(),
            refreshToken = p[Keys.AUTH_REFRESH_TOKEN].orEmpty(),
            isGuest = p[Keys.AUTH_IS_GUEST] ?: false
        )
    }

    suspend fun getOrCreateMemberKey(): String {
        val current = context.dataStore.data.first()[Keys.MEMBER_KEY]
        if (!current.isNullOrBlank()) return current
        val created = "m_" + UUID.randomUUID().toString().replace("-", "").take(8)
        context.dataStore.edit { it[Keys.MEMBER_KEY] = created }
        return created
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSongFontSp(sp: Float) {
        context.dataStore.edit { it[Keys.SONG_FONT_SP] = sp.coerceIn(13f, 26f) }
    }

    suspend fun setReadingFontSp(sp: Float) {
        context.dataStore.edit { it[Keys.READING_FONT_SP] = sp.coerceIn(12f, 24f) }
    }

    suspend fun setTextBoldEnabled(bold: Boolean) {
        context.dataStore.edit { it[Keys.TEXT_BOLD_ENABLED] = bold }
    }

    suspend fun setStageFontSp(sp: Float) {
        context.dataStore.edit { it[Keys.STAGE_FONT_SP] = sp.coerceIn(13f, 30f) }
    }

    suspend fun setStageAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STAGE_ALERT_ENABLED] = enabled }
    }

    suspend fun setOwnerProfile(profile: OwnerProfile) {
        context.dataStore.edit {
            it[Keys.OWNER_AHIMAN] = profile.ahiman
            it[Keys.OWNER_RANUKKUN] = profile.ranukkun
            it[Keys.OWNER_PALLIN] = profile.pallin
        }
    }

    suspend fun setSheetsUrl(url: String) {
        context.dataStore.edit { it[Keys.SHEETS_URL] = url.trim() }
    }

    suspend fun setLastSync(summary: String) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC_TEXT] = summary
            it[Keys.LAST_SYNC_TIME] = System.currentTimeMillis()
        }
    }

    suspend fun setHasRegistered(registered: Boolean, email: String? = null) {
        context.dataStore.edit {
            it[Keys.HAS_REGISTERED] = registered
            if (!email.isNullOrBlank()) it[Keys.LAST_EMAIL] = email.trim()
        }
    }

    suspend fun setGuestName(name: String) {
        context.dataStore.edit { it[Keys.GUEST_NAME] = name.trim() }
    }

    suspend fun saveAuthSession(session: AuthSession?) {
        context.dataStore.edit {
            if (session == null) {
                it.remove(Keys.AUTH_UID)
                it.remove(Keys.AUTH_NAME)
                it.remove(Keys.AUTH_EMAIL)
                it.remove(Keys.AUTH_ID_TOKEN)
                it.remove(Keys.AUTH_REFRESH_TOKEN)
                it.remove(Keys.AUTH_IS_GUEST)
            } else {
                it[Keys.AUTH_UID] = session.uid
                it[Keys.AUTH_NAME] = session.displayName
                it[Keys.AUTH_EMAIL] = session.email
                it[Keys.AUTH_ID_TOKEN] = session.idToken
                it[Keys.AUTH_REFRESH_TOKEN] = session.refreshToken
                it[Keys.AUTH_IS_GUEST] = session.isGuest
                if (!session.isGuest && session.email.isNotBlank()) {
                    it[Keys.HAS_REGISTERED] = true
                    it[Keys.LAST_EMAIL] = session.email
                }
            }
        }
    }

    suspend fun addRecentRoom(code: String) {
        val clean = code.uppercase().trim()
        if (clean.length < 4) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_ROOMS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.length >= 4 && it != clean }
                .orEmpty()
            prefs[Keys.RECENT_ROOMS] = (listOf(clean) + current).take(5).joinToString(",")
        }
    }

    suspend fun removeRecentRoom(code: String) {
        context.dataStore.edit { prefs ->
            val next = prefs[Keys.RECENT_ROOMS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.length >= 4 && it != code }
                .orEmpty()
            prefs[Keys.RECENT_ROOMS] = next.joinToString(",")
        }
    }
}
