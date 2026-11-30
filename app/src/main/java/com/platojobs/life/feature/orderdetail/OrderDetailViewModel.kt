package com.platojobs.life.feature.orderdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.MessageRepository
import com.platojobs.life.core.data.OrderRepository
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderStatus
import com.platojobs.life.core.notification.NotificationHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OrderDetailViewModel(
    orderId: String,
    private val orderRepository: OrderRepository,
    private val messageRepository: MessageRepository,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    val order: StateFlow<Order?> = orderRepository.observeOrder(orderId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun pay() {
        val current = order.value ?: return
        viewModelScope.launch {
            orderRepository.updateStatus(current.id, OrderStatus.ONGOING)
            val paid = current.copy(status = OrderStatus.ONGOING)
            messageRepository.addOrderMessage(
                paid,
                "支付成功",
                "${current.merchantName} 订单已支付，到店出示订单编号 ${current.id} 即可使用。"
            )
            notificationHelper.notifyOrderPaid(paid)
        }
    }

    fun cancel() {
        val current = order.value ?: return
        viewModelScope.launch {
            orderRepository.updateStatus(current.id, OrderStatus.CANCELED)
        }
    }

    fun complete() {
        val current = order.value ?: return
        viewModelScope.launch {
            orderRepository.updateStatus(current.id, OrderStatus.DONE)
        }
    }
}
