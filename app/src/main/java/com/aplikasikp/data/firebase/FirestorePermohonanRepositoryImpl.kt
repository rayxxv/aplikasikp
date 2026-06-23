package com.aplikasikp.data.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.aplikasikp.data.firebase.dto.BerkasDto
import com.aplikasikp.data.firebase.dto.PermohonanDto
import com.aplikasikp.data.firebase.dto.toDomain
import com.aplikasikp.data.firebase.dto.toDto
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.BerkasLampiran
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.PlottingDosbing
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.repository.PermohonanRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
class FirestorePermohonanRepositoryImpl (
    private val firestore: FirebaseFirestore
) : PermohonanRepository {

    companion object {
        private const val COLLECTION = "permohonan_kp"
        private const val SUBCOLLECTION_BERKAS = "berkas"
        private const val PAGE_SIZE = 20L

        private const val FIELD_MAHASISWA_ID = "mahasiswaId"
        private const val FIELD_STATUS = "status"
        private const val FIELD_UPDATED_AT = "updatedAt"
        private const val FIELD_TENDIK_VERIFIKATOR_ID = "tendikVerifikatorId"
        private const val FIELD_DOSBING_ID = "dosbingId"
        private const val FIELD_PLOTTED_AT = "plottedAt"
        private const val FIELD_KOORDINATOR_PLOTTING_ID = "koordinatorPlottingId"
        private const val FIELD_CREATED_AT = "createdAt"
    }

    override suspend fun createPermohonan(permohonan: PermohonanKP): Result<String> {
        return try {
            val docRef = if (permohonan.id.isBlank()) {
                firestore.collection(COLLECTION).document()
            } else {
                firestore.collection(COLLECTION).document(permohonan.id)
            }

            val dto = permohonan.toDto().copy(id = docRef.id)
            docRef.set(dto).await()

            Result.Success(docRef.id)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun getPermohonanById(id: String): Result<PermohonanKP> {
        return try {
            val snapshot = firestore.collection(COLLECTION).document(id).get().await()
            val dto = snapshot.toObject(PermohonanDto::class.java)
                ?: return Result.Error(AppError.NotFound("Permohonan tidak ditemukan: $id"))

            val berkas = fetchBerkas(id)
            val domain = dto.toDomain().copy(berkas = berkas)

            Result.Success(domain)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override fun observePermohonanByMahasiswa(mahasiswaId: String): Flow<List<PermohonanKP>> =
        callbackFlow {
            val listener = firestore.collection(COLLECTION)
                .whereEqualTo(FIELD_MAHASISWA_ID, mahasiswaId)
                .orderBy(FIELD_CREATED_AT, com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(PermohonanDto::class.java)?.toDomain()
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { listener.remove() }
        }

    override fun observeAllPermohonan(): Flow<List<PermohonanKP>> = callbackFlow {
        val listener = firestore.collection(COLLECTION)
            .whereIn(
                FIELD_STATUS,
                listOf(
                    StatusPermohonan.DIAJUKAN.name,
                    StatusPermohonan.SEDANG_DIVERIFIKASI.name
                )
            )
            .orderBy(FIELD_CREATED_AT, com.google.firebase.firestore.Query.Direction.ASCENDING)
            .limit(PAGE_SIZE)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PermohonanDto::class.java)?.toDomain()
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    override fun observePermohonanSah(): Flow<List<PermohonanKP>> = callbackFlow {
        val listener = firestore.collection(COLLECTION)
            .whereEqualTo(FIELD_STATUS, StatusPermohonan.SAH.name)
            .orderBy(FIELD_UPDATED_AT, com.google.firebase.firestore.Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PermohonanDto::class.java)?.toDomain()
                }?.filter { it.plotting == null } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun updateStatus(id: String, status: StatusPermohonan): Result<Unit> {
        return try {
            firestore.collection(COLLECTION).document(id)
                .update(
                    FIELD_STATUS, status.name,
                    FIELD_UPDATED_AT, System.currentTimeMillis()
                )
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun updateStatusWithCatatan(
        id: String,
        status: StatusPermohonan,
        catatanRevisi: String?,
        koordinatorId: String?
    ): Result<Unit> {
        return try {
            val updates = mutableMapOf<String, Any?>(
                FIELD_STATUS to status.name,
                FIELD_UPDATED_AT to System.currentTimeMillis(),
                "catatanRevisi" to catatanRevisi
            )
            if (koordinatorId != null) {
                updates[FIELD_KOORDINATOR_PLOTTING_ID] = koordinatorId
            }
            firestore.collection(COLLECTION).document(id)
                .update(updates)
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun updateTendikVerifikator(id: String, tendikId: String): Result<Unit> {
        return try {
            firestore.collection(COLLECTION).document(id)
                .update(
                    FIELD_TENDIK_VERIFIKATOR_ID, tendikId,
                    FIELD_UPDATED_AT, System.currentTimeMillis()
                )
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun savePlotting(
        id: String,
        plotting: PlottingDosbing,
        koordinatorId: String
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            firestore.collection(COLLECTION).document(id)
                .update(
                    FIELD_DOSBING_ID, plotting.dosbingId,
                    FIELD_PLOTTED_AT, plotting.plottedAt.toEpochMilliseconds(),
                    FIELD_KOORDINATOR_PLOTTING_ID, koordinatorId,
                    FIELD_STATUS, StatusPermohonan.DIPLOTTING.name,
                    FIELD_UPDATED_AT, now
                )
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun getActivePermohonan(mahasiswaId: String): Result<PermohonanKP?> {
        return try {
            val snapshot = firestore.collection(COLLECTION)
                .whereEqualTo(FIELD_MAHASISWA_ID, mahasiswaId)
                .get()
                .await()

            val terminalStatuses = setOf(
                StatusPermohonan.DITOLAK.name,
                StatusPermohonan.TIDAK_DISETUJUI.name,
                StatusPermohonan.DIPLOTTING.name
            )

            val active = snapshot.documents
                .mapNotNull { doc -> doc.toObject(PermohonanDto::class.java)?.toDomain() }
                .firstOrNull { it.status.name !in terminalStatuses }

            Result.Success(active)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    private suspend fun fetchBerkas(permohonanId: String): List<BerkasLampiran> {
        return try {
            val snapshot = firestore.collection(COLLECTION)
                .document(permohonanId)
                .collection(SUBCOLLECTION_BERKAS)
                .get()
                .await()

            snapshot.documents.mapNotNull { doc ->
                val dto = doc.toObject(BerkasDto::class.java) ?: return@mapNotNull null
                val metadata = dto.toDomain()
                if (metadata.kategori == KategoriBerkas.SURAT_PERSETUJUAN_MITRA ||
                    metadata.kategori == KategoriBerkas.TRANSKRIP_NILAI ||
                    metadata.kategori == KategoriBerkas.FORM_PENDAFTARAN_KP
                ) {
                    BerkasLampiran(
                        kategori = metadata.kategori,
                        metadata = metadata
                    )
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override fun observeAllPermohonanForStats(): Flow<List<PermohonanKP>> = callbackFlow {
        val listener = firestore.collection(COLLECTION)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PermohonanDto::class.java)?.toDomain()
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun deletePermohonan(id: String): Result<Unit> {
        return try {
            // Delete all berkas in subcollection first
            val berkasSnapshot = firestore.collection(COLLECTION)
                .document(id)
                .collection(SUBCOLLECTION_BERKAS)
                .get()
                .await()
            for (doc in berkasSnapshot.documents) {
                doc.reference.delete().await()
            }
            // Then delete the parent document
            firestore.collection(COLLECTION).document(id).delete().await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun updatePermohonanMetadata(
        id: String,
        namaMitra: String,
        alamatMitra: String,
        jenis: com.aplikasikp.domain.model.enums.JenisKP,
        periode: com.aplikasikp.domain.model.PeriodeKP,
        jumlahSks: Int
    ): Result<Unit> {
        return try {
            val updates = mapOf(
                "namaMitra" to namaMitra,
                "alamatMitra" to alamatMitra,
                "jenis" to jenis.name,
                "periodeMulai" to periode.mulai.toString(),
                "periodeSelesai" to periode.selesai.toString(),
                "jumlahSks" to jumlahSks,
                "updatedAt" to System.currentTimeMillis()
            )
            firestore.collection(COLLECTION).document(id).update(updates).await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }
}

