package com.platojobs.life.core.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.platojobs.life.core.db.entity.AddressEntity
import com.platojobs.life.core.db.entity.ContentCacheEntity
import com.platojobs.life.core.db.entity.MerchantEntity
import com.platojobs.life.core.db.entity.MessageEntity
import com.platojobs.life.core.db.entity.OrderEntity
import com.platojobs.life.core.db.entity.ReviewEntity
import com.platojobs.life.core.db.entity.UserCouponEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MerchantDao {
    @Query("SELECT * FROM merchants ORDER BY sortIndex ASC")
    fun observeAll(): Flow<List<MerchantEntity>>

    @Query("SELECT * FROM merchants WHERE favorite = 1 ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<MerchantEntity>>

    @Query("SELECT * FROM merchants WHERE id = :id")
    fun observeById(id: String): Flow<MerchantEntity?>

    @Query("SELECT * FROM merchants WHERE id = :id")
    suspend fun getById(id: String): MerchantEntity?

    @Query("SELECT id FROM merchants WHERE favorite = 1")
    suspend fun favoriteIds(): List<String>

    @Query(
        "SELECT * FROM merchants WHERE name LIKE '%' || :query || '%' " +
            "OR categoryLabel LIKE '%' || :query || '%' OR tagsJson LIKE '%' || :query || '%' " +
            "ORDER BY rating DESC"
    )
    suspend fun search(query: String): List<MerchantEntity>

    @Query("SELECT COUNT(*) FROM merchants")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MerchantEntity>)

    @Query("UPDATE merchants SET favorite = :favorite, updatedAt = :now WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM merchants")
    suspend fun clear()
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id")
    fun observeById(id: String): Flow<OrderEntity?>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getById(id: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(order: OrderEntity)

    @Query("UPDATE orders SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("UPDATE orders SET status = :status, payMethod = :payMethod WHERE id = :id")
    suspend fun updatePaid(id: String, status: String, payMethod: String)

    @Query("SELECT COUNT(*) FROM orders WHERE status = :status")
    fun observeCount(status: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(totalYuan), 0) FROM orders WHERE status = 'DONE'")
    fun observeTotalSpent(): Flow<Int>
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages WHERE read = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MessageEntity)

    @Query("UPDATE messages SET read = 1")
    suspend fun markAllRead()

    @Query("UPDATE messages SET read = 1 WHERE id = :id")
    suspend fun markRead(id: String)
}

@Dao
interface CouponDao {
    @Query("SELECT * FROM user_coupons ORDER BY claimedAt DESC")
    fun observeAll(): Flow<List<UserCouponEntity>>

    @Query("SELECT id FROM user_coupons")
    fun observeClaimedIds(): Flow<List<String>>

    @Query("SELECT id FROM user_coupons")
    suspend fun claimedIds(): List<String>

    @Query("SELECT * FROM user_coupons WHERE id = :id")
    suspend fun getById(id: String): UserCouponEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun claim(coupon: UserCouponEntity)

    /** 仅当券仍未使用时占用，返回受影响行数，用于防并发重复使用。 */
    @Query("UPDATE user_coupons SET usedAt = :now, orderId = :orderId WHERE id = :id AND usedAt = 0")
    suspend fun markUsed(id: String, now: Long, orderId: String): Int

    /** 取消订单时退回该订单占用的优惠券。 */
    @Query("UPDATE user_coupons SET usedAt = 0, orderId = '' WHERE orderId = :orderId")
    suspend fun releaseByOrder(orderId: String)

    @Query("SELECT COUNT(*) FROM user_coupons")
    fun observeCount(): Flow<Int>
}

@Dao
interface AddressDao {
    @Query("SELECT * FROM addresses ORDER BY isDefault DESC, updatedAt DESC")
    fun observeAll(): Flow<List<AddressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(address: AddressEntity): Long

    @Query("DELETE FROM addresses WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE addresses SET isDefault = 0")
    suspend fun clearDefault()

    @Query("SELECT COUNT(*) FROM addresses")
    fun observeCount(): Flow<Int>
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE merchantId = :merchantId ORDER BY createdAt DESC")
    fun observeByMerchant(merchantId: String): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE orderId = :orderId")
    fun observeByOrder(orderId: String): Flow<ReviewEntity?>

    @Query("SELECT orderId FROM reviews")
    fun observeReviewedOrderIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(review: ReviewEntity): Long
}

@Dao
interface ContentCacheDao {
    @Query("SELECT * FROM content_cache WHERE `key` = :key")
    suspend fun get(key: String): ContentCacheEntity?

    @Query("SELECT * FROM content_cache WHERE `key` = :key")
    fun observe(key: String): Flow<ContentCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: ContentCacheEntity)

    @Transaction
    suspend fun replace(key: String, json: String) {
        put(ContentCacheEntity(key, json, System.currentTimeMillis()))
    }
}
