package com.example.careerpilotai.ui.assistant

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
import com.example.careerpilotai.CareerPilotApp
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.FragmentCareerAssistantBinding
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class CareerAssistantFragment : Fragment() {

    private var _binding: FragmentCareerAssistantBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CareerAssistantViewModel by viewModels {
        val app = requireActivity().application as CareerPilotApp
        CareerAssistantViewModel.Factory(app.authGateway, app.aiRepository)
    }

    private lateinit var chatAdapter: ChatMessageAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCareerAssistantBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        chatAdapter = ChatMessageAdapter()
        binding.rvChatMessages.apply {
            layoutManager = LinearLayoutManager(requireContext()).apply {
                stackFromEnd = true
            }
            adapter = chatAdapter
        }

        binding.btnAssistantSend.setOnClickListener {
            val message = binding.etAssistantPrompt.text?.toString().orEmpty()
            if (message.isNotBlank() && viewModel.isAuthenticated) {
                binding.etAssistantPrompt.setText("")
            }
            viewModel.sendMessage(message)
        }

        binding.btnClearChat.setOnClickListener {
            viewModel.clearChat()
        }

        observeState()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.chatSendingBar.isVisible = state.isSending
                    binding.btnAssistantSend.isEnabled = !state.isSending
                    binding.cardChatEmpty.isVisible = state.messages.isEmpty()

                    chatAdapter.submitList(state.messages)
                    if (state.messages.isNotEmpty()) {
                        binding.rvChatMessages.scrollToPosition(state.messages.lastIndex)
                    }

                    renderSuggestions(
                        if (state.followUps.isNotEmpty()) {
                            state.followUps
                        } else if (state.messages.isEmpty()) {
                            listOf(
                                getString(R.string.assistant_starter_1),
                                getString(R.string.assistant_starter_2)
                            )
                        } else {
                            emptyList()
                        }
                    )

                    if (state.errorMessage != null) {
                        Snackbar.make(binding.root, state.errorMessage, Snackbar.LENGTH_LONG).show()
                        viewModel.consumeError()
                    }
                }
            }
        }
    }

    private fun renderSuggestions(items: List<String>) {
        binding.chipGroupFollowUps.removeAllViews()
        items.forEach { text ->
            val chip = Chip(requireContext()).apply {
                this.text = text
                setOnClickListener {
                    binding.etAssistantPrompt.setText(text)
                }
            }
            binding.chipGroupFollowUps.addView(chip)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
