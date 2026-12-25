package com.example.data.model

import androidx.compose.runtime.Immutable

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

enum class SongSource(val value: String) {
    BUNDLED("bundled"),
    FIREBASE("firebase"),
    SHEETS("sheets")
}

@Immutable
data class SongItem(
    val id: Int,
    val title: String,
    val category: String,
    val lyrics: String,
    val firstLetter: String,
    val isFavorite: Boolean = false,
    val source: String = SongSource.BUNDLED.value
) {
    val firstLine: String = lyrics.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()

    val isNew: Boolean
        get() = source != SongSource.BUNDLED.value || id >= 100000
}

@Immutable
data class ReadingItem(
    val type: String, // "P.", "B.", "T.", "-", "ORUB ULLI"
    val ref: String,
    val rb: String,
    val h: String,
    val pr: String,
    val theme: String
)

@Immutable
data class ReadingEntry(
    val id: Int,
    val page: String,
    val no: String,
    val date: String,
    val month: String,
    val occasion: String,
    val items: List<ReadingItem>
) {
    val isSpecial: Boolean
        get() = no.equals("Special", ignoreCase = true) || occasion.isNotBlank()
}

@Immutable
data class BibleBook(
    val index: Int,
    val name: String,
    val testament: String,
    val chapters: List<Int>
)

@Immutable
data class UserNote(
    val id: Long = 0L,
    val text: String,
    val updatedAt: Long
)

data class OwnerProfile(
    val ahiman: String = "",
    val ranukkun: String = "",
    val pallin: String = ""
)

@Immutable
data class HolidayItem(
    val date: String,
    val occasion: String
)

@Immutable
data class ScheduleRow(
    val time: String,
    val activity: String
)

@Immutable
data class ScheduleGroup(
    val title: String,
    val rows: List<ScheduleRow>
)

@Immutable
data class AuthSession(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val idToken: String = "",
    val refreshToken: String = "",
    val isGuest: Boolean = false
) {
    val isLoggedIn: Boolean get() = uid.isNotBlank() && displayName.isNotBlank()
}

@Immutable
data class StageVerse(
    val id: String,
    val text: String,
    val updatedAt: Long? = null
)

@Immutable
data class LiveMember(
    val uid: String,
    val name: String,
    val role: String, // "speaker" | "member"
    val joinedAt: Long = 0L
)

@Immutable
data class LiveRoom(
    val code: String,
    val uid: String,
    val host: String,
    val area: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val memberCount: Int = 0,
    val latestVerse: String? = null
)

sealed interface SyncState {
    data object Idle : SyncState
    data class Syncing(val message: String) : SyncState
    data class Success(val message: String) : SyncState
    data class Error(val message: String) : SyncState
}

object StaticChurchData {
    val holidays2027 = listOf(
        HolidayItem("01.01.2027", "Tabme Dinna"),
        HolidayItem("16.02.2027", "Kanuduai a Ganutul Anayem Dinna"),
        HolidayItem("20-22.02.2027", "Surda Soba"),
        HolidayItem("21.03.2027", "Sindikar Abduran"),
        HolidayItem("26.03.2027", "Bangsa Suklaran"),
        HolidayItem("28.03.2027", "Jisun a Yanarmeng"),
        HolidayItem("07.05.2027", "Pentecost a Susuna Dinna"),
        HolidayItem("16.05.2027", "Pentecost Asu' Dinna"),
        HolidayItem("25.12.2027", "Jisun a Karudkud Dinna"),
        HolidayItem("31.12.2027", "Minhuman Asu' Dinna")
    )

    val schedule2027 = listOf(
        ScheduleGroup(
            "PASIJANJI A ROYONG",
            listOf(
                ScheduleRow("07:30 - 08:00 AM", "Kaninkinan"),
                ScheduleRow("08:00 - 08:30 AM", "Hanangan"),
                ScheduleRow("08:30 AM -", "Osidkenan do sitta garberan")
            )
        ),
        ScheduleGroup(
            "BUHANGANJI A ROYONG",
            listOf(
                ScheduleRow("09:00 - 09:40 AM", "Kaninkinan"),
                ScheduleRow("09:40 - 10:00 AM", "Ganangkilan a susunan"),
                ScheduleRow("10:00 - 10:30 AM", "Hanangan"),
                ScheduleRow("10:30 - 10:40 AM", "Garsileban do sanensenan"),
                ScheduleRow("10:40 - 11:00 AM", "Ganadlam beranji do garberan"),
                ScheduleRow("11:00 - 12:00 PM", "Murda hanangan"),
                ScheduleRow("12:00 PM -", "Osidkenan do sitta garberan")
            )
        ),
        ScheduleGroup(
            "TONANANJI A ROYONG",
            listOf(
                ScheduleRow("01:00 - 02:00 PM", "Kaninkenan"),
                ScheduleRow("02:00 - 02:05 PM", "Ganangkilan asusunan"),
                ScheduleRow("02:05 - 02:15 PM", "Garsileban do sanensenan"),
                ScheduleRow("02:15 - 03:00 PM", "Hanangan"),
                ScheduleRow("03:00 PM -", "Osidkenan do sitta garberan")
            )
        )
    )

    val roomAreas = listOf(
        "ALL" to "All Areas",
        "nuagada" to "Nuagada",
        "luhangar" to "Luhangar",
        "muri" to "Muri",
        "tarmangda" to "Tarmangda",
        "kambara" to "Kambara",
        "khajuripada" to "Khajuripada",
        "paralakhemundi" to "Paralakhemundi",
        "berhampur" to "Berhampur"
    )

    val months = listOf(
        "all" to "All 2027",
        "01" to "Jan", "02" to "Feb", "03" to "Mar", "04" to "Apr",
        "05" to "May", "06" to "Jun", "07" to "Jul", "08" to "Aug",
        "09" to "Sep", "10" to "Oct", "11" to "Nov", "12" to "Dec"
    )

    val royongNames = mapOf(
        "P." to "Pasijanji a Royong",
        "B." to "Buhanganji a Royong",
        "T." to "Tonananji a Royong"
    )
}

private val SONG_LEADING_PREFIX_REGEX = Regex("^(?:[lI]?\\d+[.)\\-\\s]+|[•\\-*\\s]+)")

fun extractSongFirstLetter(lyrics: String): String {
    val firstLine = lyrics.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    val cleaned = firstLine.replace(SONG_LEADING_PREFIX_REGEX, "").trim()
    val letter = cleaned.firstOrNull { it in 'a'..'z' || it in 'A'..'Z' }
    return letter?.uppercaseChar()?.toString() ?: "#"
}
