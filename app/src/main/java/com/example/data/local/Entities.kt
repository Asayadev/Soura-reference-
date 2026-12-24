package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val category: String,
    val lyrics: String,
    val firstLetter: String,
    val isFavorite: Boolean = false,
    val source: String = "bundled"
)

@Entity(tableName = "readings")
data class ReadingEntity(
    @PrimaryKey val id: Int,
    val page: String,
    val no: String,
    val date: String,
    val month: String,
    val occasion: String,
    val itemsJson: String
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val updatedAt: Long
)
