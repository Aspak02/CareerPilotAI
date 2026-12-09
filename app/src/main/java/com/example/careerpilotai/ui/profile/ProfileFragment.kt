package com.example.careerpilotai.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.careerpilotai.R
import com.example.careerpilotai.data.local.AppPreferences
import com.example.careerpilotai.data.local.PreviewSampleData
import com.example.careerpilotai.databinding.FragmentProfileBinding
import com.example.careerpilotai.ui.auth.AuthActivity
import com.example.careerpilotai.ui.onboarding.OnboardingActivity
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = AppPreferences(requireContext())
        val name = prefs.previewDisplayName.ifBlank { getString(R.string.dashboard_guest_name) }
        val email = prefs.previewEmail.ifBlank { getString(R.string.badge_sample_preview) }

        binding.txtProfileName.text = name
        binding.txtProfileEmail.text = email
        binding.txtProfileInitials.text = name.take(1).uppercase()

        PreviewSampleData.sampleSkills.forEach { skill ->
            val chip = Chip(requireContext()).apply {
                text = skill
                isClickable = false
                isCheckable = false
            }
            binding.chipGroupSkills.addView(chip)
        }

        binding.btnPrivacyControls.setOnClickListener {
            Snackbar.make(binding.root, R.string.banner_preview_data_notice, Snackbar.LENGTH_SHORT).show()
        }

        binding.btnHelpAbout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_help_item)
                .setMessage(R.string.profile_about_message)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }

        binding.btnReplayOnboarding.setOnClickListener {
            prefs.isOnboardingCompleted = false
            startActivity(Intent(requireContext(), OnboardingActivity::class.java))
            requireActivity().finish()
        }

        binding.btnSignOutPreview.setOnClickListener {
            prefs.signOutPreview()
            val intent = Intent(requireContext(), AuthActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            requireActivity().finish()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

