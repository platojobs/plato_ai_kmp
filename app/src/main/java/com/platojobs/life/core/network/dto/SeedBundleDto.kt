package com.platojobs.life.core.network.dto

data class SeedBundleDto(
    val version: Int = 1,
    val banners: List<BannerDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val flashDeals: List<FlashDealDto> = emptyList(),
    val merchants: List<MerchantDto> = emptyList(),
    val hotKeywords: List<String> = emptyList(),
    val messages: List<SeedMessageDto> = emptyList()
)

data class BannerDto(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val tag: String = "",
    val emoji: String = "",
    val style: String = "orange",
    val keyword: String = "",
    val merchantId: String = ""
)

data class CategoryDto(
    val id: String = "",
    val name: String = "",
    val emoji: String = "",
    val background: String = "orange"
)

data class FlashDealDto(
    val merchantId: String = "",
    val title: String = "",
    val priceYuan: Int = 0,
    val originalYuan: Int = 0,
    val tag: String = "限时"
)

data class MerchantDto(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val categoryLabel: String = "",
    val coverKey: String = "",
    val rating: Double = 0.0,
    val ratingCount: Int = 0,
    val perCapita: Int = 0,
    val distanceMeters: Int = 0,
    val monthlySales: Int = 0,
    val tags: List<String> = emptyList(),
    val address: String = "",
    val phone: String = "",
    val businessHours: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val tasteScore: Double = 0.0,
    val serviceScore: Double = 0.0,
    val envScore: Double = 0.0,
    val services: List<ServiceDto> = emptyList(),
    val coupons: List<CouponDto> = emptyList()
)

data class ServiceDto(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val priceYuan: Int = 0,
    val durationMinutes: Int = 0
)

data class CouponDto(
    val id: String = "",
    val title: String = "",
    val amountYuan: Int = 0,
    val thresholdYuan: Int = 0,
    val expiresInDays: Int = 30
)

data class SeedMessageDto(
    val id: String = "",
    val type: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val minutesAgo: Int = 60
)
