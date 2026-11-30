package com.platojobs.life.core.di

import android.content.Context
import com.platojobs.life.BuildConfig
import com.platojobs.life.LifeApplication
import com.platojobs.life.core.data.AddressRepository
import com.platojobs.life.core.data.CouponRepository
import com.platojobs.life.core.data.EntityMapper
import com.platojobs.life.core.data.MerchantRepository
import com.platojobs.life.core.data.MessageRepository
import com.platojobs.life.core.data.OrderRepository
import com.platojobs.life.core.data.ProfileRepository
import com.platojobs.life.core.data.ReviewRepository
import com.platojobs.life.core.data.SeedRepository
import com.platojobs.life.core.db.AppDatabase
import com.platojobs.life.core.location.LocationProvider
import com.platojobs.life.core.network.ApiClient
import com.platojobs.life.core.network.NetworkMonitor
import com.platojobs.life.core.notification.NotificationHelper
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * 轻量手动依赖注入容器：避免为简单应用引入额外注解处理器，同时保证单例与可测试性。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    val database: AppDatabase = AppDatabase.build(appContext)
    val networkMonitor = NetworkMonitor(appContext)
    val locationProvider = LocationProvider(appContext)
    val notificationHelper = NotificationHelper(appContext)

    val mapper = EntityMapper(moshi)

    private val api = ApiClient.create(BuildConfig.API_BASE_URL, moshi, BuildConfig.DEBUG)

    val profileRepository = ProfileRepository(appContext, moshi)
    val merchantRepository = MerchantRepository(database.merchantDao(), mapper)
    val orderRepository = OrderRepository(database, mapper)
    val messageRepository = MessageRepository(database.messageDao(), mapper)
    val couponRepository = CouponRepository(database.couponDao())
    val addressRepository = AddressRepository(database.addressDao(), mapper)
    val reviewRepository = ReviewRepository(database.reviewDao())

    val seedRepository = SeedRepository(
        context = appContext,
        api = api,
        database = database,
        networkMonitor = networkMonitor,
        profileRepository = profileRepository,
        mapper = mapper,
        moshi = moshi
    )
}

val Context.appContainer: AppContainer
    get() = (applicationContext as LifeApplication).container
