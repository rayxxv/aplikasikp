package com.aplikasikp.domain.validator

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result

object CatatanRevisiValidator {

    fun validate(catatan: String): Result<Unit> {
        return if (catatan.isNotBlank()) {
            Result.Success(Unit)
        } else {
            Result.Error(AppError.Validation("Catatan revisi tidak boleh kosong"))
        }
    }
}