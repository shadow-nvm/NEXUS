package com.agcst.nexus.ui.shelters

import android.Manifest
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.agcst.nexus.R
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.openMaps
import com.agcst.nexus.core.snack
import com.agcst.nexus.data.model.ShelterCategory
import com.agcst.nexus.data.model.ShelterPlace
import com.agcst.nexus.databinding.FragmentSheltersBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class NearbySheltersFragment : Fragment() {

    private var _binding: FragmentSheltersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SheltersViewModel by viewModels()
    private lateinit var adapter: ShelterAdapter

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) {
            viewModel.locate()
        } else {
            snack(getString(R.string.location_permission_needed))
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSheltersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root, applyBottomInset = false, lightStatusBar = true)

        adapter = ShelterAdapter { place -> openMapsFor(place) }
        binding.recycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@NearbySheltersFragment.adapter
        }
        buildChips()
        binding.inputSearch.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.buttonLocate.setOnClickListener { requestLocation() }
        binding.swipe.setOnRefreshListener {
            binding.swipe.isRefreshing = false
            viewModel.refresh()
            if (ServiceLocator.locationRepository.hasPermission()) viewModel.locate()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.messages.collect { snack(getString(it)) }
                }
                viewModel.state.collect { state ->
                    adapter.submitList(state.places)
                    binding.emptyState.isVisible = state.places.isEmpty()
                    binding.locationProgress.isVisible = state.locating
                    binding.buttonLocate.isEnabled = !state.locating
                    binding.textLocation.text = state.locationLabel
                        ?: getString(R.string.location_not_set)
                }
            }
        }
    }

    private fun requestLocation() {
        if (ServiceLocator.locationRepository.hasPermission()) {
            viewModel.locate()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    private fun buildChips() {
        binding.chipGroup.removeAllViews()
        val all = Chip(requireContext()).apply {
            text = getString(R.string.filter_all)
            isCheckable = true
            isChecked = true
            setOnCheckedChangeListener { _, checked -> if (checked) viewModel.setCategory(null) }
        }
        binding.chipGroup.addView(all)
        ShelterCategory.entries.forEach { category ->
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

    private fun openMapsFor(place: ShelterPlace) {
        val state = viewModel.state.value
        requireContext().openMaps(place.query, state.latitude, state.longitude)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
