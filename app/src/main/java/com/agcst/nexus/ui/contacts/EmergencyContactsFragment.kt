package com.agcst.nexus.ui.contacts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.agcst.nexus.R
import com.agcst.nexus.core.applySystemBars
import com.agcst.nexus.core.dial
import com.agcst.nexus.core.snack
import com.agcst.nexus.data.model.EmergencyNumber
import com.agcst.nexus.databinding.FragmentContactsBinding

class EmergencyContactsFragment : Fragment() {

    private var _binding: FragmentContactsBinding? = null
    private val binding get() = _binding!!

    private val numbers = listOf(
        EmergencyNumber(R.string.national_emergency, "112"),
        EmergencyNumber(R.string.ambulance, "108"),
        EmergencyNumber(R.string.police, "100"),
        EmergencyNumber(R.string.fire_service, "101"),
        EmergencyNumber(R.string.disaster_helpline, "1078"),
        EmergencyNumber(R.string.women_helpline, "1091"),
        EmergencyNumber(R.string.child_helpline, "1098"),
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentContactsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applySystemBars(binding.root)
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        val adapter = EmergencyNumberAdapter { number ->
            if (!requireContext().dial(number)) snack(getString(R.string.call_failed))
        }
        binding.recycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recycler.adapter = adapter
        adapter.submitList(numbers)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
