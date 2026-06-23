package com.aplikasikp.domain.repository

import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.StorageRef

interface StorageRepository {
    suspend fun upload(
        path: String,
        bytes: ByteArray,
        mime: String,
        onProgress: ((Float) -> Unit)? = null
    ): Result<StorageRef>

    suspend fun delete(storagePath: String): Result<Unit>
    suspend fun getDownloadUrl(storagePath: String): Result<String>
}