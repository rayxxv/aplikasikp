@file:Suppress("RESULT_CLASS_WITH_NULLABLE_OPERATOR")

package com.aplikasikp.domain

sealed class Result<out T> {

    data class Success<T>(val value: T) : Result<T>()

    data class Error(val cause: AppError) : Result<Nothing>()

    data object Loading : Result<Nothing>()
}





inline fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) action(value)
    return this
}

inline fun <T> Result<T>.onError(action: (AppError) -> Unit): Result<T> {
    if (this is Result.Error) action(cause)
    return this
}