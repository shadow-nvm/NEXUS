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
import com.agcst.nexus.data.model.SupportRequest
import com.agcst.nexus.databinding.ItemAlertCompactBinding

class AlertCompactAdapter(
    private val onClick: (SupportRequest) -> Unit,
) : ListAdapter<SupportRequest, AlertCompactAdapter.AlertViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val binding = ItemAlertCompactBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return AlertViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AlertViewHolder(
        private val binding: ItemAlertCompactBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(alert: SupportRequest) {
            val context = binding.root.context
            binding.textTitle.text = alert.title
            binding.textMeta.text = buildString {
                append(context.getString(alert.module.titleRes))
                append(" · ")
                append(context.getString(alert.priority.labelRes))
                append(" · ")
                append(alert.createdAt.relativeTime(context))
            }
            binding.priorityDot.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, alert.priority.foregroundRes),
            )
            binding.card.applyPressScale()
            binding.card.setOnClickListener { onClick(alert) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<SupportRequest>() {
            override fun areItemsTheSame(oldItem: SupportRequest, newItem: SupportRequest) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: SupportRequest, newItem: SupportRequest) =
                oldItem == newItem
        }
    }
}
