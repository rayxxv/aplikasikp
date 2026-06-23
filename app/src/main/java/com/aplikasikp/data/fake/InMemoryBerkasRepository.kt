package com.aplikasikp.data.fake

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.repository.BerkasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

class InMemoryBerkasRepository : BerkasRepository {

    private val _store = MutableStateFlow<Map<String, BerkasMetadata>>(emptyMap())

    override suspend fun saveBerkasMetadata(metadata: BerkasMetadata): Result<Unit> {
        _store.value = _store.value + (metadata.id to metadata)
        return Result.Success(Unit)
    }

    override suspend fun updateBerkasStatus(
        permohonanId: String,
        berkasId: String,
        status: StatusVerifikasi,
        catatanRevisi: String?,
        verifiedBy: String?
    ): Result<Unit> {
        val current = _store.value[berkasId]
            ?: return Result.Error(AppError.NotFound("Berkas dengan id=$berkasId tidak ditemukan"))
        val updated = current.copy(
            statusVerifikasi = status,
            catatanRevisi = catatanRevisi,
            verifiedBy = verifiedBy,
            verifiedAt = Clock.System.now()
        )
        _store.value = _store.value + (berkasId to updated)
        return Result.Success(Unit)
    }

    override suspend fun deleteBerkasMetadata(permohonanId: String, berkasId: String): Result<Unit> {
        _store.value = _store.value - berkasId
        return Result.Success(Unit)
    }

    override suspend fun getBerkasById(berkasId: String): Result<BerkasMetadata> {
        val berkas = _store.value[berkasId]
            ?: return Result.Error(AppError.NotFound("Berkas dengan id=$berkasId tidak ditemukan"))
        return Result.Success(berkas)
    }

    override fun observeBerkasByPermohonan(permohonanId: String): Flow<List<BerkasMetadata>> =
        _store.map { map ->
            map.values.filter {
                it.permohonanId == permohonanId && (
                    it.kategori == KategoriBerkas.SURAT_PERSETUJUAN_MITRA ||
                    it.kategori == KategoriBerkas.TRANSKRIP_NILAI ||
                    it.kategori == KategoriBerkas.FORM_PENDAFTARAN_KP
                )
            }
        }

    internal fun insertDirect(berkas: BerkasMetadata) {
        _store.value = _store.value + (berkas.id to berkas)
    }

    override suspend fun getBerkasByDirectPath(
        permohonanId: String,
        berkasId: String
    ): Result<BerkasMetadata> = getBerkasById(berkasId)
}
