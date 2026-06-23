package com.aplikasikp.domain.repository

import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import kotlinx.coroutines.flow.Flow

interface BerkasRepository {
    suspend fun saveBerkasMetadata(metadata: BerkasMetadata): Result<Unit>
    suspend fun updateBerkasStatus(
        permohonanId: String,
        berkasId: String,
        status: StatusVerifikasi,
        catatanRevisi: String? = null,
        verifiedBy: String? = null
    ): Result<Unit>

    suspend fun deleteBerkasMetadata(permohonanId: String, berkasId: String): Result<Unit>
    fun observeBerkasByPermohonan(permohonanId: String): Flow<List<BerkasMetadata>>
    suspend fun getBerkasById(berkasId: String): Result<BerkasMetadata>
    suspend fun getBerkasByDirectPath(permohonanId: String, berkasId: String): Result<BerkasMetadata>
}
