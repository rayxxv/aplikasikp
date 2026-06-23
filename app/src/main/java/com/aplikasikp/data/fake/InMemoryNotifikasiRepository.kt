package com.aplikasikp.data.fake

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Notifikasi
import com.aplikasikp.domain.repository.NotifikasiRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.flatMapLatest

class InMemoryNotifikasiRepository : NotifikasiRepository {

    private val _notifikasi = MutableStateFlow<List<Notifikasi>>(emptyList())
    private val lastCheckedTimes = java.util.concurrent.ConcurrentHashMap<String, MutableStateFlow<Long>>()

    private fun getLastCheckedTimeFlow(userId: String): MutableStateFlow<Long> {
        return lastCheckedTimes.getOrPut(userId) { MutableStateFlow(0L) }
    }

    override fun observeNotifikasiInAppByUser(userId: String): Flow<List<Notifikasi>> =
        _notifikasi.map { list ->
            list
                .filter { it.penerimaUserId == userId }
                .sortedByDescending { it.createdAt }
        }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeUnreadCount(userId: String): Flow<Int> {
        val lastCheckedTimeFlow = getLastCheckedTimeFlow(userId)
        return lastCheckedTimeFlow.flatMapLatest { lastCheckedTime ->
            _notifikasi.map { list ->
                list.count { it.penerimaUserId == userId && !it.isRead && it.createdAt.toEpochMilliseconds() > lastCheckedTime }
            }
        }
    }

    override suspend fun markAsRead(notifikasiId: String): Result<Unit> {
        val current = _notifikasi.value.find { it.id == notifikasiId }
            ?: return Result.Error(AppError.NotFound("Notifikasi dengan id '$notifikasiId' tidak ditemukan"))

        _notifikasi.update { list ->
            list.map { notif ->
                if (notif.id == notifikasiId) notif.copy(isRead = true) else notif
            }
        }
        return Result.Success(Unit)
    }

    override suspend fun markAllAsRead(userId: String): Result<Unit> {
        _notifikasi.update { list ->
            list.map { notif ->
                if (notif.penerimaUserId == userId) notif.copy(isRead = true) else notif
            }
        }
        return Result.Success(Unit)
    }

    override fun clearUnreadBadge(userId: String) {
        getLastCheckedTimeFlow(userId).value = System.currentTimeMillis()
    }

}