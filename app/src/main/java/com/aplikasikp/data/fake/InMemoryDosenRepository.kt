package com.aplikasikp.data.fake

import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.repository.DosenRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class InMemoryDosenRepository(
    private val userRepository: InMemoryUserRepository,
    private val permohonanRepository: InMemoryPermohonanRepository
) : DosenRepository {

    override fun observeDosenAktif(): Flow<List<Dosen>> =
        userRepository.observeAllDosen().map { dosenList ->
            dosenList.filter { it.aktif }
        }

    override suspend fun isDosenSedangMembimbing(dosenId: String): Result<Boolean> {
        val allPermohonan = permohonanRepository.getAllPermohonan()
        val sedangMembimbing = allPermohonan.any { permohonan ->
            val plotting = permohonan.plotting
            permohonan.status == StatusPermohonan.DIPLOTTING &&
                plotting != null &&
                plotting.dosbingId == dosenId
        }
        return Result.Success(sedangMembimbing)
    }
}
