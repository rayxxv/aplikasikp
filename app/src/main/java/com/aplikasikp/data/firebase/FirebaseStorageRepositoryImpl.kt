package com.aplikasikp.data.firebase

import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.StorageRef
import com.aplikasikp.domain.repository.StorageRepository
import kotlinx.coroutines.tasks.await
class FirebaseStorageRepositoryImpl (
    private val storage: FirebaseStorage
) : StorageRepository {

    override suspend fun upload(
        path: String,
        bytes: ByteArray,
        mime: String,
        onProgress: ((Float) -> Unit)?
    ): Result<StorageRef> {
        return try {
            val ref = storage.reference.child(path)
            val metadata = StorageMetadata.Builder()
                .setContentType(mime)
                .build()

            val uploadTask = ref.putBytes(bytes, metadata)

            if (onProgress != null) {
                uploadTask.addOnProgressListener { snapshot ->
                    val total = snapshot.totalByteCount
                    val progress = if (total > 0L) {
                        snapshot.bytesTransferred.toFloat() / total.toFloat()
                    } else {
                        0f
                    }
                    onProgress(progress)
                }
            }

            uploadTask.await()
            val downloadUrl = ref.downloadUrl.await().toString()
            Result.Success(StorageRef(storagePath = path, downloadUrl = downloadUrl))
        } catch (e: Exception) {
            Result.Error(AppError.Storage.UploadFailed(e.message ?: "Unggahan gagal, silakan coba lagi"))
        }
    }

    override suspend fun delete(storagePath: String): Result<Unit> {
        return try {
            storage.reference.child(storagePath).delete().await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Storage.DeleteFailed(e.message ?: "Gagal menghapus berkas"))
        }
    }

    override suspend fun getDownloadUrl(storagePath: String): Result<String> {
        return try {
            val url = storage.reference.child(storagePath).downloadUrl.await().toString()
            Result.Success(url)
        } catch (e: Exception) {
            Result.Error(AppError.NotFound("Berkas tidak ditemukan: $storagePath"))
        }
    }
}