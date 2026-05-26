package ru.netology.nmedia.ui.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "markers")
data class MarkerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val description: String,
    val zoom: Float = 15f,
    val createdAt: Long = System.currentTimeMillis()
)