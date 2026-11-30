package com.platojobs.life.feature.orders

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.platojobs.life.R
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderStatus
import com.platojobs.life.core.ui.loadCover
import com.platojobs.life.core.ui.orderStatusColor
import com.platojobs.life.core.ui.orderStatusText
import com.platojobs.life.core.util.Formatters
import com.platojobs.life.databinding.ItemOrderActionBinding
import com.platojobs.life.databinding.ItemOrderBinding

data class OrderRow(val order: Order, val reviewed: Boolean)

class OrdersAdapter(
    private val onClick: (Order) -> Unit,
    private val onAction: (Order, Action) -> Unit
) : ListAdapter<OrderRow, OrdersAdapter.VH>(diff) {

    enum class Action { PAY, CANCEL, COMPLETE, AGAIN, REVIEW, REFUND }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(row: OrderRow) {
            val order = row.order
            val context = binding.root.context
            binding.tvMerchant.text = order.merchantName
            binding.tvStatus.setText(orderStatusText(order.status))
            binding.tvStatus.setTextColor(ContextCompat.getColor(context, orderStatusColor(order.status)))
            binding.tvItems.text = order.items.joinToString("、") { "${it.name} ×${it.quantity}" }
            binding.tvTime.text = Formatters.dateTime(order.createdAt)
            binding.tvAppointment.isVisible = order.appointmentAt > 0L
            binding.tvAppointment.text = context.getString(
                R.string.order_list_appointment,
                Formatters.appointment(order.appointmentAt)
            )
            binding.tvTotal.text = context.getString(
                R.string.order_detail_amount
            ) + " " + Formatters.money(order.totalYuan)
            binding.ivCover.loadCover(order.coverKey)
            binding.root.setOnClickListener { onClick(order) }

            binding.actionsContainer.removeAllViews()
            when (order.status) {
                OrderStatus.PENDING -> {
                    addAction(order, Action.CANCEL, R.string.orders_cancel, primary = false)
                    addAction(order, Action.PAY, R.string.orders_pay, primary = true)
                }
                OrderStatus.ONGOING -> {
                    addAction(order, Action.REFUND, R.string.orders_refund, primary = false)
                    addAction(order, Action.COMPLETE, R.string.orders_confirm_use, primary = true)
                }
                OrderStatus.DONE -> {
                    addAction(order, Action.AGAIN, R.string.orders_again, primary = false)
                    if (!row.reviewed) {
                        addAction(order, Action.REVIEW, R.string.orders_review, primary = true)
                    }
                }
                else -> {
                    addAction(order, Action.AGAIN, R.string.orders_again, primary = false)
                }
            }
        }

        private fun addAction(order: Order, action: Action, label: Int, primary: Boolean) {
            val context = binding.root.context
            val button = ItemOrderActionBinding.inflate(
                LayoutInflater.from(context), binding.actionsContainer, false
            ).root
            button.setText(label)
            if (primary) {
                button.backgroundTintList = ContextCompat.getColorStateList(context, R.color.primary)
                button.setTextColor(ContextCompat.getColor(context, R.color.white))
                button.strokeWidth = 0
            } else {
                button.setTextColor(ContextCompat.getColor(context, R.color.on_surface))
            }
            button.setOnClickListener { onAction(order, action) }
            binding.actionsContainer.addView(button)
        }
    }

    companion object {
        private val diff = object : DiffUtil.ItemCallback<OrderRow>() {
            override fun areItemsTheSame(oldItem: OrderRow, newItem: OrderRow) =
                oldItem.order.id == newItem.order.id

            override fun areContentsTheSame(oldItem: OrderRow, newItem: OrderRow) =
                oldItem == newItem
        }
    }
}
