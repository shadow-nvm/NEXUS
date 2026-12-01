package com.agcst.nexus.ui.profile

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.agcst.nexus.R
import com.agcst.nexus.core.dial
import com.agcst.nexus.core.snack
import com.agcst.nexus.data.model.UserProfile
import com.agcst.nexus.databinding.ItemPersonalContactBinding

class PersonalContactAdapter(
    private val onCall: (String) -> Unit,
    private val onDelete: (UserProfile.PersonalContact) -> Unit,
) : ListAdapter<UserProfile.PersonalContact, PersonalContactAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPersonalContactBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return ViewHolder(binding, onCall, onDelete)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        private val binding: ItemPersonalContactBinding,
        private val onCall: (String) -> Unit,
        private val onDelete: (UserProfile.PersonalContact) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(contact: UserProfile.PersonalContact) {
            val context = binding.root.context
            binding.textName.text = contact.name
            binding.textPhone.text = contact.phone
            binding.buttonCall.setOnClickListener {
                context.dial(contact.phone)
            }
            binding.buttonDelete.setOnClickListener {
                onDelete(contact)
            }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<UserProfile.PersonalContact>() {
            override fun areItemsTheSame(oldItem: UserProfile.PersonalContact, newItem: UserProfile.PersonalContact) =
                oldItem.phone == newItem.phone && oldItem.name == newItem.name

            override fun areContentsTheSame(oldItem: UserProfile.PersonalContact, newItem: UserProfile.PersonalContact) =
                oldItem == newItem
        }
    }
}
