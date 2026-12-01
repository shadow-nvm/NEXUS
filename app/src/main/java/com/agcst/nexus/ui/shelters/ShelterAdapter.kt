package com.agcst.nexus.ui.shelters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.agcst.nexus.data.model.ShelterPlace
import com.agcst.nexus.databinding.ItemShelterBinding

class ShelterAdapter(
    private val onOpenMaps: (ShelterPlace) -> Unit,
) : ListAdapter<ShelterPlace, ShelterAdapter.ShelterViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShelterViewHolder {
        val binding = ItemShelterBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ShelterViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ShelterViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ShelterViewHolder(
        private val binding: ItemShelterBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(place: ShelterPlace) {
            val context = binding.root.context
            binding.imageIcon.setImageResource(place.iconRes)
            binding.textTitle.text = place.title
            binding.textCategory.text = context.getString(place.category.labelRes)
            binding.textDescription.text = place.description
            binding.buttonSearchMaps.setOnClickListener { onOpenMaps(place) }
            binding.buttonCall.visibility = android.view.View.GONE
            binding.textDistance.visibility = android.view.View.GONE
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<ShelterPlace>() {
            override fun areItemsTheSame(oldItem: ShelterPlace, newItem: ShelterPlace) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ShelterPlace, newItem: ShelterPlace) =
                oldItem == newItem
        }
    }
}
