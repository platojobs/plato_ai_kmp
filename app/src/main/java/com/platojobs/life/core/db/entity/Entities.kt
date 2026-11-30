package com.platojobs.life.core.db.entity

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
    val totalYuan: Int,
    val status: String,
    val createdAt: Long,
    val contactName: String,
    val contactPhone: String,
    val note: String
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
    val claimedAt: Long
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

/**
 * 首页运营内容（Banner / 品类 / 限时好价 / 热词）的本地缓存，按 key 存放 JSON。
 */
@Entity(tableName = "content_cache")
data class ContentCacheEntity(
    @PrimaryKey val key: String,
    val json: String,
    val updatedAt: Long
)
