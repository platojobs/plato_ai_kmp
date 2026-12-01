package com.platojobs.life.core.model

/**
 * 领域模型：与网络 DTO、Room 实体解耦，UI 层只依赖这些类型。
 */
data class Merchant(
    val id: String,
    val name: String,
    val category: String,
    val categoryLabel: String,
    val coverKey: String,
    val rating: Double,
    val ratingCount: Int,
    val perCapita: Int,
    val distanceMeters: Int,
    val monthlySales: Int,
    val tags: List<String>,
    val address: String,
    val phone: String,
    val businessHours: String,
    val latitude: Double,
    val longitude: Double,
    val tasteScore: Double,
    val serviceScore: Double,
    val envScore: Double,
    val services: List<ServiceItem>,
    val coupons: List<Coupon>,
    val favorite: Boolean = false
) {
    val ratingText: String get() = String.format("%.1f", rating)
    val distanceText: String
        get() = if (distanceMeters >= 1000) {
            String.format("%.1fkm", distanceMeters / 1000f)
        } else {
            "${distanceMeters}m"
        }
}

data class ServiceItem(
    val id: String,
    val name: String,
    val description: String,
    val priceYuan: Int,
    val durationMinutes: Int
)

data class Coupon(
    val id: String,
    val merchantId: String,
    val merchantName: String,
    val title: String,
    val amountYuan: Int,
    val thresholdYuan: Int,
    val expiresAt: Long
)

data class Banner(
    val id: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val emoji: String,
    val style: String,
    /** 点击后搜索的关键词，留空则回退到标题。 */
    val keyword: String = "",
    /** 点击后直达的商家，优先级高于关键词。 */
    val merchantId: String = ""
)

data class Category(
    val id: String,
    val name: String,
    val emoji: String,
    val background: String
)

data class FlashDeal(
    val merchantId: String,
    val title: String,
    val priceYuan: Int,
    val originalYuan: Int,
    val tag: String
)

data class UserCoupon(
    val id: String,
    val merchantId: String,
    val merchantName: String,
    val title: String,
    val amountYuan: Int,
    val thresholdYuan: Int,
    val expiresAt: Long,
    val claimedAt: Long,
    val usedAt: Long = 0L,
    val orderId: String = ""
) {
    val isUsed: Boolean get() = usedAt > 0L

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean = expiresAt <= now

    /** 是否可用于该商家、该小计金额的订单。 */
    fun isUsableFor(
        merchantId: String,
        subtotalYuan: Int,
        now: Long = System.currentTimeMillis()
    ): Boolean = !isUsed && !isExpired(now) &&
        this.merchantId == merchantId && subtotalYuan >= thresholdYuan

    /** 本券能抵扣的金额，最多抵扣到 0 元。 */
    fun discountFor(subtotalYuan: Int): Int = amountYuan.coerceAtMost(subtotalYuan)
}

data class Address(
    val id: Long,
    val name: String,
    val phone: String,
    val region: String,
    val detail: String,
    val isDefault: Boolean
)

object OrderStatus {
    const val PENDING = "PENDING"
    const val ONGOING = "ONGOING"
    const val DONE = "DONE"
    const val CANCELED = "CANCELED"

    /** 已支付但未使用的订单申请退款后的状态，与取消区分展示。 */
    const val REFUNDED = "REFUNDED"
}

data class Order(
    val id: String,
    val merchantId: String,
    val merchantName: String,
    val coverKey: String,
    val items: List<OrderItem>,
    /** 实付金额（已扣除优惠券）。 */
    val totalYuan: Int,
    val status: String,
    val createdAt: Long,
    val contactName: String,
    val contactPhone: String,
    /** 联系地址，形如「上海市 静安区 xx路 1 号」，为空表示未填写。 */
    val contactAddress: String = "",
    /** 预约到店时间，0 表示尽快到店、无需预约。 */
    val appointmentAt: Long = 0L,
    /** 支付方式代码（WECHAT / ALIPAY / BALANCE），空表示未选择。 */
    val payMethod: String = "",
    val note: String,
    val couponId: String = "",
    val couponTitle: String = "",
    val discountYuan: Int = 0
) {
    val itemCount: Int get() = items.sumOf { it.quantity }

    /** 优惠前金额。 */
    val subtotalYuan: Int get() = totalYuan + discountYuan
}

data class OrderItem(
    val serviceId: String,
    val name: String,
    val priceYuan: Int,
    val quantity: Int
)

/** 用户对已完成订单的评价，一笔订单最多一条。 */
data class Review(
    val orderId: String,
    val merchantId: String,
    /** 1~5 星。 */
    val rating: Int,
    val content: String,
    val createdAt: Long
)

data class Message(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val read: Boolean
)

object MessageType {
    const val ORDER = "ORDER"
    const val PROMO = "PROMO"
    const val SYSTEM = "SYSTEM"
}
