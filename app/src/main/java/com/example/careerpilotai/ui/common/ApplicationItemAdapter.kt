package com.example.careerpilotai.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.ItemPreviewApplicationBinding
import com.example.careerpilotai.domain.model.ApplicationItem

class ApplicationItemAdapter(
    private val onItemClick: ((ApplicationItem) -> Unit)? = null
) : RecyclerView.Adapter<ApplicationItemAdapter.ApplicationViewHolder>() {

    private val items = mutableListOf<ApplicationItem>()

    fun submitList(applications: List<ApplicationItem>) {
        items.clear()
        items.addAll(applications)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ApplicationViewHolder {
        val binding = ItemPreviewApplicationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ApplicationViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: ApplicationViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ApplicationViewHolder(
        private val binding: ItemPreviewApplicationBinding,
        private val onItemClick: ((ApplicationItem) -> Unit)?
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ApplicationItem) {
            val ctx = binding.root.context
            binding.txtAppRole.text = item.roleTitle
            binding.txtAppCompany.text = item.companyName
            binding.chipAppStatus.text = item.status.displayLabel
            binding.txtAppNote.text = item.notes.orEmpty()
            binding.txtAppNote.isVisible = !item.notes.isNullOrBlank()

            val metaParts = buildList {
                if (!item.appliedAt.isNullOrBlank()) add(item.appliedAt)
                if (item.isLocalOnly) add(ctx.getString(R.string.tracker_local_only_badge))
            }
            binding.txtAppDate.text = metaParts.joinToString(" • ")
            binding.txtAppDate.isVisible = metaParts.isNotEmpty()

            binding.root.setOnClickListener { onItemClick?.invoke(item) }
        }
    }
}

