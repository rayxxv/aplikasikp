package com.aplikasikp.data.fake

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Admin
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.Tendik
import com.aplikasikp.domain.model.User
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class InMemoryUserRepository : UserRepository {

    private val _users = MutableStateFlow<Map<String, User>>(emptyMap())

    override suspend fun getUserById(uid: String): Result<User> {
        val user = _users.value[uid]
        return if (user != null) {
            Result.Success(user)
        } else {
            Result.Error(AppError.NotFound("Pengguna dengan id '$uid' tidak ditemukan"))
        }
    }

    override suspend fun createMahasiswa(mahasiswa: Mahasiswa): Result<Unit> {
        _users.update { current -> current + (mahasiswa.id to mahasiswa) }
        return Result.Success(Unit)
    }

    override suspend fun createDosen(dosen: Dosen): Result<Unit> {
        _users.update { current -> current + (dosen.id to dosen) }
        return Result.Success(Unit)
    }

    override suspend fun createTendik(tendik: Tendik): Result<Unit> {
        _users.update { current -> current + (tendik.id to tendik) }
        return Result.Success(Unit)
    }

    override suspend fun createAdmin(admin: Admin): Result<Unit> {
        _users.update { current -> current + (admin.id to admin) }
        return Result.Success(Unit)
    }

    override suspend fun updateMahasiswa(mahasiswa: Mahasiswa): Result<Unit> {
        if (!_users.value.containsKey(mahasiswa.id)) {
            return Result.Error(AppError.NotFound("Mahasiswa dengan id '${mahasiswa.id}' tidak ditemukan"))
        }
        _users.update { current -> current + (mahasiswa.id to mahasiswa) }
        return Result.Success(Unit)
    }

    override suspend fun updateDosen(dosen: Dosen): Result<Unit> {
        if (!_users.value.containsKey(dosen.id)) {
            return Result.Error(AppError.NotFound("Dosen dengan id '${dosen.id}' tidak ditemukan"))
        }
        _users.update { current -> current + (dosen.id to dosen) }
        return Result.Success(Unit)
    }

    override suspend fun searchMahasiswa(query: String): Result<List<Mahasiswa>> {
        val results = _users.value.values
            .filterIsInstance<Mahasiswa>()
            .filter { mahasiswa ->
                mahasiswa.nim.contains(query, ignoreCase = true) ||
                        mahasiswa.nama.contains(query, ignoreCase = true) ||
                        mahasiswa.email.contains(query, ignoreCase = true)
            }
        return Result.Success(results)
    }

    override suspend fun searchDosen(query: String): Result<List<Dosen>> {
        val results = _users.value.values
            .filterIsInstance<Dosen>()
            .filter { dosen ->
                dosen.nip.contains(query, ignoreCase = true) ||
                        dosen.nama.contains(query, ignoreCase = true) ||
                        dosen.email.contains(query, ignoreCase = true)
            }
        return Result.Success(results)
    }

    override fun observeAllMahasiswa(): Flow<List<Mahasiswa>> =
        _users.map { usersMap ->
            usersMap.values.filterIsInstance<Mahasiswa>()
        }

    override fun observeAllDosen(): Flow<List<Dosen>> =
        _users.map { usersMap ->
            usersMap.values.filterIsInstance<Dosen>()
        }

    override fun observeAllTendik(): Flow<List<Tendik>> =
        _users.map { usersMap ->
            usersMap.values.filterIsInstance<Tendik>()
        }

    override suspend fun updateProfilPhoto(uid: String, fotoProfil: BerkasMetadata): Result<Unit> {
        val user = _users.value[uid]
            ?: return Result.Error(AppError.NotFound("Pengguna dengan id '$uid' tidak ditemukan"))

        val updated: User = when (user) {
            is Mahasiswa -> user.copy(fotoProfil = fotoProfil)
            is Dosen     -> user.copy(fotoProfil = fotoProfil)
            is Tendik    -> user.copy(fotoProfil = fotoProfil)
            is Admin     -> user.copy(fotoProfil = fotoProfil)
        }
        _users.update { current -> current + (uid to updated) }
        return Result.Success(Unit)
    }

    override suspend fun resetPasswordToDefault(uid: String, tempPassword: String): Result<Unit> {
        return Result.Success(Unit)
    }

    override suspend fun deleteUser(uid: String): Result<Unit> {
        _users.update { current -> current - uid }
        return Result.Success(Unit)
    }

    internal fun insertDirect(user: User) {
        _users.update { current -> current + (user.id to user) }
    }
}