package com.example.careerpilotai.ui.assistant

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.FragmentCareerAssistantBinding
import com.google.android.material.snackbar.Snackbar

class CareerAssistantFragment : Fragment() {

    private var _binding: FragmentCareerAssistantBinding? = null
    private val binding get() = _binding!!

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
        binding.btnAssistantSend.setOnClickListener {
            Snackbar.make(binding.root, R.string.assistant_preview_reply, Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

