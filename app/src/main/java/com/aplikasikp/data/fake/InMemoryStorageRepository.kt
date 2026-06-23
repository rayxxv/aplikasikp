package com.aplikasikp.data.fake

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.StorageRef
import com.aplikasikp.domain.repository.StorageRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InMemoryStorageRepository : StorageRepository {

    private val store = mutableMapOf<String, ByteArray>()
    private val mutex = Mutex()

    override suspend fun upload(
        path: String,
        bytes: ByteArray,
        mime: String,
        onProgress: ((Float) -> Unit)?
    ): Result<StorageRef> {
        mutex.withLock {
            store[path] = bytes
        }
        onProgress?.invoke(1.0f)
        val downloadUrl = buildMockUrl(path)
        return Result.Success(StorageRef(storagePath = path, downloadUrl = downloadUrl))
    }

    override suspend fun delete(storagePath: String): Result<Unit> {
        mutex.withLock {
            store.remove(storagePath)
        }
        return Result.Success(Unit)
    }

    override suspend fun getDownloadUrl(storagePath: String): Result<String> {
        val exists = mutex.withLock { store.containsKey(storagePath) }
        return if (exists) {
            Result.Success(buildMockUrl(storagePath))
        } else {
            Result.Error(AppError.NotFound("Berkas dengan path '$storagePath' tidak ditemukan"))
        }
    }

    private fun buildMockUrl(path: String): String = "mock://files/${path.hashCode()}"
}