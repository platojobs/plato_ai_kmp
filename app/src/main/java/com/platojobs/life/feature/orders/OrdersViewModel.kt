package com.platojobs.life.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.MessageRepository
import com.platojobs.life.core.data.OrderRepository
import com.platojobs.life.core.data.ReviewRepository
import com.platojobs.life.core.data.SeedRepository
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderStatus
import com.platojobs.life.core.notification.NotificationHelper
import com.platojobs.life.core.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class OrderFilter { ALL, PENDING, ONGOING, DONE, CANCELED }

private fun Order.matches(keyword: String): Boolean =
    merchantName.contains(keyword, ignoreCase = true) ||
        id.contains(keyword, ignoreCase = true) ||
        note.contains(keyword, ignoreCase = true) ||
        items.any { it.name.contains(keyword, ignoreCase = true) }

data class OrdersUiState(
    val orders: List<Order> = emptyList(),
    val filter: OrderFilter = OrderFilter.ALL,
    val query: String = "",
    val refreshing: Boolean = false,
    /** 已评价过的订单编号，用于在列表中切换「去评价 / 再来一单」。 */
    val reviewedOrderIds: Set<String> = emptySet()
)

class OrdersViewModel(
    private val orderRepository: OrderRepository,
    private val messageRepository: MessageRepository,
    private val notificationHelper: NotificationHelper,
    private val seedRepository: SeedRepository,
    private val reviewRepository: ReviewRepository
) : ViewModel() {

    private val filter = MutableStateFlow(OrderFilter.ALL)
    private val query = MutableStateFlow("")
    private val refreshing = MutableStateFlow(false)

    val state: StateFlow<OrdersUiState> = combine(
        orderRepository.observeOrders(),
        filter,
        refreshing,
        reviewRepository.observeReviewedOrderIds(),
        query
    ) { orders, currentFilter, isRefreshing, reviewedOrderIds, keyword ->
        val status = when (currentFilter) {
            OrderFilter.PENDING -> OrderStatus.PENDING
            OrderFilter.ONGOING -> OrderStatus.ONGOING
            OrderFilter.DONE -> OrderStatus.DONE
            OrderFilter.CANCELED -> OrderStatus.CANCELED
            OrderFilter.ALL -> null
        }
        val byStatus = when {
            status == null -> orders
            currentFilter == OrderFilter.CANCELED ->
                orders.filter { it.status == status || it.status == OrderStatus.REFUNDED }
            else -> orders.filter { it.status == status }
        }
        val trimmed = keyword.trim()
        OrdersUiState(
            orders = if (trimmed.isEmpty()) byStatus else byStatus.filter { it.matches(trimmed) },
            filter = currentFilter,
            query = trimmed,
            refreshing = isRefreshing,
            reviewedOrderIds = reviewedOrderIds
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrdersUiState())

    fun selectFilter(value: OrderFilter) {
        filter.value = value
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun pay(order: Order, payMethod: String, payMethodLabel: String) {
        viewModelScope.launch {
            orderRepository.markPaid(order.id, payMethod)
            val paid = order.copy(status = OrderStatus.ONGOING, payMethod = payMethod)
            val appointment = if (order.appointmentAt > 0L) {
                "，预约到店 ${Formatters.appointment(order.appointmentAt)}"
            } else {
                ""
            }
            messageRepository.addOrderMessage(
                paid,
                "支付成功",
                "${order.merchantName} 订单已使用${payMethodLabel}支付$appointment，" +
                    "到店出示订单编号 ${order.id} 即可使用。"
            )
            notificationHelper.notifyOrderPaid(paid)
        }
    }

    fun cancel(order: Order) {
        viewModelScope.launch {
            orderRepository.updateStatus(order.id, OrderStatus.CANCELED)
        }
    }

    /** 已支付未使用的订单申请退款：状态改为已退款，优惠券由仓库层退回。 */
    fun refund(order: Order) {
        if (order.status != OrderStatus.ONGOING) return
        viewModelScope.launch {
            orderRepository.updateStatus(order.id, OrderStatus.REFUNDED)
            val refunded = order.copy(status = OrderStatus.REFUNDED)
            messageRepository.addOrderMessage(
                refunded,
                "退款成功",
                "${order.merchantName} 订单已退款 ${Formatters.money(order.totalYuan)}，优惠券已退回。"
            )
        }
    }

    fun complete(order: Order) {
        viewModelScope.launch {
            orderRepository.updateStatus(order.id, OrderStatus.DONE)
        }
    }

    fun submitReview(order: Order, rating: Int, content: String) {
        viewModelScope.launch {
            reviewRepository.submit(order.id, order.merchantId, rating, content)
        }
    }

    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            seedRepository.ensureSeeded(forceRefresh = false)
            refreshing.value = false
        }
    }
}
