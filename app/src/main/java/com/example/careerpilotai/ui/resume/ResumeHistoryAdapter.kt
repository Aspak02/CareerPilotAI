package com.example.careerpilotai.ui.resume

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.careerpilotai.data.remote.dto.ResumeItemDto
import com.example.careerpilotai.databinding.ItemResumeHistoryBinding

class ResumeHistoryAdapter(
    private val onAnalyze: (ResumeItemDto) -> Unit,
    private val onViewFeedback: (ResumeItemDto) -> Unit,
    private val onDelete: (ResumeItemDto) -> Unit
) : RecyclerView.Adapter<ResumeHistoryAdapter.ViewHolder>() {

    private val items = mutableListOf<ResumeItemDto>()

    fun submitList(list: List<ResumeItemDto>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemResumeHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding, onAnalyze, onViewFeedback, onDelete)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(
        private val binding: ItemResumeHistoryBinding,
        private val onAnalyze: (ResumeItemDto) -> Unit,
        private val onViewFeedback: (ResumeItemDto) -> Unit,
        private val onDelete: (ResumeItemDto) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ResumeItemDto) {
            binding.txtResumeFilename.text = item.originalFilename
            val sizeKb = (item.fileSizeBytes / 1024).coerceAtLeast(1)
            val statusLabel = if (item.hasAnalysis) "Analyzed" else "Not analyzed yet"
            binding.txtResumeMeta.text = "$sizeKb KB • $statusLabel"

            binding.btnResumeViewFeedback.isVisible = item.hasAnalysis
            binding.btnResumeAnalyze.setOnClickListener { onAnalyze(item) }
            binding.btnResumeViewFeedback.setOnClickListener { onViewFeedback(item) }
            binding.btnResumeDelete.setOnClickListener { onDelete(item) }
        }
    }
}

