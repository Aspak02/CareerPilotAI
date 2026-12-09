package com.example.careerpilotai.ui.jobs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.FragmentExploreJobsBinding
import com.example.careerpilotai.ui.common.PreviewJobAdapter
import com.example.careerpilotai.ui.common.StateViewBinder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ExploreJobsFragment : Fragment() {

    private var _binding: FragmentExploreJobsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ExploreJobsViewModel by viewModels()
    private lateinit var jobAdapter: PreviewJobAdapter
    private lateinit var stateBinder: StateViewBinder

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExploreJobsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        jobAdapter = PreviewJobAdapter(
            onJobClick = {
                Snackbar.make(binding.root, R.string.job_detail_coming_soon, Snackbar.LENGTH_SHORT).show()
            },
            onToggleSave = { job ->
                viewModel.toggleSave(job.id)
            }
        )

        binding.rvExploreJobs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = jobAdapter
        }

        stateBinder = StateViewBinder(
            contentView = binding.rvExploreJobs,
            loadingBinding = binding.includeLoading,
            emptyBinding = binding.includeEmpty,
            errorBinding = binding.includeError,
            onRetry = { viewModel.resetFilters() },
            onEmptyAction = {
                binding.etJobSearch.setText("")
                binding.chipFilterAll.isChecked = true
                viewModel.resetFilters()
            }
        )

        binding.etJobSearch.doAfterTextChanged { text ->
            viewModel.setQuery(text?.toString().orEmpty())
        }

        binding.jobFilterChips.setOnCheckedStateChangeListener { _, checkedIds ->
            val filter = when (checkedIds.firstOrNull()) {
                R.id.chipFilterInternship -> JobFilter.INTERNSHIP
                R.id.chipFilterFullTime -> JobFilter.FULL_TIME
                R.id.chipFilterRemote -> JobFilter.REMOTE
                else -> JobFilter.ALL
            }
            viewModel.setFilter(filter)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { uiState ->
                    stateBinder.render(uiState) { jobs ->
                        jobAdapter.submitList(jobs)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

