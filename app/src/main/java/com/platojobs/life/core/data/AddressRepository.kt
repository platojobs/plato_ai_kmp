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

    suspend fun save(address: Address) {
        if (address.isDefault) {
            addressDao.clearDefault()
        }
        addressDao.upsert(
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
