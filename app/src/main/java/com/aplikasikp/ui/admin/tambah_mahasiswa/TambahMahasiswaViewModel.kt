package com.aplikasikp.ui.admin.tambah_mahasiswa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.validator.EmailValidator
import com.aplikasikp.domain.validator.PasswordValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TambahMahasiswaUiState(
    val nim: String = "",
    val nama: String = "",
    val programStudi: String = "Informatika",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
)

class TambahMahasiswaViewModel (
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TambahMahasiswaUiState())
    val uiState: StateFlow<TambahMahasiswaUiState> = _uiState.asStateFlow()

    fun onNimChange(value: String) {
        _uiState.update { it.copy(nim = value, errorMessage = null) }
    }

    fun onNamaChange(value: String) {
        _uiState.update { it.copy(nama = value, errorMessage = null) }
    }

    fun onProgramStudiChange(value: String) {
        _uiState.update { it.copy(programStudi = value, errorMessage = null) }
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

            val validationError = validateInputs(state.email, state.password, state.nim, state.nama)
            if (validationError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = validationError) }
                return@launch
            }

            val uniqueError = checkEmailAndNimUniqueness(state.email, state.nim)
            if (uniqueError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = uniqueError) }
                return@launch
            }

            val uid = createAuthAccount(state.email, state.password) ?: return@launch

            createStudentProfile(uid, state.nim, state.nama, state.programStudi, state.email)
        }
    }

    private fun validateInputs(email: String, pass: String, nim: String, nama: String): String? {
        val emailValidation = EmailValidator.validate(email)
        if (emailValidation is Result.Error) return emailValidation.cause.message
        val passwordValidation = PasswordValidator.validate(pass)
        if (passwordValidation is Result.Error) return passwordValidation.cause.message
        if (nim.isBlank()) return "NIM tidak boleh kosong"
        if (nama.isBlank()) return "Nama tidak boleh kosong"
        return null
    }

    private suspend fun checkEmailAndNimUniqueness(email: String, nim: String): String? {
        val emailSearchResult = userRepository.searchMahasiswa(email)
        if (emailSearchResult !is Result.Success) return (emailSearchResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan"
        val emailMatches = emailSearchResult.value
        if (emailMatches.any { it.email.equals(email, ignoreCase = true) }) {
            return "Email sudah digunakan"
        }

        val nimSearchResult = userRepository.searchMahasiswa(nim)
        if (nimSearchResult !is Result.Success) return (nimSearchResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan"
        val nimMatches = nimSearchResult.value
        if (nimMatches.any { it.nim == nim }) {
            return "NIM sudah digunakan"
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

    private suspend fun createStudentProfile(uid: String, nim: String, nama: String, prodi: String, email: String) {
        val mahasiswa = Mahasiswa(id = uid, nim = nim, nama = nama, programStudi = prodi, email = email)
        val result = userRepository.createMahasiswa(mahasiswa)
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
