package com.platojobs.life.core.data

import com.platojobs.life.core.db.dao.MerchantDao
import com.platojobs.life.core.model.Merchant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MerchantRepository(
    private val merchantDao: MerchantDao,
    private val mapper: EntityMapper
) {
    fun observeAll(): Flow<List<Merchant>> =
        merchantDao.observeAll().map { list -> list.map(mapper::merchantEntityToModel) }

    fun observeFavorites(): Flow<List<Merchant>> =
        merchantDao.observeFavorites().map { list -> list.map(mapper::merchantEntityToModel) }

    fun observeMerchant(id: String): Flow<Merchant?> =
        merchantDao.observeById(id).map { entity -> entity?.let(mapper::merchantEntityToModel) }

    suspend fun getMerchant(id: String): Merchant? =
        merchantDao.getById(id)?.let(mapper::merchantEntityToModel)

    suspend fun search(keyword: String): List<Merchant> {
        val query = keyword.trim()
        if (query.isEmpty()) return emptyList()
        return merchantDao.search(query).map(mapper::merchantEntityToModel)
    }

    suspend fun toggleFavorite(id: String, favorite: Boolean) {
        merchantDao.setFavorite(id, favorite)
    }
}
