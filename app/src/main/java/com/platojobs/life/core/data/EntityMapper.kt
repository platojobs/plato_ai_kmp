package com.platojobs.life.core.data

import com.platojobs.life.core.db.entity.AddressEntity
import com.platojobs.life.core.db.entity.MerchantEntity
import com.platojobs.life.core.db.entity.MessageEntity
import com.platojobs.life.core.db.entity.OrderEntity
import com.platojobs.life.core.model.Address
import com.platojobs.life.core.model.Coupon
import com.platojobs.life.core.model.Merchant
import com.platojobs.life.core.model.Message
import com.platojobs.life.core.model.Order
import com.platojobs.life.core.model.OrderItem
import com.platojobs.life.core.model.ServiceItem
import com.platojobs.life.core.network.dto.MerchantDto
import com.platojobs.life.core.network.dto.ServiceDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

/**
 * 实体 / DTO / 领域模型之间的转换集中在此，避免各仓库重复解析 JSON。
 */
class EntityMapper(private val moshi: Moshi) {

    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val tagsAdapter = moshi.adapter<List<String>>(stringListType)
    private val servicesAdapter =
        moshi.adapter<List<ServiceItem>>(Types.newParameterizedType(List::class.java, ServiceItem::class.java))
    private val couponAdapter =
        moshi.adapter<List<Coupon>>(Types.newParameterizedType(List::class.java, Coupon::class.java))
    private val orderItemAdapter =
        moshi.adapter<List<OrderItem>>(Types.newParameterizedType(List::class.java, OrderItem::class.java))

    fun merchantDtoToEntity(
        dto: MerchantDto,
        index: Int,
        favorite: Boolean,
        now: Long
    ): MerchantEntity {
        val coupons = dto.coupons.map { coupon ->
            Coupon(
                id = coupon.id,
                merchantId = dto.id,
                merchantName = dto.name,
                title = coupon.title,
                amountYuan = coupon.amountYuan,
                thresholdYuan = coupon.thresholdYuan,
                expiresAt = now + coupon.expiresInDays.coerceAtLeast(1) * 86_400_000L
            )
        }
        return MerchantEntity(
            id = dto.id,
            name = dto.name,
            category = dto.category,
            categoryLabel = dto.categoryLabel,
            coverKey = dto.coverKey,
            rating = dto.rating,
            ratingCount = dto.ratingCount,
            perCapita = dto.perCapita,
            distanceMeters = dto.distanceMeters,
            monthlySales = dto.monthlySales,
            tagsJson = tagsAdapter.toJson(dto.tags),
            address = dto.address,
            phone = dto.phone,
            businessHours = dto.businessHours,
            latitude = dto.latitude,
            longitude = dto.longitude,
            tasteScore = dto.tasteScore,
            serviceScore = dto.serviceScore,
            envScore = dto.envScore,
            servicesJson = servicesAdapter.toJson(dto.services.map { it.toModel() }),
            couponsJson = couponAdapter.toJson(coupons),
            favorite = favorite,
            sortIndex = index,
            updatedAt = now
        )
    }

    fun merchantEntityToModel(entity: MerchantEntity): Merchant = Merchant(
        id = entity.id,
        name = entity.name,
        category = entity.category,
        categoryLabel = entity.categoryLabel,
        coverKey = entity.coverKey,
        rating = entity.rating,
        ratingCount = entity.ratingCount,
        perCapita = entity.perCapita,
        distanceMeters = entity.distanceMeters,
        monthlySales = entity.monthlySales,
        tags = tagsAdapter.fromJson(entity.tagsJson).orEmpty(),
        address = entity.address,
        phone = entity.phone,
        businessHours = entity.businessHours,
        latitude = entity.latitude,
        longitude = entity.longitude,
        tasteScore = entity.tasteScore,
        serviceScore = entity.serviceScore,
        envScore = entity.envScore,
        services = servicesAdapter.fromJson(entity.servicesJson).orEmpty(),
        coupons = couponAdapter.fromJson(entity.couponsJson).orEmpty(),
        favorite = entity.favorite
    )

    fun orderEntityToModel(entity: OrderEntity): Order = Order(
        id = entity.id,
        merchantId = entity.merchantId,
        merchantName = entity.merchantName,
        coverKey = entity.coverKey,
        items = orderItemAdapter.fromJson(entity.itemsJson).orEmpty(),
        totalYuan = entity.totalYuan,
        status = entity.status,
        createdAt = entity.createdAt,
        contactName = entity.contactName,
        contactPhone = entity.contactPhone,
        contactAddress = entity.contactAddress,
        appointmentAt = entity.appointmentAt,
        payMethod = entity.payMethod,
        note = entity.note,
        couponId = entity.couponId,
        couponTitle = entity.couponTitle,
        discountYuan = entity.discountYuan
    )

    fun orderItemsToJson(items: List<OrderItem>): String = orderItemAdapter.toJson(items)

    fun messageEntityToModel(entity: MessageEntity): Message = Message(
        id = entity.id,
        type = entity.type,
        title = entity.title,
        body = entity.body,
        createdAt = entity.createdAt,
        read = entity.read
    )

    fun addressEntityToModel(entity: AddressEntity): Address = Address(
        id = entity.id,
        name = entity.name,
        phone = entity.phone,
        region = entity.region,
        detail = entity.detail,
        isDefault = entity.isDefault
    )

    fun serviceDtoToModel(dto: ServiceDto): ServiceItem = dto.toModel()

    private fun ServiceDto.toModel() = ServiceItem(
        id = id,
        name = name,
        description = description,
        priceYuan = priceYuan,
        durationMinutes = durationMinutes
    )
}
