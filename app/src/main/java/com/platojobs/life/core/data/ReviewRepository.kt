package com.platojobs.life.core.data

import com.platojobs.life.core.db.dao.ReviewDao
import com.platojobs.life.core.db.entity.ReviewEntity
import com.platojobs.life.core.model.Review
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReviewRepository(private val reviewDao: ReviewDao) {

    fun observeMerchantReviews(merchantId: String): Flow<List<Review>> =
        reviewDao.observeByMerchant(merchantId).map { list -> list.map(::toModel) }

    fun observeReview(orderId: String): Flow<Review?> =
        reviewDao.observeByOrder(orderId).map { entity -> entity?.let(::toModel) }

    fun observeReviewedOrderIds(): Flow<Set<String>> =
        reviewDao.observeReviewedOrderIds().map { it.toSet() }

    /**
     * 提交评价；同一订单只允许评价一次，重复提交返回 false。
     */
    suspend fun submit(
        orderId: String,
        merchantId: String,
        rating: Int,
        content: String
    ): Boolean {
        if (rating !in MIN_RATING..MAX_RATING) return false
        val review = ReviewEntity(
            orderId = orderId,
            merchantId = merchantId,
            rating = rating,
            content = content.trim().take(MAX_CONTENT_LENGTH),
            createdAt = System.currentTimeMillis()
        )
        return reviewDao.insert(review) != -1L
    }

    private fun toModel(entity: ReviewEntity) = Review(
        orderId = entity.orderId,
        merchantId = entity.merchantId,
        rating = entity.rating,
        content = entity.content,
        createdAt = entity.createdAt
    )

    companion object {
        const val MIN_RATING = 1
        const val MAX_RATING = 5
        const val MAX_CONTENT_LENGTH = 200
    }
}
