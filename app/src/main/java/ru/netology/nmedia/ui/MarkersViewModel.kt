package ru.netology.nmedia.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.netology.nmedia.ui.data.database.MarkerEntity
import ru.netology.nmedia.ui.data.repository.MarkerRepository

class MarkersViewModel(
    private val repository: MarkerRepository
) : ViewModel() {

    val markers = repository.getAllMarkers()

    private val _navigateToMap = MutableLiveData<MarkerEntity?>()
    val navigateToMap: LiveData<MarkerEntity?> = _navigateToMap

    private val _moveToMarker = MutableLiveData<Triple<Double, Double, Float>>()
    val moveToMarker: LiveData<Triple<Double, Double, Float>> = _moveToMarker

    fun saveMarker(marker: MarkerEntity) {
        viewModelScope.launch {
            if (marker.id == 0L) {
                repository.saveMarker(marker)
            } else {
                repository.updateMarker(marker)
            }
        }
    }

    fun deleteMarker(marker: MarkerEntity) {
        viewModelScope.launch {
            repository.deleteMarker(marker)
        }
    }

    fun navigateToMap(marker: MarkerEntity) {
        _navigateToMap.value = marker
    }

    fun onMapNavigated() {
        _navigateToMap.value = null
    }

    fun moveToMarker(lat: Double, lon: Double, zoom: Float) {
        _moveToMarker.value = Triple(lat, lon, zoom)
    }

    fun onMarkerMoved() {
        _moveToMarker.value = null
    }
}