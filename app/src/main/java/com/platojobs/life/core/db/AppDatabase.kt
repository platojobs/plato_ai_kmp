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
import com.platojobs.life.core.db.dao.ReviewDao
import com.platojobs.life.core.db.entity.AddressEntity
import com.platojobs.life.core.db.entity.ContentCacheEntity
import com.platojobs.life.core.db.entity.MerchantEntity
import com.platojobs.life.core.db.entity.MessageEntity
import com.platojobs.life.core.db.entity.OrderEntity
import com.platojobs.life.core.db.entity.ReviewEntity
import com.platojobs.life.core.db.entity.UserCouponEntity

@Database(
    entities = [
        MerchantEntity::class,
        OrderEntity::class,
        MessageEntity::class,
        UserCouponEntity::class,
        AddressEntity::class,
        ReviewEntity::class,
        ContentCacheEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun merchantDao(): MerchantDao
    abstract fun orderDao(): OrderDao
    abstract fun messageDao(): MessageDao
    abstract fun couponDao(): CouponDao
    abstract fun addressDao(): AddressDao
    abstract fun reviewDao(): ReviewDao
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

        /** 新增订单评价表。 */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reviews` (" +
                        "`orderId` TEXT NOT NULL, " +
                        "`merchantId` TEXT NOT NULL, " +
                        "`rating` INTEGER NOT NULL, " +
                        "`content` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`orderId`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_reviews_merchantId` " +
                        "ON `reviews` (`merchantId`)"
                )
            }
        }

        /** 订单增加预约到店时间。 */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN appointmentAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** 订单增加支付方式。 */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN payMethod TEXT NOT NULL DEFAULT ''")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "life.db")
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6
                )
                .build()
    }
}
