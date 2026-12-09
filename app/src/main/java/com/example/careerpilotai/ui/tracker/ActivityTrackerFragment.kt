package com.example.careerpilotai.ui.tracker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.careerpilotai.R
import com.example.careerpilotai.data.local.PreviewApplicationStatus
import com.example.careerpilotai.data.local.PreviewSampleData
import com.example.careerpilotai.databinding.FragmentActivityTrackerBinding
import com.example.careerpilotai.ui.common.PreviewApplicationAdapter
import com.example.careerpilotai.ui.common.StateViewBinder
import com.example.careerpilotai.ui.common.UiState
import com.google.android.material.snackbar.Snackbar

class ActivityTrackerFragment : Fragment() {

    private var _binding: FragmentActivityTrackerBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: PreviewApplicationAdapter
    private lateinit var stateBinder: StateViewBinder

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentActivityTrackerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = PreviewApplicationAdapter()
        binding.rvApplications.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@ActivityTrackerFragment.adapter
        }

        stateBinder = StateViewBinder(
            contentView = binding.rvApplications,
            loadingBinding = binding.includeLoading,
            emptyBinding = binding.includeEmpty,
            errorBinding = binding.includeError,
            onEmptyAction = {
                binding.chipStatusAll.isChecked = true
                renderFiltered(null)
            }
        )

        binding.trackerStatusChips.setOnCheckedStateChangeListener { _, checkedIds ->
            val status = when (checkedIds.firstOrNull()) {
                R.id.chipStatusSaved -> PreviewApplicationStatus.SAVED
                R.id.chipStatusApplied -> PreviewApplicationStatus.APPLIED
                R.id.chipStatusInterview -> PreviewApplicationStatus.INTERVIEW
                R.id.chipStatusOffer -> PreviewApplicationStatus.OFFER
                else -> null
            }
            renderFiltered(status)
        }

        binding.btnAddApplication.setOnClickListener {
            Snackbar.make(binding.root, R.string.tracker_add_notice, Snackbar.LENGTH_SHORT).show()
        }

        renderFiltered(null)
    }

    private fun renderFiltered(status: PreviewApplicationStatus?) {
        val items = if (status == null) {
            PreviewSampleData.sampleApplications
        } else {
            PreviewSampleData.sampleApplications.filter { it.status == status }
        }
        val state = if (items.isEmpty()) UiState.Empty() else UiState.Content(items)
        stateBinder.render(state) { list ->
            adapter.submitList(list)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

