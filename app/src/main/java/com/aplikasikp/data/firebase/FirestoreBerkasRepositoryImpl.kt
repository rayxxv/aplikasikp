package com.aplikasikp.data.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.aplikasikp.data.firebase.dto.BerkasDto
import com.aplikasikp.data.firebase.dto.toDomain
import com.aplikasikp.data.firebase.dto.toDto
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.repository.BerkasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
class FirestoreBerkasRepositoryImpl (
    private val firestore: FirebaseFirestore
) : BerkasRepository {

    companion object {
        private const val COLLECTION_PERMOHONAN = "permohonan_kp"
        private const val SUBCOLLECTION_BERKAS = "berkas"
        private const val FIELD_ID = "id"
        private const val FIELD_STATUS_VERIFIKASI = "statusVerifikasi"
        private const val FIELD_CATATAN_REVISI = "catatanRevisi"
        private const val FIELD_VERIFIED_BY = "verifiedBy"
        private const val FIELD_VERIFIED_AT = "verifiedAt"
    }

    override suspend fun saveBerkasMetadata(metadata: BerkasMetadata): Result<Unit> {
        return try {
            val dto = metadata.toDto()
            firestore
                .collection(COLLECTION_PERMOHONAN)
                .document(metadata.permohonanId)
                .collection(SUBCOLLECTION_BERKAS)
                .document(metadata.id)
                .set(dto)
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun updateBerkasStatus(
        permohonanId: String,
        berkasId: String,
        status: StatusVerifikasi,
        catatanRevisi: String?,
        verifiedBy: String?
    ): Result<Unit> {
        return try {
            val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            val uid = currentUser?.uid
                ?: return Result.Error(AppError.Permission("Pengguna belum login"))

            val docRef = firestore
                .collection(COLLECTION_PERMOHONAN)
                .document(permohonanId)
                .collection(SUBCOLLECTION_BERKAS)
                .document(berkasId)

            val userDoc = firestore.collection("users").document(uid).get().await()
            val role = userDoc.getString("role")
            if (role == "MAHASISWA") {
                val doc = docRef.get().await()
                if (!doc.exists()) {
                    return Result.Error(AppError.NotFound("Berkas tidak ditemukan: $berkasId"))
                }
                val ownerId = doc.getString("ownerId")
                if (ownerId != uid) {
                    return Result.Error(AppError.Permission("Bukan pemilik berkas"))
                }
            }

            val updates = mutableMapOf<String, Any?>(
                FIELD_STATUS_VERIFIKASI to status.name,
                FIELD_CATATAN_REVISI to catatanRevisi,
                FIELD_VERIFIED_BY to verifiedBy,
            )

            // Only set verifiedAt when status indicates actual verification completion
            if (status == StatusVerifikasi.DIVERIFIKASI || status == StatusVerifikasi.DITOLAK) {
                updates[FIELD_VERIFIED_AT] = System.currentTimeMillis()
            }

            docRef.update(updates).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun deleteBerkasMetadata(permohonanId: String, berkasId: String): Result<Unit> {
        return try {
            val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            val uid = currentUser?.uid
                ?: return Result.Error(AppError.Permission("Pengguna belum login"))

            val docRef = firestore
                .collection(COLLECTION_PERMOHONAN)
                .document(permohonanId)
                .collection(SUBCOLLECTION_BERKAS)
                .document(berkasId)

            val userDoc = firestore.collection("users").document(uid).get().await()
            val role = userDoc.getString("role")
            if (role == "MAHASISWA") {
                val doc = docRef.get().await()
                if (!doc.exists()) {
                    return Result.Error(AppError.NotFound("Berkas tidak ditemukan: $berkasId"))
                }
                val ownerId = doc.getString("ownerId")
                if (ownerId != uid) {
                    return Result.Error(AppError.Permission("Bukan pemilik berkas"))
                }
            }

            docRef.delete().await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override fun observeBerkasByPermohonan(permohonanId: String): Flow<List<BerkasMetadata>> =
        callbackFlow {
            val query = firestore
                .collection(COLLECTION_PERMOHONAN)
                .document(permohonanId)
                .collection(SUBCOLLECTION_BERKAS)

            val listener = query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val berkasList = snapshot?.documents
                    ?.mapNotNull { doc ->
                        doc.toObject(BerkasDto::class.java)?.toDomain()
                    }
                    ?.filter { it.kategori == KategoriBerkas.SURAT_PERSETUJUAN_MITRA ||
                               it.kategori == KategoriBerkas.TRANSKRIP_NILAI ||
                               it.kategori == KategoriBerkas.FORM_PENDAFTARAN_KP }
                    ?: emptyList()
                trySend(berkasList)
            }

            awaitClose {
                listener.remove()
            }
        }

    override suspend fun getBerkasById(berkasId: String): Result<BerkasMetadata> {
        return try {
            val query = firestore
                .collectionGroup(SUBCOLLECTION_BERKAS)
                .whereEqualTo(FIELD_ID, berkasId)

            val snapshot = query.get().await()

            val dto = snapshot.documents
                .firstOrNull()
                ?.toObject(BerkasDto::class.java)
                ?: return Result.Error(AppError.NotFound("Berkas tidak ditemukan: $berkasId"))

            Result.Success(dto.toDomain())
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun getBerkasByDirectPath(
        permohonanId: String,
        berkasId: String
    ): Result<BerkasMetadata> {
        return try {
            val snapshot = firestore
                .collection(COLLECTION_PERMOHONAN)
                .document(permohonanId)
                .collection(SUBCOLLECTION_BERKAS)
                .document(berkasId)
                .get()
                .await()

            val dto = snapshot.toObject(BerkasDto::class.java)
                ?: return Result.Error(AppError.NotFound("Berkas tidak ditemukan: $berkasId"))

            Result.Success(dto.toDomain())
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }
}
