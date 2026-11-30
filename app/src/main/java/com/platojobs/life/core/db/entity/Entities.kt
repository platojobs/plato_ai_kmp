package com.platojobs.life.core.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "merchants",
    indices = [Index("category"), Index("favorite")]
)
data class MerchantEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val categoryLabel: String,
    val coverKey: String,
    val rating: Double,
    val ratingCount: Int,
    val perCapita: Int,
    val distanceMeters: Int,
    val monthlySales: Int,
    val tagsJson: String,
    val address: String,
    val phone: String,
    val businessHours: String,
    val latitude: Double,
    val longitude: Double,
    val tasteScore: Double,
    val serviceScore: Double,
    val envScore: Double,
    val servicesJson: String,
    val couponsJson: String,
    val favorite: Boolean,
    val sortIndex: Int,
    val updatedAt: Long
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val merchantId: String,
    val merchantName: String,
    val coverKey: String,
    val itemsJson: String,
    /** 订单实付金额（已扣除优惠券）。 */
    val totalYuan: Int,
    val status: String,
    val createdAt: Long,
    val contactName: String,
    val contactPhone: String,
    /** 下单时选择的联系地址，空表示未填写。 */
    @ColumnInfo(defaultValue = "''") val contactAddress: String = "",
    /** 预约到店时间（毫秒时间戳），0 表示尽快到店、无需预约。 */
    @ColumnInfo(defaultValue = "0") val appointmentAt: Long = 0L,
    /** 支付方式代码（WECHAT / ALIPAY / BALANCE），空表示未选择。 */
    @ColumnInfo(defaultValue = "''") val payMethod: String = "",
    val note: String,
    @ColumnInfo(defaultValue = "''") val couponId: String = "",
    @ColumnInfo(defaultValue = "''") val couponTitle: String = "",
    @ColumnInfo(defaultValue = "0") val discountYuan: Int = 0
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val read: Boolean
)

@Entity(tableName = "user_coupons")
data class UserCouponEntity(
    @PrimaryKey val id: String,
    val merchantId: String,
    val merchantName: String,
    val title: String,
    val amountYuan: Int,
    val thresholdYuan: Int,
    val expiresAt: Long,
    val claimedAt: Long,
    /** 使用时间，0 表示未使用。 */
    @ColumnInfo(defaultValue = "0") val usedAt: Long = 0L,
    /** 使用该券的订单编号，取消订单时按此退回。 */
    @ColumnInfo(defaultValue = "''") val orderId: String = ""
)

@Entity(tableName = "addresses")
data class AddressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val region: String,
    val detail: String,
    val isDefault: Boolean,
    val updatedAt: Long
)

/** 订单评价，一笔订单最多一条，因此以 orderId 作为主键。 */
@Entity(tableName = "reviews", indices = [Index("merchantId")])
data class ReviewEntity(
    @PrimaryKey val orderId: String,
    val merchantId: String,
    val rating: Int,
    val content: String,
    val createdAt: Long
)

/**
 * 首页运营内容（Banner / 品类 / 限时好价 / 热词）的本地缓存，按 key 存放 JSON。
 */
@Entity(tableName = "content_cache")
data class ContentCacheEntity(
    @PrimaryKey val key: String,
    val json: String,
    val updatedAt: Long
)
