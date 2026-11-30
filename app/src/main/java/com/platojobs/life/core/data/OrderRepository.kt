package com.platojobs.life.core.data

import com.platojobs.life.core.db.dao.OrderDao
import com.platojobs.life.core.db.entity.OrderEntity
import com.platojobs.life.core.model.Merchant
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderItem
import com.platojobs.life.core.model.OrderStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class OrderRepository(
    private val orderDao: OrderDao,
    private val mapper: EntityMapper
) {
    fun observeOrders(): Flow<List<Order>> =
        orderDao.observeAll().map { list -> list.map(mapper::orderEntityToModel) }

    fun observeOrder(id: String): Flow<Order?> =
        orderDao.observeById(id).map { entity -> entity?.let(mapper::orderEntityToModel) }

    fun observePendingCount(): Flow<Int> = orderDao.observeCount(OrderStatus.PENDING)

    fun observeTotalSpent(): Flow<Int> = orderDao.observeTotalSpent()

    suspend fun createOrder(
        merchant: Merchant,
        items: List<OrderItem>,
        contactName: String,
        contactPhone: String,
        note: String
    ): Order {
        val now = System.currentTimeMillis()
        val order = OrderEntity(
            id = buildOrderId(now),
            merchantId = merchant.id,
            merchantName = merchant.name,
            coverKey = merchant.coverKey,
            itemsJson = mapper.orderItemsToJson(items),
            totalYuan = items.sumOf { it.priceYuan * it.quantity },
            status = OrderStatus.PENDING,
            createdAt = now,
            contactName = contactName,
            contactPhone = contactPhone,
            note = note
        )
        orderDao.upsert(order)
        return mapper.orderEntityToModel(order)
    }

    suspend fun updateStatus(id: String, status: String) {
        orderDao.updateStatus(id, status)
    }

    private fun buildOrderId(now: Long): String {
        val time = SimpleDateFormat("yyyyMMddHHmmss", Locale.CHINA).format(Date(now))
        return "SG$time${Random.nextInt(100, 999)}"
    }
}
