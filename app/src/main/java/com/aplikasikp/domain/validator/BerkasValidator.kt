package com.aplikasikp.domain.validator

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result

object BerkasValidator {
    val ALLOWED_MIME_TYPES: Set<String> = setOf(
        "application/pdf",
        "application/x-pdf",
        "image/jpeg",
        "image/jpg",
        "image/png"
    )

    const val MAX_SIZE_BYTES: Long = 2L * 1024L * 1024L

    fun validateMime(mime: String): Result<Unit> {
        return if (mime in ALLOWED_MIME_TYPES) {
            Result.Success(Unit)
        } else {
            Result.Error(AppError.Storage.InvalidMimeType())
        }
    }

    fun validateSize(sizeBytes: Long): Result<Unit> {
        return if (sizeBytes <= MAX_SIZE_BYTES) {
            Result.Success(Unit)
        } else {
            Result.Error(AppError.Storage.FileTooLarge())
        }
    }

    fun validate(mime: String, sizeBytes: Long): Result<Unit> {
        val mimeResult = validateMime(mime)
        if (mimeResult is Result.Error) return mimeResult

        return validateSize(sizeBytes)
    }
}