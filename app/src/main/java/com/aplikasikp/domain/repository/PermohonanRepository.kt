package com.aplikasikp.domain.repository

import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.PlottingDosbing
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.coroutines.flow.Flow

interface PermohonanRepository {
    suspend fun createPermohonan(permohonan: PermohonanKP): Result<String>
    suspend fun getPermohonanById(id: String): Result<PermohonanKP>
    fun observePermohonanByMahasiswa(mahasiswaId: String): Flow<List<PermohonanKP>>
    fun observeAllPermohonan(): Flow<List<PermohonanKP>>
    fun observePermohonanSah(): Flow<List<PermohonanKP>>
    suspend fun updateStatus(id: String, status: StatusPermohonan): Result<Unit>
    suspend fun updateStatusWithCatatan(id: String, status: StatusPermohonan, catatanRevisi: String?, koordinatorId: String? = null): Result<Unit>
    suspend fun updateTendikVerifikator(id: String, tendikId: String): Result<Unit>
    suspend fun savePlotting(id: String, plotting: PlottingDosbing, koordinatorId: String): Result<Unit>
    suspend fun getActivePermohonan(mahasiswaId: String): Result<PermohonanKP?>
    fun observeAllPermohonanForStats(): Flow<List<PermohonanKP>>
    suspend fun deletePermohonan(id: String): Result<Unit>
    suspend fun updatePermohonanMetadata(
        id: String,
        namaMitra: String,
        alamatMitra: String,
        jenis: com.aplikasikp.domain.model.enums.JenisKP,
        periode: com.aplikasikp.domain.model.PeriodeKP,
        jumlahSks: Int
    ): Result<Unit>
}

