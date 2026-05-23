package ru.netology.nmedia.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.netology.nmedia.databinding.ItemMarkerBinding
import ru.netology.nmedia.ui.data.database.MarkerEntity

class MarkersAdapter(
    private val onItemClick: (MarkerEntity) -> Unit,
    private val onEditClick: (MarkerEntity) -> Unit,
    private val onDeleteClick: (MarkerEntity) -> Unit
) : ListAdapter<MarkerEntity, MarkersAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMarkerBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemMarkerBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(marker: MarkerEntity) {
            binding.title.text = marker.title
            binding.description.text = marker.description.ifEmpty { "Без описания" }
            binding.coordinates.text = String.format(
                "%.4f, %.4f",
                marker.latitude,
                marker.longitude
            )

            // Клик по карточке
            binding.root.setOnClickListener {
                onItemClick(marker)
            }

            // Кнопка редактирования
            binding.editButton.setOnClickListener {
                onEditClick(marker)
            }

            // Кнопка удаления
            binding.deleteButton.setOnClickListener {
                onDeleteClick(marker)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<MarkerEntity>() {
        override fun areItemsTheSame(oldItem: MarkerEntity, newItem: MarkerEntity): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: MarkerEntity, newItem: MarkerEntity): Boolean =
            oldItem == newItem
    }
}