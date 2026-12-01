package com.agcst.nexus.ui.assistant

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.agcst.nexus.R
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.hideKeyboard
import com.agcst.nexus.databinding.FragmentAiAssistantBinding
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AiAssistantFragment : Fragment() {

    private var _binding: FragmentAiAssistantBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AiViewModel by viewModels()
    private lateinit var adapter: ChatAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentAiAssistantBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root)

        adapter = ChatAdapter()
        binding.recycler.apply {
            layoutManager = LinearLayoutManager(requireContext()).apply { stackFromEnd = true }
            adapter = this@AiAssistantFragment.adapter
            itemAnimator = null
        }
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_clear) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.ai_clear)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete) { _, _ -> viewModel.clear() }
                    .show()
                true
            } else {
                false
            }
        }
        binding.buttonSend.setOnClickListener { send() }
        binding.inputMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                send()
                true
            } else {
                false
            }
        }
        buildSuggestions()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    val previous = adapter.itemCount
                    adapter.submitList(state.messages) {
                        if (adapter.itemCount > previous) {
                            binding.recycler.scrollToPosition(adapter.itemCount - 1)
                        }
                    }
                    binding.buttonSend.isEnabled = !state.sending
                    binding.offlineBanner.root.isVisible = !state.online
                    binding.textDisclaimer.setText(
                        when {
                            !state.configured -> R.string.ai_no_key
                            !state.online -> R.string.ai_offline_reply
                            else -> R.string.ai_disclaimer
                        },
                    )
                }
            }
        }
    }

    private fun buildSuggestions() {
        val suggestions = listOf(
            R.string.ai_suggestion_1,
            R.string.ai_suggestion_2,
            R.string.ai_suggestion_3,
            R.string.ai_suggestion_4,
        )
        binding.suggestionRow.removeAllViews()
        suggestions.forEach { res ->
            val chip = Chip(requireContext()).apply {
                text = getString(res)
                isCheckable = false
                setOnClickListener {
                    binding.inputMessage.setText(getString(res))
                    binding.inputMessage.setSelection(binding.inputMessage.text?.length ?: 0)
                }
            }
            binding.suggestionRow.addView(chip)
        }
    }

    private fun send() {
        val text = binding.inputMessage.text?.toString().orEmpty()
        if (text.isBlank()) return
        binding.inputMessage.setText("")
        requireActivity().hideKeyboard()
        viewModel.send(text)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
