package com.example.careerpilotai.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.careerpilotai.R
import com.example.careerpilotai.data.local.PreviewJob
import com.example.careerpilotai.databinding.ItemPreviewJobBinding

class PreviewJobAdapter(
    private val onJobClick: (PreviewJob) -> Unit,
    private val onToggleSave: (PreviewJob) -> Unit
) : RecyclerView.Adapter<PreviewJobAdapter.JobViewHolder>() {

    private val items = mutableListOf<PreviewJob>()

    fun submitList(jobs: List<PreviewJob>) {
        items.clear()
        items.addAll(jobs)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JobViewHolder {
        val binding = ItemPreviewJobBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return JobViewHolder(binding, onJobClick, onToggleSave)
    }

    override fun onBindViewHolder(holder: JobViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class JobViewHolder(
        private val binding: ItemPreviewJobBinding,
        private val onJobClick: (PreviewJob) -> Unit,
        private val onToggleSave: (PreviewJob) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(job: PreviewJob) {
            binding.txtJobTitle.text = job.title
            binding.txtJobCompany.text = job.company
            binding.txtJobMeta.text = "${job.location} • ${job.employmentType}"
            binding.txtJobLevel.text = job.experienceLevel
            binding.txtJobDemoBadge.isVisible = job.isDemo

            binding.btnSaveJob.setImageResource(
                if (job.isSaved) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
            )
            binding.btnSaveJob.contentDescription = binding.root.context.getString(
                if (job.isSaved) R.string.job_saved else R.string.job_save
            )

            binding.root.setOnClickListener { onJobClick(job) }
            binding.btnSaveJob.setOnClickListener { onToggleSave(job) }
        }
    }
}

