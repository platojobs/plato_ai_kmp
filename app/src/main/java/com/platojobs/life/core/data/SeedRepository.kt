package com.platojobs.life.core.data

import android.content.Context
import com.platojobs.life.BuildConfig
import com.platojobs.life.core.db.AppDatabase
import com.platojobs.life.core.db.entity.MessageEntity
import com.platojobs.life.core.model.Banner
import com.platojobs.life.core.model.Category
import com.platojobs.life.core.model.FlashDeal
import com.platojobs.life.core.network.LifeApi
import com.platojobs.life.core.network.NetworkMonitor
import com.platojobs.life.core.network.dto.BannerDto
import com.platojobs.life.core.network.dto.CategoryDto
import com.platojobs.life.core.network.dto.FlashDealDto
import com.platojobs.life.core.network.dto.SeedBundleDto
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

/**
 * 首页数据仓库：
 * 1. 优先请求远端种子数据（Retrofit）；
 * 2. 失败时回落到内置 asset 种子；
 * 3. 统一写入 Room，UI 只观察 Room，实现离线可用与收藏等用户态不被覆盖。
 */
class SeedRepository(
    private val context: Context,
    private val api: LifeApi,
    private val database: AppDatabase,
    private val networkMonitor: NetworkMonitor,
    private val profileRepository: ProfileRepository,
    private val mapper: EntityMapper,
    moshi: Moshi
) {

    private val mutex = Mutex()

    private val bannersAdapter =
        moshi.adapter<List<BannerDto>>(Types.newParameterizedType(List::class.java, BannerDto::class.java))
    private val categoriesAdapter =
        moshi.adapter<List<CategoryDto>>(Types.newParameterizedType(List::class.java, CategoryDto::class.java))
    private val flashAdapter =
        moshi.adapter<List<FlashDealDto>>(Types.newParameterizedType(List::class.java, FlashDealDto::class.java))
    private val keywordsAdapter =
        moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))
    private val seedAdapter = moshi.adapter(SeedBundleDto::class.java)

    fun observeBanners(): Flow<List<Banner>> =
        database.contentCacheDao().observe(KEY_BANNERS).map { entity ->
            parseContent(entity?.json, bannersAdapter).map {
                Banner(
                    it.id,
                    it.title,
                    it.subtitle,
                    it.tag,
                    it.emoji,
                    it.style,
                    it.keyword,
                    it.merchantId
                )
            }
        }

    fun observeCategories(): Flow<List<Category>> =
        database.contentCacheDao().observe(KEY_CATEGORIES).map { entity ->
            parseContent(entity?.json, categoriesAdapter).map {
                Category(it.id, it.name, it.emoji, it.background)
            }
        }

    fun observeFlashDeals(): Flow<List<FlashDeal>> =
        database.contentCacheDao().observe(KEY_FLASH).map { entity ->
            parseContent(entity?.json, flashAdapter).map {
                FlashDeal(it.merchantId, it.title, it.priceYuan, it.originalYuan, it.tag)
            }
        }

    fun observeHotKeywords(): Flow<List<String>> =
        observeContent(KEY_KEYWORDS) { keywordsAdapter.fromJson(it).orEmpty() }

    private fun <T> observeContent(key: String, parse: (String) -> List<T>): Flow<List<T>> =
        database.contentCacheDao().observe(key).map { entity ->
            entity?.json?.let { runCatching { parse(it) }.getOrDefault(emptyList()) } ?: emptyList()
        }

    private fun <T> parseContent(json: String?, adapter: JsonAdapter<List<T>>): List<T> =
        json?.let { runCatching { adapter.fromJson(it) }.getOrNull() }.orEmpty()

    suspend fun ensureSeeded(forceRefresh: Boolean = false): AppResult<Unit> = mutex.withLock {
        val existing = database.merchantDao().count()
        if (!forceRefresh && existing > 0) {
            return@withLock AppResult.Success(Unit, DataSource.CACHE)
        }

        val consentGranted = profileRepository.privacyAccepted.first()
        if (consentGranted && networkMonitor.isCurrentlyOnline()) {
            val remote = runCatching {
                withTimeout(12_000) { api.getSeedBundle() }
            }
            if (remote.isSuccess) {
                persist(remote.getOrThrow())
                return@withLock AppResult.Success(Unit, DataSource.REMOTE)
            }
            if (existing > 0) {
                val reason = remote.exceptionOrNull()?.message ?: "网络请求失败"
                return@withLock AppResult.Failure(reason, remote.exceptionOrNull())
            }
        } else if (existing > 0 && forceRefresh) {
            return@withLock AppResult.Failure("网络未连接", null)
        }

        val bundle = runCatching { readAssetBundle() }.getOrElse {
            return@withLock AppResult.Failure("本地种子数据读取失败", it)
        }
        persist(bundle)
        AppResult.Success(Unit, DataSource.ASSET)
    }

    private suspend fun persist(bundle: SeedBundleDto) {
        val now = System.currentTimeMillis()
        val favoriteIds = database.merchantDao().favoriteIds().toSet()
        val entities = bundle.merchants.mapIndexed { index, dto ->
            mapper.merchantDtoToEntity(dto, index, dto.id in favoriteIds, now)
        }
        if (entities.isNotEmpty()) {
            database.merchantDao().upsertAll(entities)
        }

        val cacheDao = database.contentCacheDao()
        cacheDao.replace(KEY_BANNERS, bannersAdapter.toJson(bundle.banners))
        cacheDao.replace(KEY_CATEGORIES, categoriesAdapter.toJson(bundle.categories))
        cacheDao.replace(KEY_FLASH, flashAdapter.toJson(bundle.flashDeals))
        cacheDao.replace(KEY_KEYWORDS, keywordsAdapter.toJson(bundle.hotKeywords))

        if (database.messageDao().count() == 0 && bundle.messages.isNotEmpty()) {
            database.messageDao().insertAll(
                bundle.messages.map { dto ->
                    MessageEntity(
                        id = dto.id,
                        type = dto.type,
                        title = dto.title,
                        body = dto.body,
                        createdAt = now - dto.minutesAgo * 60_000L,
                        read = false
                    )
                }
            )
        }
    }

    private fun readAssetBundle(): SeedBundleDto {
        val json = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
        return seedAdapter.fromJson(json) ?: error("种子数据解析失败")
    }

    companion object {
        const val ASSET_PATH = "seed/home.json"
        private const val KEY_BANNERS = "banners"
        private const val KEY_CATEGORIES = "categories"
        private const val KEY_FLASH = "flash"
        private const val KEY_KEYWORDS = "hot_keywords"
        val DEBUG_REMOTE: Boolean = BuildConfig.DEBUG
    }
}
