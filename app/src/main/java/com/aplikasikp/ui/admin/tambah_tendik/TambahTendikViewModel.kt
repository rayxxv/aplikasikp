package com.aplikasikp.ui.admin.tambah_tendik

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.model.Tendik
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.validator.EmailValidator
import com.aplikasikp.domain.validator.PasswordValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TambahTendikUiState(
    val nama: String = "",
    val email: String = "",
    val password: String = "",
    val isKoordinator: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val nip: String = "",
)

class TambahTendikViewModel (
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TambahTendikUiState())
    val uiState: StateFlow<TambahTendikUiState> = _uiState.asStateFlow()

    fun onNipChange(value: String) {
        _uiState.update { it.copy(nip = value, errorMessage = null) }
    }

    fun onNamaChange(value: String) {
        _uiState.update { it.copy(nama = value, errorMessage = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onSubmit() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val validationError = validateInputs(state.email, state.password, state.nip, state.nama)
            if (validationError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = validationError) }
                return@launch
            }

            val uniqueError = checkEmailAndNipUniqueness(state.email, state.nip)
            if (uniqueError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = uniqueError) }
                return@launch
            }

            val uid = createAuthAccount(state.email, state.password) ?: return@launch

            createTendikProfile(uid, state.nip, state.nama, state.email)
        }
    }

    private fun validateInputs(email: String, pass: String, nip: String, nama: String): String? {
        val emailValidation = EmailValidator.validate(email)
        if (emailValidation is Result.Error) return emailValidation.cause.message
        val passwordValidation = PasswordValidator.validate(pass)
        if (passwordValidation is Result.Error) return passwordValidation.cause.message
        if (nip.isBlank()) return "NIP tidak boleh kosong"
        if (nama.isBlank()) return "Nama tidak boleh kosong"
        return null
    }

    private suspend fun checkEmailAndNipUniqueness(email: String, nip: String): String? {
        val emailDosenSearchResult = userRepository.searchDosen(email)
        if (emailDosenSearchResult !is Result.Success) return (emailDosenSearchResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan"
        if (emailDosenSearchResult.value.any { it.email.equals(email, ignoreCase = true) }) {
            return "Email sudah digunakan"
        }

        val emailMahasiswaSearchResult = userRepository.searchMahasiswa(email)
        if (emailMahasiswaSearchResult !is Result.Success) return (emailMahasiswaSearchResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan"
        if (emailMahasiswaSearchResult.value.any { it.email.equals(email, ignoreCase = true) }) {
            return "Email sudah digunakan"
        }

        val allTendik = try {
            userRepository.observeAllTendik().first()
        } catch (e: Exception) {
            return "Gagal memproses validasi NIP"
        }
        if (allTendik.any { it.nip == nip }) {
            return "NIP sudah digunakan oleh Tendik lain"
        }
        return null
    }

    private suspend fun createAuthAccount(email: String, pass: String): String? {
        val result = authRepository.adminCreateUser(email, pass)
        if (result !is Result.Success) {
            _uiState.update { it.copy(isLoading = false, errorMessage = (result as? Result.Error)?.cause?.message ?: "Terjadi kesalahan") }
            return null
        }
        return result.value
    }

    private suspend fun createTendikProfile(uid: String, nip: String, nama: String, email: String) {
        val tendik = Tendik(id = uid, nip = nip, nama = nama, email = email)
        val result = userRepository.createTendik(tendik)
        when (result) {
            is Result.Success -> _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            is Result.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = result.cause.message) }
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
