package com.example.careerpilotai.ui.interview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.careerpilotai.CareerPilotApp
import com.example.careerpilotai.R
import com.example.careerpilotai.data.remote.dto.InterviewSessionDto
import com.example.careerpilotai.databinding.FragmentMockInterviewBinding
import com.example.careerpilotai.ui.common.StateViewBinder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class MockInterviewFragment : Fragment() {

    private var _binding: FragmentMockInterviewBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MockInterviewViewModel by viewModels {
        val app = requireActivity().application as CareerPilotApp
        MockInterviewViewModel.Factory(app.authGateway, app.interviewsRepository)
    }

    private lateinit var historyAdapter: InterviewHistoryAdapter
    private lateinit var historyBinder: StateViewBinder

    private val roleOptions = listOf(
        "Android Developer",
        "Backend Node.js",
        "Full-Stack Web",
        "QA & Testing",
        "Behavioral / General"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMockInterviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRoleDropdown()
        setupHistoryList()
        setupClicks()
        observeState()
    }

    private fun setupRoleDropdown() {
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, roleOptions)
        binding.actvInterviewRole.setAdapter(adapter)
        binding.actvInterviewRole.setText(roleOptions.first(), false)
    }

    private fun setupHistoryList() {
        historyAdapter = InterviewHistoryAdapter { session ->
            viewModel.selectHistorySession(session)
        }
        binding.rvInterviewHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = historyAdapter
        }

        historyBinder = StateViewBinder(
            contentView = binding.rvInterviewHistory,
            loadingBinding = binding.includeLoading,
            emptyBinding = binding.includeEmpty,
            errorBinding = binding.includeError,
            onRetry = { viewModel.loadHistory() }
        )
    }

    private fun setupClicks() {
        binding.btnStartInterview.setOnClickListener {
            val role = binding.actvInterviewRole.text?.toString().orEmpty().ifBlank { roleOptions.first() }
            val difficulty = when (binding.chipGroupDifficulty.checkedChipId) {
                R.id.chipDiffIntermediate -> "Intermediate"
                R.id.chipDiffAdvanced -> "Advanced"
                else -> "Entry"
            }
            viewModel.startSession(role, difficulty)
        }

        binding.btnSaveAnswer.setOnClickListener {
            viewModel.submitCurrentAnswer(binding.etTypedAnswer.text?.toString().orEmpty())
        }

        binding.btnNextQuestion.setOnClickListener {
            viewModel.nextQuestion()
        }

        binding.btnEvaluateSession.setOnClickListener {
            viewModel.evaluateActiveSession()
        }

        binding.btnStartAnother.setOnClickListener {
            viewModel.resetActiveSession()
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.interviewBusyBar.isVisible = state.isBusy
                    binding.btnStartInterview.isEnabled = !state.isBusy
                    binding.btnSaveAnswer.isEnabled = !state.isBusy
                    binding.btnEvaluateSession.isEnabled = !state.isBusy

                    historyBinder.render(state.historyState) { items ->
                        historyAdapter.submitList(items)
                    }

                    renderActiveSession(state.activeSession, state.questionIndex)

                    if (state.toastMessage != null) {
                        Snackbar.make(binding.root, state.toastMessage, Snackbar.LENGTH_SHORT).show()
                        viewModel.consumeToast()
                    }
                }
            }
        }
    }

    private fun renderActiveSession(session: InterviewSessionDto?, index: Int) {
        if (session == null) {
            binding.cardInterviewSetup.isVisible = true
            binding.cardActiveSession.isVisible = false
            binding.cardEvaluation.isVisible = false
            return
        }

        val evaluation = session.evaluation
        if (evaluation != null) {
            binding.cardInterviewSetup.isVisible = false
            binding.cardActiveSession.isVisible = false
            binding.cardEvaluation.isVisible = true

            binding.txtEvalSummary.text = evaluation.overallSummary
            val details = buildString {
                append("Strengths:\n")
                evaluation.strengths.forEach { append("• ").append(it).append('\n') }
                append("\nImprovements:\n")
                evaluation.improvements.forEach { append("• ").append(it).append('\n') }
                if (evaluation.questionFeedback.isNotEmpty()) {
                    append("\nQuestion Notes:\n")
                    evaluation.questionFeedback.forEach { qf ->
                        append("[").append(qf.questionId).append("] ").append(qf.feedback)
                        append("\nTip: ").append(qf.tip).append("\n\n")
                    }
                }
            }.trim()
            binding.txtEvalDetails.text = details
            binding.txtEvalDisclaimer.text =
                evaluation.disclaimer ?: getString(R.string.interview_disclaimer)
            return
        }

        binding.cardInterviewSetup.isVisible = false
        binding.cardEvaluation.isVisible = false
        binding.cardActiveSession.isVisible = true

        val question = session.questions.getOrNull(index) ?: return
        binding.txtQuestionProgress.text = getString(
            R.string.interview_question_progress,
            index + 1,
            session.questions.size
        )
        binding.txtQuestionFocus.text = question.focusArea
        binding.txtQuestionPrompt.text = question.prompt

        val savedAnswer = session.answers.firstOrNull { it.questionId == question.id }?.answerText.orEmpty()
        if (binding.etTypedAnswer.text?.toString() != savedAnswer) {
            binding.etTypedAnswer.setText(savedAnswer)
        }
        binding.btnEvaluateSession.isEnabled = !viewModel.uiState.value.isBusy && session.answers.isNotEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
