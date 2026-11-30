package com.platojobs.life.feature.messages

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.platojobs.life.R
import com.platojobs.life.core.model.Message
import com.platojobs.life.core.model.MessageType
import com.platojobs.life.core.util.Formatters
import com.platojobs.life.databinding.ItemMessageBinding

class MessageAdapter(
    private val onClick: (Message) -> Unit
) : ListAdapter<Message, MessageAdapter.VH>(diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val message = getItem(position)
        holder.bind(message)
        holder.binding.root.setOnClickListener { onClick(message) }
    }

    class VH(val binding: ItemMessageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: Message) {
            val context = binding.root.context
            binding.tvTitle.text = message.title
            binding.tvBody.text = message.body
            binding.tvTime.text = Formatters.relativeTime(message.createdAt)
            binding.viewUnread.isVisible = !message.read

            val (icon, bg) = when (message.type) {
                MessageType.ORDER -> R.drawable.ic_order to R.drawable.bg_circle_orange
                MessageType.PROMO -> R.drawable.ic_coupon to R.drawable.bg_circle_pink
                else -> R.drawable.ic_notification to R.drawable.bg_circle_blue
            }
            binding.ivType.setImageResource(icon)
            binding.iconContainer.setBackgroundResource(bg)
            binding.ivType.alpha = if (message.read) 0.6f else 1f
            binding.tvTitle.alpha = if (message.read) 0.75f else 1f
            binding.tvBody.alpha = if (message.read) 0.7f else 1f
        }
    }

    companion object {
        private val diff = object : DiffUtil.ItemCallback<Message>() {
            override fun areItemsTheSame(oldItem: Message, newItem: Message) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Message, newItem: Message) = oldItem == newItem
        }
    }
}
