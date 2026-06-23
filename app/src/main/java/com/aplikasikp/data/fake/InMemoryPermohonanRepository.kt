package com.aplikasikp.data.fake

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.PlottingDosbing
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.repository.PermohonanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import java.util.UUID

class InMemoryPermohonanRepository : PermohonanRepository {

    private val _store = MutableStateFlow<Map<String, PermohonanKP>>(emptyMap())

    override suspend fun createPermohonan(permohonan: PermohonanKP): Result<String> {
        val id = permohonan.id.ifBlank { UUID.randomUUID().toString() }
        val entry = if (permohonan.id.isBlank()) permohonan.copy(id = id) else permohonan
        _store.value = _store.value + (id to entry)
        return Result.Success(id)
    }

    override suspend fun updateStatus(id: String, status: StatusPermohonan): Result<Unit> {
        val current = _store.value[id]
            ?: return Result.Error(AppError.NotFound("Permohonan dengan id=$id tidak ditemukan"))
        val updated = current.copy(status = status, updatedAt = Clock.System.now())
        _store.value = _store.value + (id to updated)
        return Result.Success(Unit)
    }

    override suspend fun updateStatusWithCatatan(
        id: String,
        status: StatusPermohonan,
        catatanRevisi: String?,
        koordinatorId: String?
    ): Result<Unit> {
        val current = _store.value[id]
            ?: return Result.Error(AppError.NotFound("Permohonan dengan id=$id tidak ditemukan"))
        val updated = current.copy(
            status = status,
            catatanRevisi = catatanRevisi,
            koordinatorPlottingId = koordinatorId ?: current.koordinatorPlottingId,
            updatedAt = Clock.System.now()
        )
        _store.value = _store.value + (id to updated)
        return Result.Success(Unit)
    }

    override suspend fun updateTendikVerifikator(id: String, tendikId: String): Result<Unit> {
        val current = _store.value[id]
            ?: return Result.Error(AppError.NotFound("Permohonan dengan id=$id tidak ditemukan"))
        val updated = current.copy(
            tendikVerifikatorId = tendikId,
            updatedAt = Clock.System.now()
        )
        _store.value = _store.value + (id to updated)
        return Result.Success(Unit)
    }

    override suspend fun savePlotting(
        id: String,
        plotting: PlottingDosbing,
        koordinatorId: String
    ): Result<Unit> {
        val current = _store.value[id]
            ?: return Result.Error(AppError.NotFound("Permohonan dengan id=$id tidak ditemukan"))
        val updated = current.copy(
            plotting = plotting,
            koordinatorPlottingId = koordinatorId,
            status = StatusPermohonan.DIPLOTTING,
            updatedAt = Clock.System.now()
        )
        _store.value = _store.value + (id to updated)
        return Result.Success(Unit)
    }

    override suspend fun getPermohonanById(id: String): Result<PermohonanKP> {
        val permohonan = _store.value[id]
            ?: return Result.Error(AppError.NotFound("Permohonan dengan id=$id tidak ditemukan"))
        return Result.Success(permohonan)
    }

    override suspend fun getActivePermohonan(mahasiswaId: String): Result<PermohonanKP?> {
        val active = _store.value.values.firstOrNull { permohonan ->
            permohonan.mahasiswaId == mahasiswaId &&
                    permohonan.status != StatusPermohonan.DITOLAK &&
                    permohonan.status != StatusPermohonan.TIDAK_DISETUJUI &&
                    permohonan.status != StatusPermohonan.DIPLOTTING
        }
        return Result.Success(active)
    }

    override fun observePermohonanByMahasiswa(mahasiswaId: String): Flow<List<PermohonanKP>> =
        _store.map { map ->
            map.values.filter { it.mahasiswaId == mahasiswaId }
        }

    override fun observeAllPermohonan(): Flow<List<PermohonanKP>> =
        _store.map { map ->
            map.values.filter { permohonan ->
                permohonan.status == StatusPermohonan.DIAJUKAN ||
                        permohonan.status == StatusPermohonan.SEDANG_DIVERIFIKASI
            }
        }

    override fun observePermohonanSah(): Flow<List<PermohonanKP>> =
        _store.map { map ->
            map.values.filter { permohonan ->
                permohonan.status == StatusPermohonan.SAH && permohonan.plotting == null
            }
        }


    internal fun getAllPermohonan(): List<PermohonanKP> = _store.value.values.toList()

    internal fun insertDirect(permohonan: PermohonanKP) {
        _store.value = _store.value + (permohonan.id to permohonan)
    }

    override fun observeAllPermohonanForStats(): Flow<List<PermohonanKP>> =
        _store.map { it.values.toList() }

    override suspend fun deletePermohonan(id: String): Result<Unit> {
        _store.value = _store.value - id
        return Result.Success(Unit)
    }

    override suspend fun updatePermohonanMetadata(
        id: String,
        namaMitra: String,
        alamatMitra: String,
        jenis: com.aplikasikp.domain.model.enums.JenisKP,
        periode: com.aplikasikp.domain.model.PeriodeKP,
        jumlahSks: Int
    ): Result<Unit> {
        val current = _store.value[id]
            ?: return Result.Error(AppError.NotFound("Permohonan dengan id=$id tidak ditemukan"))
        val updated = current.copy(
            namaMitra = namaMitra,
            alamatMitra = alamatMitra,
            jenis = jenis,
            periode = periode,
            jumlahSks = jumlahSks,
            updatedAt = Clock.System.now()
        )
        _store.value = _store.value + (id to updated)
        return Result.Success(Unit)
    }
}

