package com.example.careerpilotai.ui.interview

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.careerpilotai.data.remote.dto.InterviewSessionDto
import com.example.careerpilotai.databinding.ItemInterviewHistoryBinding

class InterviewHistoryAdapter(
    private val onSelect: (InterviewSessionDto) -> Unit
) : RecyclerView.Adapter<InterviewHistoryAdapter.ViewHolder>() {

    private val items = mutableListOf<InterviewSessionDto>()

    fun submitList(list: List<InterviewSessionDto>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemInterviewHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding, onSelect)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(
        private val binding: ItemInterviewHistoryBinding,
        private val onSelect: (InterviewSessionDto) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(session: InterviewSessionDto) {
            binding.txtHistoryRole.text = "${session.roleCategory} • ${session.difficulty}"
            val answered = session.answers.size
            val total = session.questions.size
            val evalLabel = if (session.evaluation != null) "Evaluated" else "In progress"
            binding.txtHistoryMeta.text = "$answered/$total answered • $evalLabel"
            binding.root.setOnClickListener { onSelect(session) }
        }
    }
}

