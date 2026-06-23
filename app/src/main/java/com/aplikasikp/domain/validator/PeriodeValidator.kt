package com.aplikasikp.domain.validator

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import kotlinx.datetime.LocalDate

object PeriodeValidator {
    fun validate(mulai: LocalDate, selesai: LocalDate): Result<Unit> {
        return if (selesai > mulai) {
            Result.Success(Unit)
        } else {
            Result.Error(AppError.Validation("Tanggal selesai harus setelah tanggal mulai"))
        }
    }
}