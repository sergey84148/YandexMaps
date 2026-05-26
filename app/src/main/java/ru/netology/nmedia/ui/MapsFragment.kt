package ru.netology.nmedia.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.yandex.mapkit.Animation
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.location.Location
import com.yandex.mapkit.location.LocationListener
import com.yandex.mapkit.location.LocationStatus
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
import java.util.Locale

class MapsFragment : Fragment() {

    private var _binding: FragmentMapsBinding? = null
    private val binding get() = _binding!!

    private lateinit var mapView: MapView
    private lateinit var yandexMap: Map
    private var currentLocation: Point? = null

    companion object {
        private const val TAG = "MapsFragment"
    }

    private val viewModel: MarkersViewModel by viewModels {
        val database = AppDatabase.getDatabase(requireContext())
        val repository = MarkerRepositoryImpl(database.markerDao())
        MarkersViewModelFactory(repository)
    }

    private val mapTapListener = MapObjectTapListener { _, point ->
        val currentZoom = yandexMap.cameraPosition.zoom
        val dialog = AddEditMarkerDialogFragment.newInstance(point.latitude, point.longitude, currentZoom)
        dialog.show(childFragmentManager, "AddMarkerDialog")
        true
    }

    private val cities = mapOf(
        "москва" to Point(55.751244, 37.618423),
        "санкт-петербург" to Point(59.938732, 30.316229),
        "воронеж" to Point(51.660487, 39.200294),
        "казань" to Point(55.796127, 49.106405),
        "екатеринбург" to Point(56.838002, 60.597295),
        "новосибирск" to Point(55.030199, 82.920430),
        "сочи" to Point(43.585455, 39.723154),
        "нижний новгород" to Point(56.296503, 43.936057),
        "ростов-на-дону" to Point(47.222078, 39.720358),
        "волгоград" to Point(48.707103, 44.516939),
        "красноярск" to Point(56.009686, 92.852562),
        "пермь" to Point(58.010415, 56.229443),
        "уфа" to Point(54.738762, 55.972055),
        "челябинск" to Point(55.164442, 61.436843),
        "омск" to Point(54.988480, 73.324236),
        "самара" to Point(53.241504, 50.221245)
    )

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            enableUserLocation()
        } else {
            Toast.makeText(requireContext(), "Разрешение на геолокацию не получено", Toast.LENGTH_LONG).show()
        }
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
        setupSearch()
        loadMarkers()
        observeNavigation()
        observeMoveToMarker()
        checkLocationPermission()
    }

    private fun setupMapClick() {
        yandexMap.mapObjects.addTapListener(mapTapListener)
    }

    private fun setupButtons() {
        binding.zoomInButton.setOnClickListener { zoomIn() }
        binding.zoomOutButton.setOnClickListener { zoomOut() }

        binding.addMarkerButton.setOnClickListener {
            val centerPoint = yandexMap.cameraPosition.target
            val currentZoom = yandexMap.cameraPosition.zoom
            val dialog = AddEditMarkerDialogFragment.newInstance(centerPoint.latitude, centerPoint.longitude, currentZoom)
            dialog.show(childFragmentManager, "AddMarkerDialog")
        }

        binding.myLocationButton.setOnClickListener {
            moveToMyLocation()
        }
    }

    private fun setupSearch() {
        binding.searchButton.setOnClickListener {
            performSearch()
        }

        binding.searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else {
                false
            }
        }
    }

    private fun performSearch() {
        val query = binding.searchEditText.text.toString().trim().lowercase()
        if (query.isEmpty()) {
            Toast.makeText(requireContext(), "Введите название города", Toast.LENGTH_SHORT).show()
            return
        }

        hideKeyboard()

        val point = cities[query]

        if (point != null) {
            moveToMarker(point, yandexMap.cameraPosition.zoom)
            val cityName = query.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            Toast.makeText(requireContext(), "Найдено: $cityName", Toast.LENGTH_SHORT).show()
        } else {
            val found = cities.entries.find { it.key.contains(query) }
            if (found != null) {
                moveToMarker(found.value, yandexMap.cameraPosition.zoom)
                val cityName = found.key.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                Toast.makeText(requireContext(), "Найдено: $cityName", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Город не найден. Доступны: Москва, СПб, Воронеж и др.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(InputMethodManager::class.java)
        imm?.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
    }

    private fun checkLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED -> {
                enableUserLocation()
            }
            else -> {
                locationPermissionRequest.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    private fun enableUserLocation() {
        try {
            val userLocationLayer = MapKitFactory.getInstance().createUserLocationLayer(mapView.mapWindow)
            userLocationLayer.isVisible = true
            userLocationLayer.isHeadingModeActive = true

            val locationManager = MapKitFactory.getInstance().createLocationManager()
            locationManager.requestSingleUpdate(object : LocationListener {
                override fun onLocationUpdated(location: Location) {
                    currentLocation = Point(location.position.latitude, location.position.longitude)
                }

                override fun onLocationStatusUpdated(locationStatus: LocationStatus) {}
            })
        } catch (e: SecurityException) {
            Toast.makeText(requireContext(), "Ошибка доступа к геолокации", Toast.LENGTH_SHORT).show()
        }
    }

    private fun moveToMyLocation() {
        if (currentLocation != null) {
            moveToMarker(currentLocation!!, yandexMap.cameraPosition.zoom)
            Toast.makeText(requireContext(), "Переход к вашему местоположению", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(requireContext(), "Определение местоположения...", Toast.LENGTH_SHORT).show()
            try {
                val locationManager = MapKitFactory.getInstance().createLocationManager()
                locationManager.requestSingleUpdate(object : LocationListener {
                    override fun onLocationUpdated(location: Location) {
                        currentLocation = Point(location.position.latitude, location.position.longitude)
                        currentLocation?.let {
                            moveToMarker(it, yandexMap.cameraPosition.zoom)
                        }
                        Toast.makeText(requireContext(), "Переход к вашему местоположению", Toast.LENGTH_SHORT).show()
                    }

                    override fun onLocationStatusUpdated(locationStatus: LocationStatus) {
                        if (locationStatus == LocationStatus.NOT_AVAILABLE) {
                            Toast.makeText(requireContext(), "Не удалось определить местоположение", Toast.LENGTH_SHORT).show()
                        }
                    }
                })
            } catch (e: SecurityException) {
                Toast.makeText(requireContext(), "Нет разрешения на геолокацию", Toast.LENGTH_SHORT).show()
            }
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

    private fun observeNavigation() {
        viewModel.navigateToMap.observe(viewLifecycleOwner) { marker ->
            marker?.let {
                Log.d(TAG, "observeNavigation: ${it.title}, zoom=${it.zoom}")
                moveToMarker(Point(it.latitude, it.longitude), it.zoom)
                viewModel.onMapNavigated()
            }
        }
    }

    private fun observeMoveToMarker() {
        viewModel.moveToMarker.observe(viewLifecycleOwner) { triple ->
            triple?.let {
                Log.d(TAG, "observeMoveToMarker: zoom=${it.third}")
                moveToMarker(Point(it.first, it.second), it.third)
                viewModel.onMarkerMoved()
            }
        }
    }

    private fun moveToMarker(point: Point, zoom: Float) {
        Log.d(TAG, "moveToMarker: zoom=$zoom")
        val pos = yandexMap.cameraPosition
        yandexMap.move(
            CameraPosition(point, zoom, pos.azimuth, pos.tilt),
            Animation(Animation.Type.SMOOTH, 1f),
            null
        )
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