package com.aplikasikp.domain.repository

import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Notifikasi
import kotlinx.coroutines.flow.Flow

interface NotifikasiRepository {

    fun observeNotifikasiInAppByUser(userId: String): Flow<List<Notifikasi>>

    fun observeUnreadCount(userId: String): Flow<Int>

    suspend fun markAsRead(notifikasiId: String): Result<Unit>

    suspend fun markAllAsRead(userId: String): Result<Unit>

    fun clearUnreadBadge(userId: String)
}