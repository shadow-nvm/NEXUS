package com.agcst.nexus.ui.guide

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.agcst.nexus.R
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.data.model.GuideCategory
import com.agcst.nexus.databinding.FragmentGuideBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class GuideFragment : Fragment() {

    private var _binding: FragmentGuideBinding? = null
    private val binding get() = _binding!!
    private val viewModel: GuideViewModel by viewModels()
    private lateinit var adapter: GuideAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentGuideBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root, applyBottomInset = false, lightStatusBar = true)

        adapter = GuideAdapter(viewModel::markRead)
        binding.recycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@GuideFragment.adapter
            itemAnimator = null
        }
        buildChips()
        binding.inputSearch.doAfterTextChanged { text ->
            viewModel.setQuery(text?.toString().orEmpty())
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    adapter.setReadIds(state.readIds)
                    adapter.submitList(state.topics)
                    binding.emptyState.isVisible = state.topics.isEmpty()
                    binding.textEmpty.setText(R.string.no_matching_guide_topics)
                }
            }
        }
    }

    private fun buildChips() {
        binding.chipGroup.removeAllViews()
        val all = Chip(requireContext()).apply {
            text = getString(R.string.guide_all)
            isCheckable = true
            isChecked = true
            setOnCheckedChangeListener { _, checked -> if (checked) viewModel.setCategory(null) }
        }
        binding.chipGroup.addView(all)
        GuideCategory.entries.forEach { category ->
            val chip = Chip(requireContext()).apply {
                text = getString(category.labelRes)
                isCheckable = true
                setOnCheckedChangeListener { _, checked ->
                    if (checked) viewModel.setCategory(category)
                }
            }
            binding.chipGroup.addView(chip)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
