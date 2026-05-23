package ru.netology.nmedia.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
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
                // Переход к карте с выбранным маркером
                viewModel.navigateToMap(marker)
                findNavController().popBackStack()
            },
            onEditClick = { marker ->
                // Редактирование маркера
                val dialog = AddEditMarkerDialogFragment.newInstance(marker)
                dialog.show(childFragmentManager, "EditMarkerDialog")
            },
            onDeleteClick = { marker ->
                // Удаление маркера
                viewModel.deleteMarker(marker)
                Toast.makeText(requireContext(), "Маркер удален", Toast.LENGTH_SHORT).show()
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