package com.example.careerpilotai.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.careerpilotai.R
import com.example.careerpilotai.data.local.AppPreferences
import com.example.careerpilotai.databinding.FragmentDashboardBinding
import com.example.careerpilotai.ui.common.PreviewApplicationAdapter
import com.example.careerpilotai.ui.common.PreviewJobAdapter
import com.example.careerpilotai.ui.common.StateViewBinder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel by viewModels()

    private lateinit var jobAdapter: PreviewJobAdapter
    private lateinit var applicationAdapter: PreviewApplicationAdapter
    private lateinit var stateBinder: StateViewBinder

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindHeader()
        setupLists()
        setupStateBinder()
        setupClicks()
        observeUiState()
    }

    private fun bindHeader() {
        val prefs = AppPreferences(requireContext())
        val name = prefs.previewDisplayName.ifBlank { getString(R.string.dashboard_guest_name) }
        binding.txtGreeting.text = getString(R.string.dashboard_greeting_default, name)
        binding.txtAvatarInitials.text = name.take(1).uppercase()
    }

    private fun setupLists() {
        jobAdapter = PreviewJobAdapter(
            onJobClick = {
                Snackbar.make(binding.root, R.string.job_detail_coming_soon, Snackbar.LENGTH_SHORT).show()
            },
            onToggleSave = { job ->
                viewModel.toggleSaveJob(job.id)
            }
        )
        applicationAdapter = PreviewApplicationAdapter()

        binding.rvRecommendedJobs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = jobAdapter
        }
        binding.rvRecentApplications.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = applicationAdapter
        }
    }

    private fun setupStateBinder() {
        stateBinder = StateViewBinder(
            contentView = binding.dashboardContent,
            loadingBinding = binding.includeLoading,
            emptyBinding = binding.includeEmpty,
            errorBinding = binding.includeError,
            offlineBinding = binding.includeOffline,
            onRetry = {
                binding.chipStateContent.isChecked = true
                viewModel.setPreviewMode(DashboardPreviewMode.CONTENT)
            },
            onEmptyAction = {
                binding.chipStateContent.isChecked = true
                viewModel.setPreviewMode(DashboardPreviewMode.CONTENT)
            }
        )
    }

    private fun setupClicks() {
        val nav = findNavController()
        binding.cardSearch.setOnClickListener { nav.navigate(R.id.action_dashboard_to_explore) }
        binding.actionFindJobs.setOnClickListener { nav.navigate(R.id.action_dashboard_to_explore) }
        binding.btnViewAllJobs.setOnClickListener { nav.navigate(R.id.action_dashboard_to_explore) }
        binding.actionResume.setOnClickListener { nav.navigate(R.id.action_dashboard_to_resume) }
        binding.actionMockInterview.setOnClickListener { nav.navigate(R.id.action_dashboard_to_interview) }
        binding.btnOpenAssistant.setOnClickListener { nav.navigate(R.id.action_dashboard_to_assistant) }
        binding.cardCareerAssistant.setOnClickListener { nav.navigate(R.id.action_dashboard_to_assistant) }

        binding.statePreviewChips.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val mode = when (checkedId) {
                R.id.chipStateLoading -> DashboardPreviewMode.LOADING
                R.id.chipStateEmpty -> DashboardPreviewMode.EMPTY
                R.id.chipStateError -> DashboardPreviewMode.ERROR
                R.id.chipStateOffline -> DashboardPreviewMode.OFFLINE
                else -> DashboardPreviewMode.CONTENT
            }
            viewModel.setPreviewMode(mode)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { uiState ->
                    stateBinder.render(uiState) { content ->
                        binding.progressProfile.progress = content.profileCompletionPercent
                        binding.txtProfilePercent.text = getString(
                            R.string.dashboard_profile_completion_value,
                            content.profileCompletionPercent
                        )
                        jobAdapter.submitList(content.recommendedJobs)
                        applicationAdapter.submitList(content.recentApplications)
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

