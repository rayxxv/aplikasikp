package com.aplikasikp.domain.validator

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result

object EmailValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validate(email: String): Result<Unit> {
        return if (email.isNotBlank() && EMAIL_REGEX.matches(email)) {
            Result.Success(Unit)
        } else {
            Result.Error(AppError.Validation("Format email tidak valid"))
        }
    }
}