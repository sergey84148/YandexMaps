package ru.netology.nmedia.ui

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import ru.netology.nmedia.databinding.FragmentMarkersListBinding
import ru.netology.nmedia.ui.data.database.AppDatabase
import ru.netology.nmedia.ui.data.repository.MarkerRepositoryImpl

class MarkersListFragment : Fragment() {

    private var _binding: FragmentMarkersListBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: MarkersAdapter

    companion object {
        private const val TAG = "MarkersListFragment"
    }

    private val viewModel: MarkersViewModel by viewModels {
        val database = AppDatabase.getDatabase(requireContext())
        val repository = MarkerRepositoryImpl(database.markerDao())
        MarkersViewModelFactory(repository)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMarkersListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeMarkers()
    }

    private fun setupRecyclerView() {
        adapter = MarkersAdapter(
            onItemClick = { marker ->
                Log.d(TAG, "onItemClick: ${marker.title}, zoom=${marker.zoom}")
                viewModel.moveToMarker(marker.latitude, marker.longitude, marker.zoom)
                findNavController().popBackStack()
            },
            onEditClick = { marker ->
                val dialog = AddEditMarkerDialogFragment.newInstance(marker)
                dialog.show(childFragmentManager, "EditMarkerDialog")
            },
            onDeleteClick = { marker ->
                viewModel.deleteMarker(marker)
            }
        )

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@MarkersListFragment.adapter
        }
    }

    private fun observeMarkers() {
        lifecycleScope.launch {
            viewModel.markers.collect { markers ->
                adapter.submitList(markers)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}