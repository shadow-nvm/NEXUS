package com.agcst.nexus.ui.contacts

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.agcst.nexus.data.model.EmergencyNumber
import com.agcst.nexus.databinding.ItemEmergencyNumberBinding

class EmergencyNumberAdapter(
    private val onCall: (String) -> Unit,
) : ListAdapter<EmergencyNumber, EmergencyNumberAdapter.NumberViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NumberViewHolder {
        val binding = ItemEmergencyNumberBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return NumberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NumberViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class NumberViewHolder(
        private val binding: ItemEmergencyNumberBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(number: EmergencyNumber) {
            binding.textName.setText(number.labelRes)
            binding.textNumber.text = number.number
            binding.buttonCall.setOnClickListener { onCall(number.number) }
            binding.card.setOnClickListener { onCall(number.number) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<EmergencyNumber>() {
            override fun areItemsTheSame(oldItem: EmergencyNumber, newItem: EmergencyNumber) =
                oldItem.number == newItem.number

            override fun areContentsTheSame(oldItem: EmergencyNumber, newItem: EmergencyNumber) =
                oldItem == newItem
        }
    }
}
