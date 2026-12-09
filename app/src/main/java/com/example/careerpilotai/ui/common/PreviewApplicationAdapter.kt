package com.example.careerpilotai.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.careerpilotai.data.local.PreviewApplication
import com.example.careerpilotai.databinding.ItemPreviewApplicationBinding

class PreviewApplicationAdapter :
    RecyclerView.Adapter<PreviewApplicationAdapter.ApplicationViewHolder>() {

    private val items = mutableListOf<PreviewApplication>()

    fun submitList(applications: List<PreviewApplication>) {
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
        return ApplicationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ApplicationViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ApplicationViewHolder(
        private val binding: ItemPreviewApplicationBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PreviewApplication) {
            binding.txtAppRole.text = item.roleTitle
            binding.txtAppCompany.text = item.companyName
            binding.chipAppStatus.text = item.status.label
            binding.txtAppNote.text = item.note
            binding.txtAppDate.text = item.updatedDate
        }
    }
}

