package ru.netology.nmedia.ui

import android.app.Dialog
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ru.netology.nmedia.R
import ru.netology.nmedia.ui.data.database.AppDatabase
import ru.netology.nmedia.ui.data.database.MarkerEntity
import ru.netology.nmedia.ui.data.repository.MarkerRepositoryImpl

class AddEditMarkerDialogFragment : DialogFragment() {

    private lateinit var titleInput: EditText
    private lateinit var descriptionInput: EditText

    private var latitude: Double = 0.0
    private var longitude: Double = 0.0
    private var zoom: Float = 15f
    private var editingMarkerId: Long = 0L
    private var editingTitle: String = ""
    private var editingDescription: String = ""

    private val viewModel: MarkersViewModel by viewModels {
        val database = AppDatabase.getDatabase(requireContext())
        val repository = MarkerRepositoryImpl(database.markerDao())
        MarkersViewModelFactory(repository)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        arguments?.let {
            editingMarkerId = it.getLong("marker_id", 0L)
            latitude = it.getDouble("latitude", 0.0)
            longitude = it.getDouble("longitude", 0.0)
            zoom = it.getFloat("zoom", 15f)

            if (editingMarkerId != 0L) {
                editingTitle = it.getString("marker_title", "")
                editingDescription = it.getString("marker_description", "")
            }
        }

        val view = requireActivity().layoutInflater.inflate(R.layout.dialog_add_marker, null)
        titleInput = view.findViewById(R.id.markerTitleInput)
        descriptionInput = view.findViewById(R.id.markerDescriptionInput)

        if (editingMarkerId != 0L) {
            titleInput.setText(editingTitle)
            descriptionInput.setText(editingDescription)
        }

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (editingMarkerId == 0L) "Добавить маркер" else "Редактировать маркер")
            .setView(view)
            .setPositiveButton("Сохранить") { _, _ ->
                saveMarker()
            }
            .setNegativeButton("Отмена", null)
            .create()
    }

    private fun saveMarker() {
        val title = titleInput.text.toString().trim()
        val description = descriptionInput.text.toString().trim()

        if (title.isEmpty()) {
            Toast.makeText(context, "Введите название", Toast.LENGTH_SHORT).show()
            return
        }

        val marker = MarkerEntity(
            id = editingMarkerId,
            latitude = latitude,
            longitude = longitude,
            title = title,
            description = description,
            zoom = zoom
        )

        viewModel.saveMarker(marker)
        Toast.makeText(context, "Маркер сохранен", Toast.LENGTH_SHORT).show()
        dismiss()
    }

    companion object {
        fun newInstance(latitude: Double, longitude: Double, zoom: Float): AddEditMarkerDialogFragment {
            val fragment = AddEditMarkerDialogFragment()
            val args = Bundle()
            args.putDouble("latitude", latitude)
            args.putDouble("longitude", longitude)
            args.putFloat("zoom", zoom)
            args.putLong("marker_id", 0L)
            fragment.arguments = args
            return fragment
        }

        fun newInstance(marker: MarkerEntity): AddEditMarkerDialogFragment {
            val fragment = AddEditMarkerDialogFragment()
            val args = Bundle()
            args.putLong("marker_id", marker.id)
            args.putDouble("latitude", marker.latitude)
            args.putDouble("longitude", marker.longitude)
            args.putFloat("zoom", marker.zoom)
            args.putString("marker_title", marker.title)
            args.putString("marker_description", marker.description)
            fragment.arguments = args
            return fragment
        }
    }
}