package com.example.careerpilotai.ui.tracker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.careerpilotai.CareerPilotApp
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.DialogApplicationEditorBinding
import com.example.careerpilotai.databinding.FragmentActivityTrackerBinding
import com.example.careerpilotai.domain.model.ApplicationItem
import com.example.careerpilotai.domain.model.ApplicationStatus
import com.example.careerpilotai.ui.common.ApplicationItemAdapter
import com.example.careerpilotai.ui.common.StateViewBinder
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ActivityTrackerFragment : Fragment() {

    private var _binding: FragmentActivityTrackerBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ActivityTrackerViewModel by viewModels {
        val app = requireActivity().application as CareerPilotApp
        ActivityTrackerViewModel.Factory(app.applicationsRepository)
    }

    private lateinit var adapter: ApplicationItemAdapter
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

        adapter = ApplicationItemAdapter { existing ->
            showApplicationEditorDialog(existing)
        }
        binding.rvApplications.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@ActivityTrackerFragment.adapter
        }

        stateBinder = StateViewBinder(
            contentView = binding.rvApplications,
            loadingBinding = binding.includeLoading,
            emptyBinding = binding.includeEmpty,
            errorBinding = binding.includeError,
            offlineBinding = binding.includeOffline,
            onRetry = { viewModel.loadApplications() },
            onEmptyAction = {
                binding.chipStatusAll.isChecked = true
                viewModel.setFilter(null)
            }
        )

        binding.trackerStatusChips.setOnCheckedStateChangeListener { _, checkedIds ->
            val status = when (checkedIds.firstOrNull()) {
                R.id.chipStatusSaved -> ApplicationStatus.SAVED
                R.id.chipStatusApplied -> ApplicationStatus.APPLIED
                R.id.chipStatusAssessment -> ApplicationStatus.ASSESSMENT
                R.id.chipStatusInterview -> ApplicationStatus.INTERVIEW
                R.id.chipStatusOffer -> ApplicationStatus.OFFER
                R.id.chipStatusRejected -> ApplicationStatus.REJECTED
                R.id.chipStatusWithdrawn -> ApplicationStatus.WITHDRAWN
                else -> null
            }
            viewModel.setFilter(status)
        }

        binding.btnAddApplication.setOnClickListener {
            showApplicationEditorDialog(null)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { uiState ->
                        stateBinder.render(uiState) { list ->
                            adapter.submitList(list)
                        }
                    }
                }
                launch {
                    viewModel.toastMessage.collect { msg ->
                        if (msg != null) {
                            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
                            viewModel.consumeToast()
                        }
                    }
                }
            }
        }
    }

    private fun showApplicationEditorDialog(existing: ApplicationItem?) {
        val dialogBinding = DialogApplicationEditorBinding.inflate(layoutInflater)
        val statuses = ApplicationStatus.entries
        val statusLabels = statuses.map { it.displayLabel }
        val dropdownAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            statusLabels
        )
        dialogBinding.actvAppStatus.setAdapter(dropdownAdapter)

        var selectedStatus = existing?.status ?: ApplicationStatus.APPLIED
        dialogBinding.actvAppStatus.setText(selectedStatus.displayLabel, false)
        dialogBinding.actvAppStatus.setOnItemClickListener { _, _, position, _ ->
            selectedStatus = statuses[position]
        }

        if (existing != null) {
            dialogBinding.etAppCompany.setText(existing.companyName)
            dialogBinding.etAppRole.setText(existing.roleTitle)
            dialogBinding.etAppUrl.setText(existing.sourceUrl.orEmpty())
            dialogBinding.etAppDate.setText(existing.appliedAt.orEmpty())
            dialogBinding.etAppNotes.setText(existing.notes.orEmpty())
        }

        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) R.string.tracker_create_title else R.string.tracker_edit_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.auth_cancel, null)
            .setPositiveButton(R.string.tracker_save, null)

        if (existing != null) {
            builder.setNeutralButton(R.string.tracker_delete) { _, _ ->
                MaterialAlertDialogBuilder(requireContext())
                    .setMessage(R.string.tracker_delete_confirm)
                    .setNegativeButton(R.string.auth_cancel, null)
                    .setPositiveButton(R.string.tracker_delete) { _, _ ->
                        viewModel.deleteApplication(existing)
                    }
                    .show()
            }
        }

        val dialog = builder.create()
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val company = dialogBinding.etAppCompany.text?.toString().orEmpty()
                val role = dialogBinding.etAppRole.text?.toString().orEmpty()
                val url = dialogBinding.etAppUrl.text?.toString()
                val date = dialogBinding.etAppDate.text?.toString()
                val notes = dialogBinding.etAppNotes.text?.toString()

                val validation = ApplicationValidator.validate(
                    companyName = company,
                    roleTitle = role,
                    sourceUrl = url,
                    appliedAt = date,
                    status = selectedStatus
                )

                dialogBinding.tilAppCompany.error = when (validation.companyError) {
                    ApplicationValidator.ValidationError.COMPANY_REQUIRED ->
                        getString(R.string.error_company_required)
                    else -> null
                }
                dialogBinding.tilAppRole.error = when (validation.roleError) {
                    ApplicationValidator.ValidationError.ROLE_REQUIRED ->
                        getString(R.string.error_role_required)
                    else -> null
                }
                dialogBinding.tilAppUrl.error = when (validation.urlError) {
                    ApplicationValidator.ValidationError.INVALID_URL ->
                        getString(R.string.error_url_invalid)
                    else -> null
                }
                dialogBinding.tilAppDate.error = when (validation.dateError) {
                    ApplicationValidator.ValidationError.INVALID_DATE ->
                        getString(R.string.error_date_invalid)
                    else -> null
                }

                if (!validation.isValid) {
                    return@setOnClickListener
                }

                dialog.dismiss()
                if (existing == null) {
                    viewModel.createApplication(company, role, url, selectedStatus, date, notes)
                } else {
                    viewModel.updateApplication(existing, company, role, url, selectedStatus, date, notes)
                }
            }
        }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
