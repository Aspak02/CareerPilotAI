package com.example.careerpilotai.ui.profile

import android.content.Intent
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
import com.example.careerpilotai.CareerPilotApp
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.DialogEditProfileBinding
import com.example.careerpilotai.databinding.FragmentProfileBinding
import com.example.careerpilotai.ui.auth.AuthActivity
import com.example.careerpilotai.ui.common.StateViewBinder
import com.example.careerpilotai.ui.common.UiState
import com.example.careerpilotai.ui.onboarding.OnboardingActivity
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels {
        val app = requireActivity().application as CareerPilotApp
        ProfileViewModel.Factory(app.authGateway, app.userRepository, app.appPreferences)
    }

    private lateinit var stateBinder: StateViewBinder
    private var currentModel: ProfileDisplayModel? = null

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

        stateBinder = StateViewBinder(
            contentView = binding.profileContent,
            loadingBinding = binding.includeLoading,
            emptyBinding = binding.includeEmpty,
            errorBinding = binding.includeError,
            offlineBinding = binding.includeOffline,
            onRetry = { viewModel.loadProfile() }
        )

        setupClicks()
        observeState()
    }

    private fun setupClicks() {
        val app = requireActivity().application as CareerPilotApp

        binding.btnEditProfile.setOnClickListener {
            val model = currentModel ?: return@setOnClickListener
            if (!model.isLiveSession) {
                Snackbar.make(binding.root, R.string.profile_preview_session_notice, Snackbar.LENGTH_LONG)
                    .show()
                return@setOnClickListener
            }
            showEditDialog(model)
        }

        binding.btnPrivacyControls.setOnClickListener {
            val model = currentModel ?: return@setOnClickListener
            if (!model.isLiveSession) {
                Snackbar.make(binding.root, R.string.profile_preview_session_notice, Snackbar.LENGTH_LONG)
                    .show()
                return@setOnClickListener
            }
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_delete_confirm_title)
                .setMessage(R.string.profile_delete_confirm_message)
                .setNegativeButton(R.string.auth_cancel, null)
                .setPositiveButton(R.string.profile_delete_confirm_action) { _, _ ->
                    viewModel.deleteAccount()
                }
                .show()
        }

        binding.btnHelpAbout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_help_item)
                .setMessage(R.string.profile_about_message)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }

        binding.btnReplayOnboarding.setOnClickListener {
            app.appPreferences.isOnboardingCompleted = false
            startActivity(Intent(requireContext(), OnboardingActivity::class.java))
            requireActivity().finish()
        }

        binding.btnSignOutPreview.setOnClickListener {
            viewModel.signOut()
            navigateToAuth()
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { uiState ->
                        stateBinder.render(uiState) { model ->
                            currentModel = model
                            renderProfile(model)
                        }
                    }
                }

                launch {
                    viewModel.actionEvent.collect { event ->
                        when (event) {
                            ProfileActionEvent.Updated -> {
                                Snackbar.make(binding.root, R.string.profile_updated, Snackbar.LENGTH_SHORT)
                                    .show()
                                viewModel.consumeActionEvent()
                            }

                            ProfileActionEvent.AccountDeleted -> {
                                viewModel.consumeActionEvent()
                                navigateToAuth()
                            }

                            is ProfileActionEvent.Error -> {
                                Snackbar.make(binding.root, event.message, Snackbar.LENGTH_LONG).show()
                                viewModel.consumeActionEvent()
                            }

                            null -> Unit
                        }
                    }
                }
            }
        }
    }

    private fun renderProfile(model: ProfileDisplayModel) {
        val displayName = model.displayName.ifBlank { getString(R.string.dashboard_guest_name) }
        binding.txtProfileName.text = displayName
        binding.txtProfileEmail.text = model.email.ifBlank { getString(R.string.badge_sample_preview) }
        binding.txtProfileInitials.text = displayName.take(1).uppercase()

        binding.txtSessionBadge.isVisible = !model.isLiveSession

        val detailLines = listOfNotNull(
            model.headline,
            model.location,
            model.educationLevel,
            model.experienceLevel,
            model.careerSummary
        ).filter { it.isNotBlank() }

        binding.txtCareerDetails.text = if (detailLines.isEmpty()) {
            getString(
                if (model.isLiveSession) R.string.profile_details_empty else R.string.profile_preview_session_notice
            )
        } else {
            detailLines.joinToString("\n")
        }

        binding.chipGroupSkills.removeAllViews()
        binding.txtSkillsEmpty.isVisible = model.skills.isEmpty()
        model.skills.forEach { skill ->
            val chip = Chip(requireContext()).apply {
                text = skill
                isClickable = false
                isCheckable = false
            }
            binding.chipGroupSkills.addView(chip)
        }
    }

    private fun showEditDialog(model: ProfileDisplayModel) {
        val dialogBinding = DialogEditProfileBinding.inflate(layoutInflater)
        dialogBinding.etEditName.setText(model.displayName)
        dialogBinding.etEditHeadline.setText(model.headline.orEmpty())
        dialogBinding.etEditLocation.setText(model.location.orEmpty())
        dialogBinding.etEditEducation.setText(model.educationLevel.orEmpty())
        dialogBinding.etEditExperience.setText(model.experienceLevel.orEmpty())
        dialogBinding.etEditSummary.setText(model.careerSummary.orEmpty())
        dialogBinding.etEditSkills.setText(model.skills.joinToString(", "))

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_edit_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.auth_cancel, null)
            .setPositiveButton(R.string.profile_save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dialogBinding.etEditName.text?.toString().orEmpty()
                if (name.isBlank()) {
                    dialogBinding.tilEditName.error = getString(R.string.error_name_required)
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewModel.updateProfile(
                    displayName = name,
                    headline = dialogBinding.etEditHeadline.text?.toString(),
                    location = dialogBinding.etEditLocation.text?.toString(),
                    educationLevel = dialogBinding.etEditEducation.text?.toString(),
                    experienceLevel = dialogBinding.etEditExperience.text?.toString(),
                    careerSummary = dialogBinding.etEditSummary.text?.toString(),
                    skillsCsv = dialogBinding.etEditSkills.text?.toString().orEmpty()
                )
            }
        }
        dialog.show()
    }

    private fun navigateToAuth() {
        val intent = Intent(requireContext(), AuthActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        requireActivity().finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
