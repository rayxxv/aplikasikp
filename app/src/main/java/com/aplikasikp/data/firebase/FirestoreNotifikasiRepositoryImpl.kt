package com.aplikasikp.data.firebase

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.aplikasikp.data.firebase.dto.NotifikasiDto
import com.aplikasikp.data.firebase.dto.toDomain
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Notifikasi
import com.aplikasikp.domain.repository.NotifikasiRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

class FirestoreNotifikasiRepositoryImpl (
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val context: Context,
) : NotifikasiRepository {

    private val sharedPreferences = context.getSharedPreferences("notifikasi_prefs", Context.MODE_PRIVATE)
    private val lastCheckedTimes = ConcurrentHashMap<String, MutableStateFlow<Long>>()

    private fun getLastCheckedTimeFlow(userId: String): MutableStateFlow<Long> {
        return lastCheckedTimes.getOrPut(userId) {
            val savedTime = sharedPreferences.getLong("last_checked_time_$userId", 0L)
            MutableStateFlow(savedTime)
        }
    }

    companion object {
        private const val COLLECTION_NOTIFIKASI = "notifikasi"
        private const val FIELD_PENERIMA_USER_ID = "penerimaUserId"
        private const val FIELD_IS_READ = "isRead"
        private const val FIELD_CREATED_AT = "createdAt"
    }

    override fun observeNotifikasiInAppByUser(userId: String): Flow<List<Notifikasi>> =
        callbackFlow {
            val listenerRegistration = firestore
                .collection(COLLECTION_NOTIFIKASI)
                .whereEqualTo(FIELD_PENERIMA_USER_ID, userId)
                .orderBy(FIELD_CREATED_AT, Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("NotifikasiRepo", "observeNotifikasiInAppByUser error", error)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val notifikasiList = snapshot?.documents
                        ?.mapNotNull { doc ->
                            doc.toObject(NotifikasiDto::class.java)?.copy(id = doc.id)?.toDomain()
                        }
                        ?: emptyList()
                    trySend(notifikasiList)
                }
            awaitClose { listenerRegistration.remove() }
        }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun observeUnreadCount(userId: String): Flow<Int> {
        val lastCheckedTimeFlow = getLastCheckedTimeFlow(userId)
        return lastCheckedTimeFlow.flatMapLatest { lastCheckedTime ->
            callbackFlow {
                val listenerRegistration = firestore
                    .collection(COLLECTION_NOTIFIKASI)
                    .whereEqualTo(FIELD_PENERIMA_USER_ID, userId)
                    .whereEqualTo(FIELD_IS_READ, false)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.e("NotifikasiRepo", "observeUnreadCount error", error)
                            trySend(0)
                            return@addSnapshotListener
                        }
                        val count = snapshot?.documents
                            ?.mapNotNull { doc -> doc.getLong("createdAt") }
                            ?.count { createdAt -> createdAt > lastCheckedTime }
                            ?: 0
                        trySend(count)
                    }
                awaitClose { listenerRegistration.remove() }
            }
        }
    }

    override suspend fun markAsRead(notifikasiId: String): Result<Unit> {
        return try {
            val currentUid = auth.currentUser?.uid
                ?: return Result.Error(AppError.Auth.Unauthenticated())

            val docRef = firestore
                .collection(COLLECTION_NOTIFIKASI)
                .document(notifikasiId)

            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.Error(AppError.NotFound("Notifikasi tidak ditemukan: $notifikasiId"))
            }

            val penerimaUserId = snapshot.getString(FIELD_PENERIMA_USER_ID)
            if (penerimaUserId != currentUid) {
                return Result.Error(AppError.Permission())
            }

            docRef.update(FIELD_IS_READ, true).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun markAllAsRead(userId: String): Result<Unit> {
        return try {
            val snapshot = firestore
                .collection(COLLECTION_NOTIFIKASI)
                .whereEqualTo(FIELD_PENERIMA_USER_ID, userId)
                .whereEqualTo(FIELD_IS_READ, false)
                .get()
                .await()

            if (snapshot.isEmpty) {
                return Result.Success(Unit)
            }

            val chunks = snapshot.documents.chunked(500)
            for (chunk in chunks) {
                val batch = firestore.batch()
                for (doc in chunk) {
                    batch.update(doc.reference, FIELD_IS_READ, true)
                }
                batch.commit().await()
            }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override fun clearUnreadBadge(userId: String) {
        val now = System.currentTimeMillis()
        sharedPreferences.edit().putLong("last_checked_time_$userId", now).apply()
        getLastCheckedTimeFlow(userId).value = now
    }
}