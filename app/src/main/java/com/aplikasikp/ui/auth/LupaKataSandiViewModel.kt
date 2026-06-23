package com.aplikasikp.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.validator.EmailValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LupaKataSandiUiState(
    val email: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isEmailSent: Boolean = false,
)

class LupaKataSandiViewModel (
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LupaKataSandiUiState())
    val uiState: StateFlow<LupaKataSandiUiState> = _uiState.asStateFlow()

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun onKirimClick() {
        val email = _uiState.value.email.trim()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val emailError = validateEmailInput(email)
            if (emailError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = emailError) }
                return@launch
            }

            performSendPasswordResetEmail(email)
        }
    }

    private fun validateEmailInput(email: String): String? {
        val validationResult = EmailValidator.validate(email)
        if (validationResult is Result.Error) {
            return validationResult.cause.message
        }
        return null
    }

    private suspend fun performSendPasswordResetEmail(email: String) {
        val result = authRepository.sendPasswordResetEmail(email)
        when (result) {
            is Result.Success -> {
                _uiState.update { it.copy(isLoading = false, isEmailSent = true) }
            }
            is Result.Error -> {
                val message = when (val error = result.cause) {
                    is AppError.Validation -> error.message
                    is AppError.Network -> "Gagal terhubung ke server, periksa koneksi internet Anda"
                    is AppError.NotFound -> "Email tidak terdaftar atau tidak ditemukan"
                    else -> "Terjadi kesalahan, silakan coba lagi"
                }
                _uiState.update { it.copy(isLoading = false, errorMessage = message) }
            }
            else -> Unit
        }
    }
}