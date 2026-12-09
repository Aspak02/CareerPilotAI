package com.example.careerpilotai.ui.jobs

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import androidx.core.view.isVisible
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.DialogJobDetailBinding
import com.example.careerpilotai.domain.model.JobItem
import com.example.careerpilotai.ui.tracker.ApplicationValidator
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

object JobDetailDialogHelper {

    fun show(
        context: Context,
        anchorView: View,
        job: JobItem,
        onToggleSave: (JobItem) -> Unit,
        onTrackManually: (JobItem) -> Unit
    ) {
        val binding = DialogJobDetailBinding.inflate(LayoutInflater.from(context))
        binding.txtDetailDemoBadge.isVisible = job.isDemo
        binding.txtDetailTitle.text = job.title
        binding.txtDetailCompany.text = job.companyName
        binding.txtDetailMeta.text = "${job.location} • ${job.jobType} • ${job.experienceLevel}"
        binding.txtDetailSource.text = context.getString(R.string.job_source_format, job.sourceName)
        binding.txtDetailDescription.text = job.description

        val dialog = MaterialAlertDialogBuilder(context)
            .setView(binding.root)
            .setNegativeButton(android.R.string.ok, null)
            .setNeutralButton(if (job.isSaved) R.string.job_saved else R.string.job_save) { _, _ ->
                onToggleSave(job)
            }
            .create()

        binding.btnDetailOpenLink.setOnClickListener {
            val url = job.applyUrl
            if (url.isNullOrBlank() || !ApplicationValidator.isValidHttpUrl(url)) {
                Snackbar.make(anchorView, R.string.job_invalid_apply_url, Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }

        binding.btnDetailTrack.setOnClickListener {
            dialog.dismiss()
            onTrackManually(job)
        }

        dialog.show()
    }
}

