package com.aplikasikp.data.firebase

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.aplikasikp.data.firebase.dto.UserDto
import com.aplikasikp.data.firebase.dto.toDomain
import com.aplikasikp.data.firebase.dto.toDto
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Admin
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.Tendik
import com.aplikasikp.domain.model.User
import com.aplikasikp.domain.repository.UserRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
class FirestoreUserRepositoryImpl (
    private val firestore: FirebaseFirestore
) : UserRepository {

    override suspend fun getUserById(uid: String): Result<User> {
        return try {
            val snapshot = firestore.collection(COLLECTION_USERS).document(uid).get().await()
            val dto = snapshot.toObject(UserDto::class.java)
                ?: return Result.Error(AppError.NotFound("Profil pengguna tidak ditemukan: $uid"))
            val user = dto.toDomain()
                ?: return Result.Error(AppError.NotFound("Role pengguna tidak dikenali: $uid"))
            Result.Success(user)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun createMahasiswa(mahasiswa: Mahasiswa): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(mahasiswa.id)
                .set(mahasiswa.toDto(), SetOptions.merge())
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun createDosen(dosen: Dosen): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(dosen.id)
                .set(dosen.toDto(), SetOptions.merge())
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun createTendik(tendik: Tendik): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(tendik.id)
                .set(tendik.toDto(), SetOptions.merge())
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun createAdmin(admin: Admin): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(admin.id)
                .set(admin.toDto(), SetOptions.merge())
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun updateMahasiswa(mahasiswa: Mahasiswa): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(mahasiswa.id)
                .set(mahasiswa.toDto(), SetOptions.merge())
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun updateDosen(dosen: Dosen): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(dosen.id)
                .set(dosen.toDto(), SetOptions.merge())
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun searchMahasiswa(query: String): Result<List<Mahasiswa>> {
        return try {
            val snapshot = firestore.collection(COLLECTION_USERS)
                .whereEqualTo(FIELD_ROLE, ROLE_MAHASISWA)
                .get()
                .await()

            val lowerQuery = query.lowercase()
            val results = snapshot.documents
                .mapNotNull { it.toObject(UserDto::class.java)?.toDomain() }
                .filterIsInstance<Mahasiswa>()
                .filter { mahasiswa ->
                    mahasiswa.nim.lowercase().contains(lowerQuery) ||
                            mahasiswa.nama.lowercase().contains(lowerQuery)
                }
            Result.Success(results)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun searchDosen(query: String): Result<List<Dosen>> {
        return try {
            val snapshot = firestore.collection(COLLECTION_USERS)
                .whereIn(FIELD_ROLE, listOf(ROLE_DOSEN, ROLE_KOORDINATOR))
                .get()
                .await()

            val lowerQuery = query.lowercase()
            val results = snapshot.documents
                .mapNotNull { it.toObject(UserDto::class.java)?.toDomain() }
                .filterIsInstance<Dosen>()
                .filter { dosen ->
                    dosen.nip.lowercase().contains(lowerQuery) ||
                            dosen.nama.lowercase().contains(lowerQuery)
                }
            Result.Success(results)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override fun observeAllMahasiswa(): Flow<List<Mahasiswa>> = callbackFlow {
        val listenerRegistration = firestore.collection(COLLECTION_USERS)
            .whereEqualTo(FIELD_ROLE, ROLE_MAHASISWA)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(UserDto::class.java)?.toDomain() }
                    ?.filterIsInstance<Mahasiswa>()
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { listenerRegistration.remove() }
    }

    override fun observeAllDosen(): Flow<List<Dosen>> = callbackFlow {
        val listenerRegistration = firestore.collection(COLLECTION_USERS)
            .whereIn(FIELD_ROLE, listOf(ROLE_DOSEN, ROLE_KOORDINATOR))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(UserDto::class.java)?.toDomain() }
                    ?.filterIsInstance<Dosen>()
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { listenerRegistration.remove() }
    }

    override fun observeAllTendik(): Flow<List<Tendik>> = callbackFlow {
        val listenerRegistration = firestore.collection(COLLECTION_USERS)
            .whereEqualTo(FIELD_ROLE, "TENDIK")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(UserDto::class.java)?.toDomain() }
                    ?.filterIsInstance<Tendik>()
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { listenerRegistration.remove() }
    }

    override suspend fun updateProfilPhoto(uid: String, fotoProfil: BerkasMetadata): Result<Unit> {
        return try {
            val updates = mapOf(
                FIELD_FOTO_PROFIL_STORAGE_PATH to fotoProfil.storagePath,
                FIELD_FOTO_PROFIL_DOWNLOAD_URL to fotoProfil.downloadUrl,
                FIELD_FOTO_PROFIL_MIME to fotoProfil.mime,
                FIELD_FOTO_PROFIL_UKURAN_BYTE to fotoProfil.ukuranByte,
                FIELD_FOTO_PROFIL_UPLOADED_AT to fotoProfil.uploadedAt.toEpochMilliseconds()
            )
            firestore.collection(COLLECTION_USERS)
                .document(uid)
                .update(updates)
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun resetPasswordToDefault(uid: String, tempPassword: String): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(uid)
                .update("tempPassword", tempPassword)
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun deleteUser(uid: String): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(uid)
                .delete()
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    private companion object {
        const val COLLECTION_USERS = "users"
        const val FIELD_ROLE = "role"
        const val FIELD_FOTO_PROFIL_STORAGE_PATH = "fotoProfilStoragePath"
        const val FIELD_FOTO_PROFIL_DOWNLOAD_URL = "fotoProfilDownloadUrl"
        const val FIELD_FOTO_PROFIL_MIME = "fotoProfilMime"
        const val FIELD_FOTO_PROFIL_UKURAN_BYTE = "fotoProfilUkuranByte"
        const val FIELD_FOTO_PROFIL_UPLOADED_AT = "fotoProfilUploadedAt"

        const val ROLE_MAHASISWA = "MAHASISWA"
        const val ROLE_DOSEN = "DOSEN"
        const val ROLE_KOORDINATOR = "KOORDINATOR"
    }
}