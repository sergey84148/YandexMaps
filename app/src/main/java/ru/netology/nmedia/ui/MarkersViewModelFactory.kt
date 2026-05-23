package ru.netology.nmedia.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.netology.nmedia.ui.data.repository.MarkerRepository

class MarkersViewModelFactory(
    private val repository: MarkerRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MarkersViewModel::class.java)) {
            return MarkersViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}