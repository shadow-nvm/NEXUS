package com.agcst.nexus.ui.home

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.agcst.nexus.R
import com.agcst.nexus.core.applyPressScale
import com.agcst.nexus.data.model.EmergencyModule
import com.agcst.nexus.databinding.ItemHomeModuleBinding

class HomeModuleAdapter(
    private val onModuleClick: (EmergencyModule) -> Unit,
) : ListAdapter<EmergencyModule, HomeModuleAdapter.ModuleViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModuleViewHolder {
        val binding = ItemHomeModuleBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return ModuleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ModuleViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ModuleViewHolder(
        private val binding: ItemHomeModuleBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(module: EmergencyModule) {
            val context = binding.root.context
            binding.imageIcon.setImageResource(module.iconRes)
            binding.imageIcon.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    when (module) {
                        EmergencyModule.SOS -> R.color.nexus_red
                        EmergencyModule.AI_ASSISTANT -> R.color.nexus_blue
                        EmergencyModule.EMERGENCY_CONTACTS -> R.color.nexus_green
                        EmergencyModule.NEARBY_SHELTERS -> R.color.nexus_blue
                        EmergencyModule.FIRST_AID_GUIDE -> R.color.nexus_red
                        else -> R.color.nexus_primary
                    },
                ),
            )
            binding.textTitle.setText(module.titleRes)
            binding.textSummary.setText(module.summaryRes)
            binding.card.applyPressScale()
            binding.card.setOnClickListener { onModuleClick(module) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<EmergencyModule>() {
            override fun areItemsTheSame(oldItem: EmergencyModule, newItem: EmergencyModule) =
                oldItem == newItem

            override fun areContentsTheSame(oldItem: EmergencyModule, newItem: EmergencyModule) =
                oldItem == newItem
        }
    }
}
