package com.platojobs.life.core.data

import com.platojobs.life.core.db.dao.AddressDao
import com.platojobs.life.core.db.entity.AddressEntity
import com.platojobs.life.core.model.Address
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AddressRepository(
    private val addressDao: AddressDao,
    private val mapper: EntityMapper
) {
    fun observeAddresses(): Flow<List<Address>> =
        addressDao.observeAll().map { list -> list.map(mapper::addressEntityToModel) }

    fun observeCount(): Flow<Int> = addressDao.observeCount()

    /** 保存地址并返回本地 id（新增地址时由 Room 自增生成）。 */
    suspend fun save(address: Address): Long {
        if (address.isDefault) {
            addressDao.clearDefault()
        }
        return addressDao.upsert(
            AddressEntity(
                id = address.id,
                name = address.name,
                phone = address.phone,
                region = address.region,
                detail = address.detail,
                isDefault = address.isDefault,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun delete(id: Long) = addressDao.delete(id)
}
