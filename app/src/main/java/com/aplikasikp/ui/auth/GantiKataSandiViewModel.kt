package com.aplikasikp.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.validator.PasswordValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GantiKataSandiUiState(
    val kataKandiLama: String = "",
    val kataKandiBaru: String = "",
    val konfirmasiKataKandiBaru: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
)

class GantiKataSandiViewModel (
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GantiKataSandiUiState())
    val uiState: StateFlow<GantiKataSandiUiState> = _uiState.asStateFlow()

    fun onKataKandiLamaChange(value: String) {
        _uiState.update { it.copy(kataKandiLama = value, errorMessage = null) }
    }

    fun onKataKandiBaruChange(value: String) {
        _uiState.update { it.copy(kataKandiBaru = value, errorMessage = null) }
    }

    fun onKonfirmasiChange(value: String) {
        _uiState.update { it.copy(konfirmasiKataKandiBaru = value, errorMessage = null) }
    }

    fun onSimpanClick() {
        val state = _uiState.value

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val error = validateInput(state.kataKandiLama, state.kataKandiBaru, state.konfirmasiKataKandiBaru)
            if (error != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = error) }
                return@launch
            }

            performPasswordChange(state.kataKandiLama, state.kataKandiBaru)
        }
    }

    private fun validateInput(lama: String, baru: String, konfirmasi: String): String? {
        if (baru != konfirmasi) {
            return "Konfirmasi kata sandi tidak cocok"
        }
        val validationResult = PasswordValidator.validate(baru)
        if (validationResult is Result.Error) {
            return validationResult.cause.message
        }
        if (baru == lama) {
            return "Kata sandi baru tidak boleh sama dengan kata sandi lama"
        }
        return null
    }

    private suspend fun performPasswordChange(lama: String, baru: String) {
        val result = authRepository.changePassword(lama, baru)
        when (result) {
            is Result.Success -> {
                _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            }
            is Result.Error -> {
                _uiState.update { it.copy(isLoading = false, errorMessage = result.cause.message) }
            }
            else -> Unit
        }
    }

    fun consumeSuccess() {
        _uiState.update { it.copy(isSuccess = false) }
    }

    fun consumeError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}