package com.aplikasikp.data.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.aplikasikp.data.firebase.dto.UserDto
import com.aplikasikp.data.firebase.dto.toDomain
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.repository.DosenRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
class FirestoreDosenRepositoryImpl (
    private val firestore: FirebaseFirestore
) : DosenRepository {

    companion object {
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_PERMOHONAN = "permohonan_kp"
        private const val FIELD_ROLE = "role"
        private const val FIELD_STATUS = "status"
        private const val FIELD_DOSBING_ID = "dosbingId"
        private const val STATUS_DIPLOTTING = "DIPLOTTING"
        private val ROLE_DOSEN_LIST = listOf("DOSEN", "KOORDINATOR")
    }

    override fun observeDosenAktif(): Flow<List<Dosen>> =
        callbackFlow {
            val listenerRegistration = firestore
                .collection(COLLECTION_USERS)
                .whereIn(FIELD_ROLE, ROLE_DOSEN_LIST)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val dosenList = snapshot?.documents
                        ?.mapNotNull { doc ->
                            doc.toObject(UserDto::class.java)?.toDomain() as? Dosen
                        }
                        ?.filter { it.aktif }
                        ?: emptyList()
                    trySend(dosenList)
                }
            awaitClose { listenerRegistration.remove() }
        }

    override suspend fun isDosenSedangMembimbing(dosenId: String): Result<Boolean> {
        return try {
            val query = firestore
                .collection(COLLECTION_PERMOHONAN)
                .whereEqualTo(FIELD_STATUS, STATUS_DIPLOTTING)
                .whereEqualTo(FIELD_DOSBING_ID, dosenId)
                .get()
                .await()

            Result.Success(!query.isEmpty)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }
}