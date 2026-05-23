package ru.netology.nmedia.ui.data.repository

import kotlinx.coroutines.flow.Flow
import ru.netology.nmedia.ui.data.database.MarkerEntity

interface MarkerRepository {
    fun getAllMarkers(): Flow<List<MarkerEntity>>
    suspend fun getMarkerById(id: Long): MarkerEntity?
    suspend fun saveMarker(marker: MarkerEntity)
    suspend fun updateMarker(marker: MarkerEntity)
    suspend fun deleteMarker(marker: MarkerEntity)
}