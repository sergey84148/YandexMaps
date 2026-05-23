package ru.netology.nmedia.ui.data.repository

import kotlinx.coroutines.flow.Flow
import ru.netology.nmedia.ui.data.database.MarkerDao
import ru.netology.nmedia.ui.data.database.MarkerEntity

class MarkerRepositoryImpl(
    private val markerDao: MarkerDao
) : MarkerRepository {

    override fun getAllMarkers(): Flow<List<MarkerEntity>> =
        markerDao.getAllMarkers()

    override suspend fun getMarkerById(id: Long): MarkerEntity? =
        markerDao.getMarkerById(id)

    override suspend fun saveMarker(marker: MarkerEntity) =
        markerDao.insertMarker(marker)

    override suspend fun updateMarker(marker: MarkerEntity) =
        markerDao.updateMarker(marker)

    override suspend fun deleteMarker(marker: MarkerEntity) =
        markerDao.deleteMarker(marker)
}