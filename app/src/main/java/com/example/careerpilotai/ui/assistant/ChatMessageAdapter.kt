package com.example.careerpilotai.ui.assistant

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.careerpilotai.R
import com.example.careerpilotai.databinding.ItemChatMessageBinding

data class ChatUiMessage(
    val id: String,
    val isUser: Boolean,
    val content: String
)

class ChatMessageAdapter : RecyclerView.Adapter<ChatMessageAdapter.ViewHolder>() {

    private val messages = mutableListOf<ChatUiMessage>()

    fun submitList(list: List<ChatUiMessage>) {
        messages.clear()
        messages.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemChatMessageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(messages[position])
    }

    override fun getItemCount(): Int = messages.size

    class ViewHolder(
        private val binding: ItemChatMessageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ChatUiMessage) {
            val ctx = binding.root.context
            binding.chatRowRoot.gravity = if (item.isUser) Gravity.END else Gravity.START

            if (item.isUser) {
                binding.cardBubble.setCardBackgroundColor(
                    ContextCompat.getColor(ctx, R.color.cp_primary)
                )
                binding.cardBubble.strokeColor = ContextCompat.getColor(ctx, R.color.cp_primary)
                binding.txtChatRole.text = "You"
                binding.txtChatRole.setTextColor(ContextCompat.getColor(ctx, R.color.cp_on_primary))
                binding.txtChatBody.setTextColor(ContextCompat.getColor(ctx, R.color.cp_on_primary))
            } else {
                binding.cardBubble.setCardBackgroundColor(
                    ContextCompat.getColor(ctx, R.color.cp_surface)
                )
                binding.cardBubble.strokeColor = ContextCompat.getColor(ctx, R.color.cp_ai_accent)
                binding.txtChatRole.text = "CareerPilot AI"
                binding.txtChatRole.setTextColor(ContextCompat.getColor(ctx, R.color.cp_ai_accent))
                binding.txtChatBody.setTextColor(ContextCompat.getColor(ctx, R.color.cp_text_primary))
            }
            binding.txtChatBody.text = item.content
        }
    }
}

