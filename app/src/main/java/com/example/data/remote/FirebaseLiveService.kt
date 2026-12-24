package com.example.data.remote

import com.example.data.local.SongEntity
import com.example.data.model.AuthSession
import com.example.data.model.LiveMember
import com.example.data.model.LiveRoom
import com.example.data.model.SongSource
import com.example.data.model.StageVerse
import com.example.data.model.extractSongFirstLetter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Connects directly to the existing Firebase project (`my-hellping`) used by the
 * Soura Reference web app so native Android and web users share the exact same
 * Live Church Rooms, Auth accounts, and Cloud Songs.
 */
class FirebaseLiveService {

    companion object {
        // Configuration imported from the user's attached Soura Reference web app
        private const val API_KEY = "AIzaSyDT1Gl3Z_mLFaY6i0e01TKX3YUtVrplew8"
        private const val DATABASE_URL = "https://my-hellping-default-rtdb.firebaseio.com"
        private const val AUTH_BASE = "https://identitytoolkit.googleapis.com/v1"
        private const val TOKEN_URL = "https://securetoken.googleapis.com/v1/token?key=$API_KEY"
        private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    // region Auth REST API

    suspend fun signInWithEmail(email: String, password: String): Result<AuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("email", email.trim())
                    .put("password", password)
                    .put("returnSecureToken", true)
                val body = postJson("$AUTH_BASE/accounts:signInWithPassword?key=$API_KEY", payload)
                val json = JSONObject(body)
                val idToken = json.optString("idToken")
                val uid = json.optString("localId")
                val refreshToken = json.optString("refreshToken")
                val rawName = json.optString("displayName")
                val name = rawName.ifBlank { email.trim().substringBefore("@").ifBlank { "Host" } }
                AuthSession(
                    uid = uid,
                    displayName = name,
                    email = email.trim(),
                    idToken = idToken,
                    refreshToken = refreshToken,
                    isGuest = false
                )
            }
        }

    suspend fun registerWithEmail(name: String, email: String, password: String): Result<AuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("email", email.trim())
                    .put("password", password)
                    .put("returnSecureToken", true)
                val body = postJson("$AUTH_BASE/accounts:signUp?key=$API_KEY", payload)
                val json = JSONObject(body)
                val idToken = json.optString("idToken")
                val uid = json.optString("localId")
                val refreshToken = json.optString("refreshToken")

                // Update display name in Firebase Auth
                runCatching {
                    val updatePayload = JSONObject()
                        .put("idToken", idToken)
                        .put("displayName", name.trim())
                        .put("returnSecureToken", false)
                    postJson("$AUTH_BASE/accounts:update?key=$API_KEY", updatePayload)
                }

                AuthSession(
                    uid = uid,
                    displayName = name.trim(),
                    email = email.trim(),
                    idToken = idToken,
                    refreshToken = refreshToken,
                    isGuest = false
                )
            }
        }

    suspend fun signInAnonymously(displayName: String): Result<AuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().put("returnSecureToken", true)
                val body = postJson("$AUTH_BASE/accounts:signUp?key=$API_KEY", payload)
                val json = JSONObject(body)
                AuthSession(
                    uid = json.optString("localId"),
                    displayName = displayName.trim().ifBlank { "Member" },
                    email = "",
                    idToken = json.optString("idToken"),
                    refreshToken = json.optString("refreshToken"),
                    isGuest = true
                )
            }
        }

    suspend fun refreshSession(session: AuthSession): Result<AuthSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (session.refreshToken.isBlank()) throw IOException("Missing refresh token")
                val formBody = "grant_type=refresh_token&refresh_token=${session.refreshToken}"
                    .toRequestBody("application/x-www-form-urlencoded".toMediaType())
                val request = Request.Builder().url(TOKEN_URL).post(formBody).build()
                client.newCall(request).execute().use { response ->
                    val text = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IOException("Session expired. Please login again.")
                    }
                    val json = JSONObject(text)
                    session.copy(
                        idToken = json.optString("id_token", session.idToken),
                        refreshToken = json.optString("refresh_token", session.refreshToken),
                        uid = json.optString("user_id", session.uid)
                    )
                }
            }
        }

    fun friendlyAuthError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            msg.contains("EMAIL_EXISTS") -> "Ye email pehle se register hai. Login karein."
            msg.contains("INVALID_EMAIL") -> "Sahi email address likhein."
            msg.contains("WEAK_PASSWORD") -> "Password kam se kam 6 akshar ka rakhein."
            msg.contains("INVALID_LOGIN_CREDENTIALS") || msg.contains("INVALID_PASSWORD") ||
                msg.contains("EMAIL_NOT_FOUND") -> "Email ya password galat hai."
            msg.contains("OPERATION_NOT_ALLOWED") || msg.contains("ADMIN_ONLY_OPERATION") ->
                "Firebase Console mein Anonymous Sign-In enable karein ya Host Login use karein."
            msg.contains("TOO_MANY_ATTEMPTS") -> "Bahut koshish hui. Thodi der baad try karein."
            msg.contains("Unable to resolve host") || msg.contains("timeout", ignoreCase = true) ->
                "Internet connection check karein."
            else -> msg.ifBlank { "Login failed. Dobara try karein." }
        }
    }

    // endregion

    // region Cloud Songs Sync

    suspend fun fetchCloudSongs(idToken: String? = null): Result<List<SongEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = "$DATABASE_URL/songs.json"
            val raw = try {
                getJson("$baseUrl?t=${System.currentTimeMillis()}")
            } catch (e: IOException) {
                val msg = e.message.orEmpty()
                if (!idToken.isNullOrBlank() && (msg.contains("Permission", ignoreCase = true) || msg.contains("401") || msg.contains("403"))) {
                    getJson("$baseUrl?auth=$idToken&t=${System.currentTimeMillis()}")
                } else {
                    throw e
                }
            }
            if (raw.isBlank() || raw == "null") return@runCatching emptyList()
            val list = mutableListOf<SongEntity>()
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    parseCloudSong(obj, list.size)?.let(list::add)
                }
            } else {
                val obj = JSONObject(trimmed)
                val keys = obj.keys()
                var idx = 0
                while (keys.hasNext()) {
                    val key = keys.next()
                    val item = obj.optJSONObject(key) ?: continue
                    parseCloudSong(item, idx)?.let {
                        list.add(it)
                        idx++
                    }
                }
            }
            list
        }
    }

    private fun parseCloudSong(obj: JSONObject, index: Int): SongEntity? {
        val title = obj.optString("title").ifBlank { obj.optString("name") }.trim()
        val lyrics = obj.optString("lyrics").ifBlank { obj.optString("text") }.trim()
        if (title.isBlank() && lyrics.isBlank()) return null
        val rawCat = obj.optString("cat").ifBlank { obj.optString("category") }.trim()
        val cat = when {
            rawCat.equals("Sanenken", ignoreCase = true) -> "Sanenken"
            rawCat.equals("Special", ignoreCase = true) -> "Special"
            else -> "Songs"
        }
        val finalTitle = title.ifBlank { "Song No.${349 + index + 1}" }
        return SongEntity(
            id = 100000 + index,
            title = finalTitle,
            category = cat,
            lyrics = lyrics,
            firstLetter = extractSongFirstLetter(lyrics),
            isFavorite = false,
            source = SongSource.FIREBASE.value
        )
    }

    // endregion

    // region Live Rooms RTDB API

    fun observeActiveRooms(idToken: String?): Flow<Result<List<LiveRoom>>> = flow {
        while (currentCoroutineContext().isActive) {
            val res = runCatching { fetchActiveRooms(idToken) }
            emit(res)
            delay(4500L)
        }
    }.flowOn(Dispatchers.IO)

    suspend fun fetchActiveRooms(idToken: String?): List<LiveRoom> = withContext(Dispatchers.IO) {
        val raw = getJson(authUrl("$DATABASE_URL/rooms.json", idToken))
        if (raw.isBlank() || raw == "null") return@withContext emptyList()
        val obj = JSONObject(raw)
        val now = System.currentTimeMillis()
        val maxAge = 24L * 60L * 60L * 1000L
        val result = mutableListOf<LiveRoom>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val code = keys.next()
            val roomObj = obj.optJSONObject(code) ?: continue
            val createdAt = roomObj.optLong("createdAt", 0L)
            val updatedAt = roomObj.optLong("updatedAt", createdAt)
            if (updatedAt > 0L && (now - updatedAt) > maxAge) continue
            val membersObj = roomObj.optJSONObject("members")
            val memberCount = membersObj?.length() ?: 0
            val stageItems = parseStageItems(roomObj.optJSONObject("stage"))
            result.add(
                LiveRoom(
                    code = code,
                    uid = roomObj.optString("uid"),
                    host = roomObj.optString("host", "Host"),
                    area = roomObj.optString("area", "other"),
                    lat = if (roomObj.has("lat") && !roomObj.isNull("lat")) roomObj.optDouble("lat") else null,
                    lng = if (roomObj.has("lng") && !roomObj.isNull("lng")) roomObj.optDouble("lng") else null,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                    memberCount = memberCount,
                    latestVerse = stageItems.lastOrNull()?.text
                )
            )
        }
        result.sortedByDescending { it.updatedAt }
    }

    suspend fun fetchRoomDetail(code: String, idToken: String?): Result<RoomSnapshot?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = getJson(authUrl("$DATABASE_URL/rooms/$code.json", idToken))
                if (raw.isBlank() || raw == "null") return@runCatching null
                parseRoomSnapshot(code, JSONObject(raw))
            }
        }

    fun observeRoom(code: String, idToken: String?): Flow<RoomSnapshot?> = flow {
        while (currentCoroutineContext().isActive) {
            val snap = runCatching {
                val raw = getJson(authUrl("$DATABASE_URL/rooms/$code.json", idToken))
                if (raw.isBlank() || raw == "null") null
                else parseRoomSnapshot(code, JSONObject(raw))
            }
            if (snap.isSuccess) emit(snap.getOrNull())
            delay(2000L)
        }
    }.flowOn(Dispatchers.IO)

    suspend fun createRoom(
        code: String,
        session: AuthSession,
        area: String,
        lat: Double?,
        lng: Double?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = fetchRoomDetail(code, session.idToken).getOrNull()
            if (existing != null && existing.room.uid.isNotBlank() && existing.room.uid != session.uid) {
                throw IOException("Ye room code pehle se kisi aur host ka hai. Naya code rakhein.")
            }
            val now = System.currentTimeMillis()
            val payload = JSONObject()
                .put("uid", session.uid)
                .put("host", session.displayName.take(30))
                .put("area", area)
                .put("createdAt", existing?.room?.createdAt?.takeIf { it > 0 } ?: now)
                .put("updatedAt", now)
            if (lat != null && lng != null) {
                payload.put("lat", lat).put("lng", lng)
            } else {
                payload.put("lat", JSONObject.NULL).put("lng", JSONObject.NULL)
            }
            if (existing != null && existing.verses.isNotEmpty()) {
                payload.put("stage", buildStageJson(existing.verses, session.uid, now))
            }
            putJson(authUrl("$DATABASE_URL/rooms/$code.json", session.idToken), payload)
            Unit
        }
    }

    suspend fun deleteRoom(code: String, idToken: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                deleteUrl(authUrl("$DATABASE_URL/rooms/$code.json", idToken))
                Unit
            }
        }

    suspend fun joinMember(
        code: String,
        memberUid: String,
        name: String,
        isHost: Boolean,
        idToken: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("name", name.take(30))
                .put("role", if (isHost) "speaker" else "member")
                .put("joinedAt", System.currentTimeMillis())
            putJson(authUrl("$DATABASE_URL/rooms/$code/members/$memberUid.json", idToken), payload)
            Unit
        }
    }

    suspend fun removeMember(code: String, memberUid: String, idToken: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                deleteUrl(authUrl("$DATABASE_URL/rooms/$code/members/$memberUid.json", idToken))
                Unit
            }
        }

    suspend fun saveStageVerses(
        code: String,
        verses: List<StageVerse>,
        byUid: String,
        idToken: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val stageObj = buildStageJson(verses, byUid, now)
            putJson(authUrl("$DATABASE_URL/rooms/$code/stage.json", idToken), stageObj)
            putJsonRaw(authUrl("$DATABASE_URL/rooms/$code/updatedAt.json", idToken), now.toString())
            Unit
        }
    }

    // endregion

    // region Helpers

    data class RoomSnapshot(
        val room: LiveRoom,
        val verses: List<StageVerse>,
        val members: List<LiveMember>
    )

    private fun parseRoomSnapshot(code: String, obj: JSONObject): RoomSnapshot {
        val verses = parseStageItems(obj.optJSONObject("stage"))
        val members = mutableListOf<LiveMember>()
        val memObj = obj.optJSONObject("members")
        if (memObj != null) {
            val keys = memObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val m = memObj.optJSONObject(k) ?: continue
                members.add(
                    LiveMember(
                        uid = k,
                        name = m.optString("name", "Member"),
                        role = m.optString("role", "member"),
                        joinedAt = m.optLong("joinedAt", 0L)
                    )
                )
            }
        }
        val room = LiveRoom(
            code = code,
            uid = obj.optString("uid"),
            host = obj.optString("host", "Host"),
            area = obj.optString("area", "other"),
            lat = if (obj.has("lat") && !obj.isNull("lat")) obj.optDouble("lat") else null,
            lng = if (obj.has("lng") && !obj.isNull("lng")) obj.optDouble("lng") else null,
            createdAt = obj.optLong("createdAt", 0L),
            updatedAt = obj.optLong("updatedAt", 0L),
            memberCount = members.size,
            latestVerse = verses.lastOrNull()?.text
        )
        val sortedMembers = members.sortedWith(
            compareByDescending<LiveMember> { it.role == "speaker" }
                .thenBy { it.name.lowercase() }
        )
        return RoomSnapshot(room = room, verses = verses, members = sortedMembers)
    }

    private fun parseStageItems(stageObj: JSONObject?): List<StageVerse> {
        if (stageObj == null) return emptyList()
        val list = mutableListOf<StageVerse>()
        if (stageObj.has("items") && !stageObj.isNull("items")) {
            val rawItems = stageObj.get("items")
            when (rawItems) {
                is JSONArray -> {
                    for (i in 0 until rawItems.length()) {
                        val entry = rawItems.optJSONObject(i) ?: continue
                        val txt = entry.optString("text").trim()
                        if (txt.isNotEmpty()) {
                            list.add(
                                StageVerse(
                                    id = entry.optString("id", "v_$i"),
                                    text = txt,
                                    updatedAt = if (entry.has("updatedAt") && !entry.isNull("updatedAt"))
                                        entry.optLong("updatedAt") else null
                                )
                            )
                        }
                    }
                }
                is JSONObject -> {
                    val keys = rawItems.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val entry = rawItems.optJSONObject(k) ?: continue
                        val txt = entry.optString("text").trim()
                        if (txt.isNotEmpty()) {
                            list.add(
                                StageVerse(
                                    id = entry.optString("id", k),
                                    text = txt,
                                    updatedAt = if (entry.has("updatedAt") && !entry.isNull("updatedAt"))
                                        entry.optLong("updatedAt") else null
                                )
                            )
                        }
                    }
                }
            }
        } else if (stageObj.has("text") && !stageObj.isNull("text")) {
            val txt = stageObj.optString("text").trim()
            if (txt.isNotEmpty()) {
                list.add(
                    StageVerse(
                        id = "legacy_1",
                        text = txt,
                        updatedAt = if (stageObj.has("updatedAt")) stageObj.optLong("updatedAt") else null
                    )
                )
            }
        }
        return list
    }

    private fun buildStageJson(verses: List<StageVerse>, byUid: String, now: Long): JSONObject {
        val arr = JSONArray()
        verses.forEach { v ->
            arr.put(
                JSONObject()
                    .put("id", v.id)
                    .put("text", v.text)
                    .put("updatedAt", v.updatedAt ?: now)
            )
        }
        return JSONObject()
            .put("items", arr)
            .put("updatedAt", now)
            .put("by", byUid)
    }

    private fun authUrl(base: String, idToken: String?): String {
        return if (!idToken.isNullOrBlank()) "$base?auth=$idToken" else base
    }

    private fun getJson(url: String): String {
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractError(body, "HTTP ${response.code}"))
            }
            return body
        }
    }

    private fun postJson(url: String, payload: JSONObject): String {
        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(JSON_TYPE))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractError(body, "HTTP ${response.code}"))
            }
            return body
        }
    }

    private fun putJson(url: String, payload: JSONObject): String {
        return putJsonRaw(url, payload.toString())
    }

    private fun putJsonRaw(url: String, rawJson: String): String {
        val request = Request.Builder()
            .url(url)
            .put(rawJson.toRequestBody(JSON_TYPE))
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractError(body, "HTTP ${response.code}"))
            }
            return body
        }
    }

    private fun deleteUrl(url: String) {
        val request = Request.Builder().url(url).delete().build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractError(body, "HTTP ${response.code}"))
            }
        }
    }

    private fun extractError(body: String, fallback: String): String {
        return runCatching {
            val json = JSONObject(body)
            val err = json.opt("error")
            when (err) {
                is JSONObject -> err.optString("message", fallback)
                is String -> err
                else -> fallback
            }
        }.getOrDefault(fallback)
    }

    // endregion
}
