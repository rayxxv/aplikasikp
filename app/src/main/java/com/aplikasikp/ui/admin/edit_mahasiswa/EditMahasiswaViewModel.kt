package com.aplikasikp.ui.admin.edit_mahasiswa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.validator.EmailValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditMahasiswaUiState(
    val nim: String = "",
    val nama: String = "",
    val programStudi: String = "",
    val email: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val bolehDaftarKembali: Boolean = false,
    val successMessage: String? = null,
)

class EditMahasiswaViewModel (
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditMahasiswaUiState())
    val uiState: StateFlow<EditMahasiswaUiState> = _uiState.asStateFlow()

    private var currentUid: String = ""

    fun loadMahasiswa(uid: String) {
        currentUid = uid
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = userRepository.getUserById(uid)) {
                is Result.Success -> {
                    val mahasiswa = result.value as? Mahasiswa
                    if (mahasiswa != null) {
                        _uiState.update {
                            it.copy(
                                nim = mahasiswa.nim,
                                nama = mahasiswa.nama,
                                programStudi = mahasiswa.programStudi,
                                email = mahasiswa.email,
                                bolehDaftarKembali = mahasiswa.bolehDaftarKembali,
                                isLoading = false,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Akun Mahasiswa tidak ditemukan",
                            )
                        }
                    }
                }
                is Result.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.cause.message)
                    }
                }
                else -> Unit
            }
        }
    }

    fun onNamaChange(value: String) {
        _uiState.update { it.copy(nama = value, errorMessage = null, successMessage = null) }
    }

    fun onProgramStudiChange(value: String) {
        _uiState.update { it.copy(programStudi = value, errorMessage = null, successMessage = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null, successMessage = null) }
    }

    fun onBolehDaftarKembaliChange(value: Boolean) {
        _uiState.update { it.copy(bolehDaftarKembali = value, successMessage = null) }
    }

    fun onSimpanClick() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val validationError = validateInputs(state.nama, state.email)
            if (validationError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = validationError) }
                return@launch
            }

            val existing = fetchExistingMahasiswa(currentUid) ?: return@launch

            updateProfile(existing.copy(
                nama = state.nama.trim(),
                email = state.email.trim(),
                programStudi = state.programStudi.trim(),
                bolehDaftarKembali = state.bolehDaftarKembali
            ))
        }
    }

    private fun validateInputs(nama: String, email: String): String? {
        if (nama.isBlank()) return "Nama tidak boleh kosong"
        val emailValidation = EmailValidator.validate(email)
        if (emailValidation is Result.Error) return emailValidation.cause.message
        return null
    }

    private suspend fun fetchExistingMahasiswa(uid: String): Mahasiswa? {
        val getUserResult = userRepository.getUserById(uid)
        if (getUserResult !is Result.Success) {
            _uiState.update { it.copy(isLoading = false, errorMessage = (getUserResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan") }
            return null
        }
        val existingMahasiswa = getUserResult.value as? Mahasiswa
        if (existingMahasiswa == null) {
            _uiState.update { it.copy(isLoading = false, errorMessage = "Akun Mahasiswa tidak ditemukan") }
            return null
        }
        return existingMahasiswa
    }

    private suspend fun updateProfile(mahasiswa: Mahasiswa) {
        val result = userRepository.updateMahasiswa(mahasiswa)
        when (result) {
            is Result.Success -> _uiState.update { it.copy(isLoading = false, isSuccess = true) }
            is Result.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = result.cause.message) }
            else -> Unit
        }
    }

    fun onResetPasswordClick() {
        val email = _uiState.value.email
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }

            val emailError = validateEmail(email)
            if (emailError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = emailError) }
                return@launch
            }

            performResetPassword(currentUid)
        }
    }

    private fun validateEmail(email: String): String? {
        val emailValidation = EmailValidator.validate(email)
        if (emailValidation is Result.Error) return emailValidation.cause.message
        return null
    }

    private suspend fun performResetPassword(uid: String) {
        val result = userRepository.resetPasswordToDefault(uid)
        when (result) {
            is Result.Success -> {
                _uiState.update { it.copy(isLoading = false, successMessage = "Kata sandi berhasil direset ke '12345678'") }
            }
            is Result.Error -> {
                _uiState.update { it.copy(isLoading = false, errorMessage = result.cause.message) }
            }
            else -> Unit
        }
    }


    fun onHapusClick() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = userRepository.deleteUser(currentUid)) {
                is Result.Success -> {
                    _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                }
                is Result.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.cause.message)
                    }
                }
                else -> Unit
            }
        }
    }
}
