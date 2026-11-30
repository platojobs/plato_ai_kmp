package com.platojobs.life.core.data

import com.platojobs.life.core.db.dao.MessageDao
import com.platojobs.life.core.db.entity.MessageEntity
import com.platojobs.life.core.model.Message
import com.platojobs.life.core.model.MessageType
import com.platojobs.life.core.model.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MessageRepository(
    private val messageDao: MessageDao,
    private val mapper: EntityMapper
) {
    fun observeMessages(): Flow<List<Message>> =
        messageDao.observeAll().map { list -> list.map(mapper::messageEntityToModel) }

    fun observeUnreadCount(): Flow<Int> = messageDao.observeUnreadCount()

    suspend fun markAllRead() = messageDao.markAllRead()

    suspend fun markRead(id: String) = messageDao.markRead(id)

    suspend fun addOrderMessage(order: Order, title: String, body: String) {
        messageDao.insert(
            MessageEntity(
                id = "msg_${order.id}",
                type = MessageType.ORDER,
                title = title,
                body = body,
                createdAt = System.currentTimeMillis(),
                read = false
            )
        )
    }
}
