package com.platojobs.life.core.data

import com.platojobs.life.core.db.dao.CouponDao
import com.platojobs.life.core.db.entity.UserCouponEntity
import com.platojobs.life.core.model.Coupon
import com.platojobs.life.core.model.UserCoupon
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CouponRepository(private val couponDao: CouponDao) {

    fun observeCoupons(): Flow<List<UserCoupon>> = couponDao.observeAll().map { list ->
        list.map { entity ->
            UserCoupon(
                id = entity.id,
                merchantId = entity.merchantId,
                merchantName = entity.merchantName,
                title = entity.title,
                amountYuan = entity.amountYuan,
                thresholdYuan = entity.thresholdYuan,
                expiresAt = entity.expiresAt,
                claimedAt = entity.claimedAt,
                usedAt = entity.usedAt,
                orderId = entity.orderId
            )
        }
    }

    fun observeClaimedIds(): Flow<List<String>> = couponDao.observeClaimedIds()

    fun observeCount(): Flow<Int> = couponDao.observeCount()

    suspend fun claim(coupon: Coupon) {
        couponDao.claim(
            UserCouponEntity(
                id = coupon.id,
                merchantId = coupon.merchantId,
                merchantName = coupon.merchantName,
                title = coupon.title,
                amountYuan = coupon.amountYuan,
                thresholdYuan = coupon.thresholdYuan,
                expiresAt = coupon.expiresAt,
                claimedAt = System.currentTimeMillis()
            )
        )
    }
}
