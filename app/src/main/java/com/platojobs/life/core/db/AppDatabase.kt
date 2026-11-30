package com.platojobs.life.core.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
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
        /** 订单增加优惠券字段；用户券增加使用状态。 */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN couponId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE orders ADD COLUMN couponTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE orders ADD COLUMN discountYuan INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_coupons ADD COLUMN usedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_coupons ADD COLUMN orderId TEXT NOT NULL DEFAULT ''")
            }
        }

        /** 订单增加下单时选择的联系地址。 */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN contactAddress TEXT NOT NULL DEFAULT ''")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "life.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
