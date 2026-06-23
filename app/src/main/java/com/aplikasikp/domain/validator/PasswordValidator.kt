package com.aplikasikp.domain.validator

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result

object PasswordValidator {
    private const val MIN_LENGTH = 8

    fun validate(password: String): Result<Unit> {
        return if (password.length >= MIN_LENGTH) {
            Result.Success(Unit)
        } else {
            Result.Error(AppError.Validation("Kata sandi minimal 8 karakter"))
        }
    }
}