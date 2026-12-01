package com.agcst.nexus.ui.guide

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.agcst.nexus.R
import com.agcst.nexus.data.model.GuideTopic
import com.agcst.nexus.databinding.ItemGuideTopicBinding
import kotlin.math.max

class GuideAdapter(
    private val onMarkRead: (String) -> Unit,
) : ListAdapter<GuideTopic, GuideAdapter.GuideViewHolder>(DIFF) {

    private val expanded = mutableSetOf<String>()
    private var readIds: Set<String> = emptySet()

    fun setReadIds(ids: Set<String>) {
        if (ids == readIds) return
        readIds = ids
        notifyDataSetChanged()
    }

    fun collapseAll() {
        expanded.clear()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GuideViewHolder {
        val binding = ItemGuideTopicBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GuideViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GuideViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class GuideViewHolder(
        private val binding: ItemGuideTopicBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(topic: GuideTopic) {
            val context = binding.root.context
            val isExpanded = expanded.contains(topic.id)
            val isRead = readIds.contains(topic.id)

            binding.imageIcon.setImageResource(topic.iconRes)
            binding.textTitle.text = topic.title
            binding.textMeta.text = buildString {
                append(context.getString(topic.category.labelRes))
                append(" · ")
                append(context.getString(R.string.guide_read_time, readMinutes(topic)))
            }
            binding.textReadBadge.isVisible = isRead
            binding.expandArea.isVisible = isExpanded
            binding.imageExpand.rotation = if (isExpanded) 180f else 0f

            binding.textSummary.text = topic.summary
            binding.textBefore.text = numbered(topic.before)
            binding.textDuring.text = numbered(topic.during)
            binding.textAfter.text = numbered(topic.after)
            binding.buttonMarkRead.isVisible = !isRead
            binding.buttonMarkRead.setOnClickListener {
                onMarkRead(topic.id)
                readIds = readIds + topic.id
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) notifyItemChanged(position)
            }

            if (topic.numbers.isEmpty()) {
                binding.textNumbersLabel.isVisible = false
                binding.textNumbers.isVisible = false
            } else {
                binding.textNumbersLabel.isVisible = true
                binding.textNumbers.isVisible = true
                binding.textNumbers.text = topic.numbers.joinToString("\n") {
                    "${context.getString(it.labelRes)}: ${it.number}"
                }
            }

            binding.card.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                if (!expanded.add(topic.id)) expanded.remove(topic.id)
                notifyItemChanged(position)
            }
        }

        private fun readMinutes(topic: GuideTopic): Int {
            val words = (topic.before + topic.during + topic.after)
                .sumOf { it.split(" ").size }
            return max(1, (words / 180f).toInt() + 1)
        }

        private fun numbered(steps: List<String>): String =
            steps.mapIndexed { index, step -> "${index + 1}. $step" }.joinToString("\n")
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<GuideTopic>() {
            override fun areItemsTheSame(oldItem: GuideTopic, newItem: GuideTopic) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: GuideTopic, newItem: GuideTopic) =
                oldItem == newItem
        }
    }
}
