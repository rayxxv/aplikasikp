package com.aplikasikp.ui.admin.edit_dosen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.repository.DosenRepository
import com.aplikasikp.domain.validator.EmailValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditDosenUiState(
    val nip: String = "",
    val nama: String = "",
    val programStudi: String = "",
    val email: String = "",
    val isKoordinator: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val successMessage: String? = null,
)

class EditDosenViewModel (
    private val userRepository: UserRepository,
    private val dosenRepository: DosenRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditDosenUiState())
    val uiState: StateFlow<EditDosenUiState> = _uiState.asStateFlow()

    private var currentUid: String = ""

    fun loadDosen(uid: String) {
        currentUid = uid
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = userRepository.getUserById(uid)) {
                is Result.Success -> {
                    val dosen = result.value as? Dosen
                    if (dosen != null) {
                        _uiState.update {
                            it.copy(
                                nip = dosen.nip,
                                nama = dosen.nama,
                                programStudi = dosen.programStudi,
                                email = dosen.email,
                                isKoordinator = dosen.isKoordinator,
                                isLoading = false,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Akun Dosen tidak ditemukan",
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

    fun onIsKoordinatorChange(value: Boolean) {
        _uiState.update { it.copy(isKoordinator = value, successMessage = null) }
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

            val existing = fetchExistingDosen(currentUid) ?: return@launch

            updateProfile(existing.copy(
                nama = state.nama.trim(),
                email = state.email.trim(),
                programStudi = state.programStudi.trim(),
                isKoordinator = state.isKoordinator
            ))
        }
    }

    private fun validateInputs(nama: String, email: String): String? {
        if (nama.isBlank()) return "Nama tidak boleh kosong"
        val emailValidation = EmailValidator.validate(email)
        if (emailValidation is Result.Error) return emailValidation.cause.message
        return null
    }

    private suspend fun fetchExistingDosen(uid: String): Dosen? {
        val getUserResult = userRepository.getUserById(uid)
        if (getUserResult !is Result.Success) {
            _uiState.update { it.copy(isLoading = false, errorMessage = (getUserResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan") }
            return null
        }
        val existingDosen = getUserResult.value as? Dosen
        if (existingDosen == null) {
            _uiState.update { it.copy(isLoading = false, errorMessage = "Akun Dosen tidak ditemukan") }
            return null
        }
        return existingDosen
    }

    private suspend fun updateProfile(dosen: Dosen) {
        val result = userRepository.updateDosen(dosen)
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
            val membimbingResult = dosenRepository.isDosenSedangMembimbing(currentUid)
            if (membimbingResult !is Result.Success) {
                _uiState.update { it.copy(isLoading = false, errorMessage = (membimbingResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan") }
                return@launch
            }

            val isMembimbing = membimbingResult.value
            if (isMembimbing) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Dosen masih aktif membimbing KP dan tidak dapat dihapus") }
                return@launch
            }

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
