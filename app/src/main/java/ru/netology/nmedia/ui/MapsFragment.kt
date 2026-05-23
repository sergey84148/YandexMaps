package ru.netology.nmedia.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.yandex.mapkit.Animation
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.Map
import com.yandex.mapkit.map.MapObjectTapListener
import com.yandex.mapkit.mapview.MapView
import kotlinx.coroutines.launch
import ru.netology.nmedia.R
import ru.netology.nmedia.databinding.FragmentMapsBinding
import ru.netology.nmedia.ui.data.database.AppDatabase
import ru.netology.nmedia.ui.data.database.MarkerEntity
import ru.netology.nmedia.ui.data.repository.MarkerRepositoryImpl

class MapsFragment : Fragment() {

    private var _binding: FragmentMapsBinding? = null
    private val binding get() = _binding!!

    private lateinit var mapView: MapView
    private lateinit var yandexMap: Map

    private val viewModel: MarkersViewModel by viewModels {
        val database = AppDatabase.getDatabase(requireContext())
        val repository = MarkerRepositoryImpl(database.markerDao())
        MarkersViewModelFactory(repository)
    }

    // Слушатель кликов по карте
    private val mapTapListener = MapObjectTapListener { _, point ->
        Toast.makeText(requireContext(), "Добавление маркера...", Toast.LENGTH_SHORT).show()

        val dialog = AddEditMarkerDialogFragment.newInstance(point.latitude, point.longitude)
        dialog.show(childFragmentManager, "AddMarkerDialog")
        true
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mapView = binding.map
        yandexMap = mapView.mapWindow.map

        subscribeToLifecycle()
        setupMapClick()
        setupButtons()
        loadMarkers()
    }

    private fun setupMapClick() {
        yandexMap.mapObjects.addTapListener(mapTapListener)
    }

    private fun setupButtons() {
        binding.zoomInButton.setOnClickListener { zoomIn() }
        binding.zoomOutButton.setOnClickListener { zoomOut() }
        binding.showMarkersButton.setOnClickListener {
            findNavController().navigate(R.id.markersListFragment)
        }
    }

    private fun zoomIn() {
        val pos = yandexMap.cameraPosition
        yandexMap.move(
            CameraPosition(pos.target, pos.zoom + 1f, pos.azimuth, pos.tilt),
            Animation(Animation.Type.SMOOTH, 0.5f),
            null
        )
    }

    private fun zoomOut() {
        val pos = yandexMap.cameraPosition
        yandexMap.move(
            CameraPosition(pos.target, pos.zoom - 1f, pos.azimuth, pos.tilt),
            Animation(Animation.Type.SMOOTH, 0.5f),
            null
        )
    }

    private fun loadMarkers() {
        lifecycleScope.launch {
            viewModel.markers.collect { markers: List<MarkerEntity> ->
                addMarkersToMap(markers)
            }
        }
    }

    private fun addMarkersToMap(markers: List<MarkerEntity>) {
        yandexMap.mapObjects.clear()

        yandexMap.mapObjects.addTapListener(mapTapListener)

        markers.forEach { marker ->
            val point = Point(marker.latitude, marker.longitude)
            @Suppress("DEPRECATION")
            val placemark = yandexMap.mapObjects.addPlacemark(point)
            placemark.userData = marker.id
        }
    }

    private fun subscribeToLifecycle() {
        viewLifecycleOwner.lifecycle.addObserver(object : LifecycleEventObserver {
            override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        MapKitFactory.getInstance().onStart()
                        mapView.onStart()
                    }
                    Lifecycle.Event.ON_STOP -> {
                        mapView.onStop()
                        MapKitFactory.getInstance().onStop()
                    }
                    else -> {}
                }
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}