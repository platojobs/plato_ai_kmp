package com.platojobs.life.core.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.platojobs.life.core.db.dao.AddressDao
import com.platojobs.life.core.db.dao.ContentCacheDao
import com.platojobs.life.core.db.dao.CouponDao
import com.platojobs.life.core.db.dao.MerchantDao
import com.platojobs.life.core.db.dao.MessageDao
import com.platojobs.life.core.db.dao.OrderDao
import com.platojobs.life.core.db.entity.AddressEntity
import com.platojobs.life.core.db.entity.ContentCacheEntity
import com.platojobs.life.core.db.entity.MerchantEntity
import com.platojobs.life.core.db.entity.MessageEntity
import com.platojobs.life.core.db.entity.OrderEntity
import com.platojobs.life.core.db.entity.UserCouponEntity

@Database(
    entities = [
        MerchantEntity::class,
        OrderEntity::class,
        MessageEntity::class,
        UserCouponEntity::class,
        AddressEntity::class,
        ContentCacheEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun merchantDao(): MerchantDao
    abstract fun orderDao(): OrderDao
    abstract fun messageDao(): MessageDao
    abstract fun couponDao(): CouponDao
    abstract fun addressDao(): AddressDao
    abstract fun contentCacheDao(): ContentCacheDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "life.db").build()
    }
}
