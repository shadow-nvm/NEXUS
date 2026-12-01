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
import com.agcst.nexus.core.relativeTime
import com.agcst.nexus.data.model.HazardAlert
import com.agcst.nexus.databinding.ItemHazardBinding
import kotlin.math.roundToInt

class HazardAdapter(
    private val onClick: (HazardAlert) -> Unit,
) : ListAdapter<HazardAlert, HazardAdapter.HazardViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HazardViewHolder {
        val binding = ItemHazardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return HazardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HazardViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HazardViewHolder(
        private val binding: ItemHazardBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(alert: HazardAlert) {
            val context = binding.root.context
            binding.textTitle.text = alert.title
            val whenLabel = if (alert.occurredAt > 0L) {
                alert.occurredAt.relativeTime(context)
            } else {
                alert.source
            }
            binding.textMeta.text = context.getString(
                R.string.hazard_item_meta,
                alert.severityLabel,
                alert.distanceKm.roundToInt().coerceAtLeast(0),
                "${alert.source} · $whenLabel",
            )
            binding.severityDot.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    when (alert.severityRank) {
                        2 -> R.color.nexus_red
                        1 -> R.color.nexus_amber_dark
                        else -> R.color.nexus_green
                    },
                ),
            )
            binding.card.applyPressScale()
            binding.card.setOnClickListener { onClick(alert) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<HazardAlert>() {
            override fun areItemsTheSame(oldItem: HazardAlert, newItem: HazardAlert) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: HazardAlert, newItem: HazardAlert) =
                oldItem == newItem
        }
    }
}
