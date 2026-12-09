package com.example.careerpilotai.ui.resume

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.careerpilotai.CareerPilotApp
import com.example.careerpilotai.R
import com.example.careerpilotai.data.remote.dto.ResumeAnalysisDto
import com.example.careerpilotai.databinding.FragmentResumeAiBinding
import com.example.careerpilotai.ui.common.StateViewBinder
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ResumeAiFragment : Fragment() {

    private var _binding: FragmentResumeAiBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ResumeAiViewModel by viewModels {
        val app = requireActivity().application as CareerPilotApp
        ResumeAiViewModel.Factory(app.authGateway, app.resumesRepository)
    }

    private lateinit var historyAdapter: ResumeHistoryAdapter
    private lateinit var stateBinder: StateViewBinder

    private val pickPdfLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadResume(requireContext().contentResolver, uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResumeAiBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        historyAdapter = ResumeHistoryAdapter(
            onAnalyze = { resume ->
                val targetRole = binding.etTargetRole.text?.toString()
                viewModel.analyzeResume(resume, targetRole)
            },
            onViewFeedback = { resume ->
                viewModel.viewFeedback(resume)
            },
            onDelete = { resume ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.resume_delete_confirm_title)
                    .setMessage(R.string.resume_delete_confirm_message)
                    .setNegativeButton(R.string.auth_cancel, null)
                    .setPositiveButton(R.string.resume_delete_action) { _, _ ->
                        viewModel.deleteResume(resume)
                    }
                    .show()
            }
        )

        binding.rvResumes.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = historyAdapter
        }

        stateBinder = StateViewBinder(
            contentView = binding.resumeContent,
            loadingBinding = binding.includeLoading,
            emptyBinding = binding.includeEmpty,
            errorBinding = binding.includeError,
            onRetry = { viewModel.loadResumes() }
        )

        binding.btnPickResumePdf.setOnClickListener {
            if (!viewModel.isAuthenticated) {
                Snackbar.make(binding.root, R.string.resume_auth_required, Snackbar.LENGTH_LONG).show()
                return@setOnClickListener
            }
            pickPdfLauncher.launch(arrayOf("application/pdf"))
        }

        observeState()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { uiState ->
                        stateBinder.render(uiState) { content ->
                            historyAdapter.submitList(content.resumes)
                            renderAnalysis(content.selectedAnalysis)
                        }
                    }
                }
                launch {
                    viewModel.isBusy.collect { busy ->
                        binding.resumeActionProgress.isVisible = busy
                        binding.btnPickResumePdf.isEnabled = !busy
                    }
                }
                launch {
                    viewModel.toastMessage.collect { msg ->
                        if (msg != null) {
                            Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
                            viewModel.consumeToast()
                        }
                    }
                }
            }
        }
    }

    private fun renderAnalysis(analysis: ResumeAnalysisDto?) {
        binding.cardAnalysisResult.isVisible = analysis != null
        if (analysis == null) return

        binding.txtAnalysisScore.text = getString(R.string.resume_score_format, analysis.score ?: 0)
        val rb = analysis.result.rubricBreakdown
        binding.txtRubricDetails.text = if (rb != null) {
            listOf(
                "Contact & profile: ${rb.contactClarity}/10",
                "Education clarity: ${rb.educationClarity}/10",
                "Skills relevance: ${rb.skillsRelevance}/15",
                "Projects & experience: ${rb.projectExperience}/25",
                "Achievements: ${rb.achievementEvidence}/15",
                "Readability & structure: ${rb.readabilityStructure}/15",
                "Links & completeness: ${rb.linksCompleteness}/10"
            ).joinToString("\n")
        } else {
            ""
        }

        binding.txtAnalysisSummary.text = analysis.result.summary
        binding.txtAnalysisStrengths.text = formatBullets(analysis.result.strengths)
        binding.txtAnalysisImprovements.text = formatBullets(analysis.result.improvements)
        binding.txtAnalysisMissing.text = formatBullets(analysis.result.missingOrUnclear)

        binding.chipGroupFoundSkills.removeAllViews()
        analysis.result.skillsFound.forEach { skill ->
            val chip = Chip(requireContext()).apply {
                text = skill
                isClickable = false
                isCheckable = false
            }
            binding.chipGroupFoundSkills.addView(chip)
        }

        binding.txtAnalysisEdits.text = if (analysis.result.suggestedEdits.isEmpty()) {
            "• No draft edits suggested."
        } else {
            analysis.result.suggestedEdits.joinToString("\n\n") { edit ->
                "[${edit.section}] ${edit.originalIssue}\nDraft suggestion: ${edit.suggestion}"
            }
        }

        binding.txtAnalysisDisclaimer.text = analysis.result.disclaimer
    }

    private fun formatBullets(items: List<String>): String =
        if (items.isEmpty()) "• None listed." else items.joinToString("\n") { "• $it" }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
