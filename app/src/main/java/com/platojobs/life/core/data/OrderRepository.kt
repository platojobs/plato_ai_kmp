package com.platojobs.life.core.data

import androidx.room.withTransaction
import com.platojobs.life.core.db.AppDatabase
import com.platojobs.life.core.db.entity.OrderEntity
import com.platojobs.life.core.model.Merchant
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderItem
import com.platojobs.life.core.model.OrderStatus
import com.platojobs.life.core.model.UserCoupon
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class OrderRepository(
    private val database: AppDatabase,
    private val mapper: EntityMapper
) {
    private val orderDao = database.orderDao()
    private val couponDao = database.couponDao()

    fun observeOrders(): Flow<List<Order>> =
        orderDao.observeAll().map { list -> list.map(mapper::orderEntityToModel) }

    fun observeOrder(id: String): Flow<Order?> =
        orderDao.observeById(id).map { entity -> entity?.let(mapper::orderEntityToModel) }

    suspend fun getOrder(id: String): Order? =
        orderDao.getById(id)?.let(mapper::orderEntityToModel)

    fun observePendingCount(): Flow<Int> = orderDao.observeCount(OrderStatus.PENDING)

    fun observeTotalSpent(): Flow<Int> = orderDao.observeTotalSpent()

    suspend fun createOrder(
        merchant: Merchant,
        items: List<OrderItem>,
        contactName: String,
        contactPhone: String,
        contactAddress: String,
        appointmentAt: Long = 0L,
        note: String,
        coupon: UserCoupon? = null
    ): Order {
        val now = System.currentTimeMillis()
        val subtotal = items.sumOf { it.priceYuan * it.quantity }
        val usableCoupon = coupon?.takeIf { it.isUsableFor(merchant.id, subtotal, now) }
        if (coupon != null && usableCoupon == null) {
            throw IllegalStateException("优惠券已不可用")
        }
        val discount = usableCoupon?.discountFor(subtotal) ?: 0
        val order = OrderEntity(
            id = buildOrderId(now),
            merchantId = merchant.id,
            merchantName = merchant.name,
            coverKey = merchant.coverKey,
            itemsJson = mapper.orderItemsToJson(items),
            totalYuan = subtotal - discount,
            status = OrderStatus.PENDING,
            createdAt = now,
            contactName = contactName,
            contactPhone = contactPhone,
            contactAddress = contactAddress,
            appointmentAt = appointmentAt,
            note = note,
            couponId = usableCoupon?.id.orEmpty(),
            couponTitle = usableCoupon?.title.orEmpty(),
            discountYuan = discount
        )
        database.withTransaction {
            orderDao.upsert(order)
            if (usableCoupon != null) {
                val rows = couponDao.markUsed(usableCoupon.id, now, order.id)
                check(rows == 1) { "优惠券已不可用" }
            }
        }
        return mapper.orderEntityToModel(order)
    }

    suspend fun markPaid(id: String, payMethod: String) {
        orderDao.updatePaid(id, OrderStatus.ONGOING, payMethod)
    }

    suspend fun updateStatus(id: String, status: String) {
        database.withTransaction {
            orderDao.updateStatus(id, status)
            // 取消或退款后，把订单占用的优惠券退回，避免用户损失。
            if (status == OrderStatus.CANCELED || status == OrderStatus.REFUNDED) {
                couponDao.releaseByOrder(id)
            }
        }
    }

    private fun buildOrderId(now: Long): String {
        val time = SimpleDateFormat("yyyyMMddHHmmss", Locale.CHINA).format(Date(now))
        return "SG$time${Random.nextInt(100, 999)}"
    }
}
