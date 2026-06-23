package com.aplikasikp.domain.repository

import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Dosen
import kotlinx.coroutines.flow.Flow

interface DosenRepository {
    fun observeDosenAktif(): Flow<List<Dosen>>
    suspend fun isDosenSedangMembimbing(dosenId: String): Result<Boolean>
}