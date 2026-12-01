package com.agcst.nexus.ui.community

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.agcst.nexus.R
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.dial
import com.agcst.nexus.core.snack
import com.agcst.nexus.data.model.EmergencyModule
import com.agcst.nexus.data.model.RequestPriority
import com.agcst.nexus.data.model.RequestStatus
import com.agcst.nexus.data.model.SupportRequest
import com.agcst.nexus.databinding.DialogPostAlertBinding
import com.agcst.nexus.databinding.FragmentAlertsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class CommunityAlertsFragment : Fragment() {

    private var _binding: FragmentAlertsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CommunityViewModel by viewModels()
    private lateinit var adapter: AlertAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAlertsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root, applyBottomInset = false, lightStatusBar = true)

        adapter = AlertAdapter(
            currentUid = ServiceLocator.authRepository.currentUser?.uid,
            onClick = ::showDetails,
            onReport = viewModel::report,
            onMore = ::confirmDelete,
            onAdvance = viewModel::advance,
        )
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter

        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_post) {
                showPostDialog()
                true
            } else {
                false
            }
        }
        binding.chipAll.setOnClickListener { viewModel.setFilter(null) }
        binding.chipOpen.setOnClickListener { viewModel.setFilter(RequestStatus.OPEN) }
        binding.chipProgress.setOnClickListener {
            viewModel.setFilter(RequestStatus.IN_PROGRESS)
        }
        binding.chipResolved.setOnClickListener {
            viewModel.setFilter(RequestStatus.RESOLVED)
        }
        binding.swipe.setOnRefreshListener {
            binding.swipe.isRefreshing = false
            viewModel.refresh()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.messages.collect { snack(getString(it)) }
                }
                viewModel.state.collect { state ->
                    adapter.submitList(state.alerts)
                    binding.progress.isVisible = state.loading && state.alerts.isEmpty()
                    binding.offlineBanner.root.isVisible = !state.online
                    val empty = state.alerts.isEmpty() && !state.loading
                    binding.emptyState.isVisible = empty
                    binding.textEmptyTitle.setText(
                        if (state.filter == null) R.string.no_community_alerts
                        else R.string.empty_filtered_alerts,
                    )
                    binding.textEmpty.setText(
                        if (state.filter == null) R.string.no_community_alerts_desc
                        else R.string.empty_filtered_alerts,
                    )
                }
            }
        }
    }

    private fun showDetails(alert: SupportRequest) {
        val message = buildString {
            if (alert.details.isNotBlank()) {
                append(alert.details)
                append("\n\n")
            }
            append(alert.location.ifBlank { getString(R.string.alert_location_missing) })
            if (alert.contact.isNotBlank()) {
                append("\n")
                append(alert.contact)
            }
        }
        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(alert.title)
            .setMessage(message)
            .setNegativeButton(R.string.close, null)
        if (alert.contact.isNotBlank()) {
            builder.setPositiveButton(R.string.dial) { _, _ ->
                requireContext().dial(alert.contact)
            }
        }
        builder.show()
    }

    private fun confirmDelete(alert: SupportRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.confirm_delete_title)
            .setMessage(R.string.confirm_delete_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.delete(alert) }
            .show()
    }

    private fun showPostDialog() {
        val dialogBinding = DialogPostAlertBinding.inflate(layoutInflater)
        val priorities = RequestPriority.entries
        var selectedPriority = RequestPriority.HIGH
        dialogBinding.inputPriority.setSimpleItems(
            priorities.map { it.label(requireContext()) }.toTypedArray(),
        )
        dialogBinding.inputPriority.setText(selectedPriority.label(requireContext()), false)
        dialogBinding.inputPriority.setOnItemClickListener { _, _, position, _ ->
            selectedPriority = priorities[position]
        }

        val modules = EmergencyModule.entries
        var selectedModule = EmergencyModule.COMMUNITY_ALERTS
        dialogBinding.inputModule.setSimpleItems(
            modules.map { getString(it.titleRes) }.toTypedArray(),
        )
        dialogBinding.inputModule.setText(getString(selectedModule.titleRes), false)
        dialogBinding.inputModule.setOnItemClickListener { _, _, position, _ ->
            selectedModule = modules[position]
        }

        ServiceLocator.prefs.lastLocationLabel?.let { dialogBinding.inputLocation.setText(it) }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.buttonCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.buttonPost.setOnClickListener {
            val title = dialogBinding.inputTitle.text?.toString()?.trim().orEmpty()
            val details = dialogBinding.inputDetails.text?.toString()?.trim().orEmpty()
            dialogBinding.layoutTitle.error = null
            dialogBinding.layoutDetails.error = null
            if (title.length < 4) {
                dialogBinding.layoutTitle.error = getString(R.string.request_title_hint)
                return@setOnClickListener
            }
            if (details.length < 5) {
                dialogBinding.layoutDetails.error = getString(R.string.request_details_hint)
                return@setOnClickListener
            }
            dialogBinding.progress.isVisible = true
            dialogBinding.buttonPost.isEnabled = false
            viewModel.postAlert(
                title = title,
                details = details,
                location = dialogBinding.inputLocation.text?.toString()?.trim().orEmpty(),
                contact = dialogBinding.inputContact.text?.toString()?.trim().orEmpty(),
                priority = selectedPriority,
                module = selectedModule,
            ) { success ->
                if (!isAdded) return@postAlert
                dialogBinding.progress.isVisible = false
                dialogBinding.buttonPost.isEnabled = true
                if (success) dialog.dismiss()
            }
        }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
