package com.aplikasikp.domain.repository

import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Admin
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.Tendik
import com.aplikasikp.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    suspend fun getUserById(uid: String): Result<User>
    suspend fun createMahasiswa(mahasiswa: Mahasiswa): Result<Unit>
    suspend fun createDosen(dosen: Dosen): Result<Unit>
    suspend fun createTendik(tendik: Tendik): Result<Unit>
    suspend fun createAdmin(admin: Admin): Result<Unit>
    suspend fun updateMahasiswa(mahasiswa: Mahasiswa): Result<Unit>
    suspend fun updateDosen(dosen: Dosen): Result<Unit>
    suspend fun searchMahasiswa(query: String): Result<List<Mahasiswa>>
    suspend fun searchDosen(query: String): Result<List<Dosen>>
    fun observeAllMahasiswa(): Flow<List<Mahasiswa>>
    fun observeAllDosen(): Flow<List<Dosen>>
    fun observeAllTendik(): Flow<List<Tendik>>
    suspend fun updateProfilPhoto(uid: String, fotoProfil: BerkasMetadata): Result<Unit>
    suspend fun resetPasswordToDefault(uid: String, tempPassword: String = "12345678"): Result<Unit>
    suspend fun deleteUser(uid: String): Result<Unit>
}