package com.agcst.nexus.ui.community

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.agcst.nexus.R
import com.agcst.nexus.core.relativeTime
import com.agcst.nexus.data.model.RequestStatus
import com.agcst.nexus.data.model.SupportRequest
import com.agcst.nexus.databinding.ItemAlertBinding

class AlertAdapter(
    private val currentUid: String?,
    private val onClick: (SupportRequest) -> Unit,
    private val onReport: (SupportRequest) -> Unit,
    private val onMore: (SupportRequest) -> Unit,
    private val onAdvance: (SupportRequest) -> Unit,
) : ListAdapter<SupportRequest, AlertAdapter.AlertViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val binding = ItemAlertBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AlertViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AlertViewHolder(
        private val binding: ItemAlertBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(alert: SupportRequest) {
            val context = binding.root.context
            val isOwner = currentUid != null && alert.createdByUid == currentUid
            val reportedByMe = alert.isReportedBy(currentUid)

            binding.textPriority.text = context.getString(alert.priority.labelRes)
            binding.textPriority.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, alert.priority.backgroundRes),
            )
            binding.textPriority.setTextColor(
                ContextCompat.getColor(context, alert.priority.foregroundRes),
            )

            binding.textStatus.text = context.getString(alert.status.labelRes)
            val (statusBg, statusFg) = when (alert.status) {
                RequestStatus.OPEN -> R.color.nexus_surface_variant to R.color.nexus_on_surface_variant
                RequestStatus.IN_PROGRESS ->
                    R.color.nexus_amber_container to R.color.nexus_on_amber_container
                RequestStatus.RESOLVED ->
                    R.color.nexus_green_container to R.color.nexus_on_green_container
            }
            binding.textStatus.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, statusBg),
            )
            binding.textStatus.setTextColor(ContextCompat.getColor(context, statusFg))

            binding.textTime.text = alert.createdAt.relativeTime(context)
            binding.textTitle.text = alert.title
            binding.textDetails.text = alert.details
            binding.textDetails.isVisible = alert.details.isNotBlank()

            binding.textLocation.text = alert.location.ifBlank {
                context.getString(R.string.alert_location_missing)
            }
            binding.textPostedBy.text = if (alert.createdByName.isBlank()) {
                context.getString(R.string.alert_posted_anonymously)
            } else {
                context.getString(R.string.alert_posted_by, alert.createdByName)
            }

            when {
                reportedByMe -> binding.textReportCount.text = context.getString(R.string.reported_by_you)
                alert.reportCount > 0 -> binding.textReportCount.text =
                    context.getString(R.string.reported_count, alert.reportCount)
                else -> binding.textReportCount.text = ""
            }

            binding.buttonReport.isVisible = !reportedByMe && !isOwner
            binding.buttonReport.text = context.getString(R.string.report)
            binding.buttonReport.setOnClickListener { onReport(alert) }

            binding.buttonMore.isVisible = isOwner
            binding.buttonMore.setOnClickListener { onMore(alert) }

            binding.buttonAdvance.isVisible = isOwner && alert.status != RequestStatus.RESOLVED
            binding.buttonAdvance.text = context.getString(
                if (alert.status == RequestStatus.OPEN) R.string.status_in_progress
                else R.string.status_resolved,
            )
            binding.buttonAdvance.setOnClickListener { onAdvance(alert) }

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
