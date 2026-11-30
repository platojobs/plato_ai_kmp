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
    val style: String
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
    val claimedAt: Long
)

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
}

data class Order(
    val id: String,
    val merchantId: String,
    val merchantName: String,
    val coverKey: String,
    val items: List<OrderItem>,
    val totalYuan: Int,
    val status: String,
    val createdAt: Long,
    val contactName: String,
    val contactPhone: String,
    val note: String
) {
    val itemCount: Int get() = items.sumOf { it.quantity }
}

data class OrderItem(
    val serviceId: String,
    val name: String,
    val priceYuan: Int,
    val quantity: Int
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
