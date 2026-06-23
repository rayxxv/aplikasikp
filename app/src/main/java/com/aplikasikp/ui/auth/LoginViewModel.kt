package com.aplikasikp.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.validator.EmailValidator
import com.aplikasikp.domain.model.RoleDestination
import com.aplikasikp.domain.model.RoleRouter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val loginSuccess: RoleDestination? = null,
) {
    val isLoginEnabled: Boolean
        get() = email.isNotBlank() && password.isNotBlank() && !isLoading
}

class LoginViewModel (
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()


    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, errorMessage = null) }
    }

    fun onLoginClick() {
        val currentState = _uiState.value
        if (!_uiState.value.isLoginEnabled) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val emailValidation = validateEmailInput(currentState.email)
            if (emailValidation != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = emailValidation) }
                return@launch
            }

            val user = signInFirebase(currentState.email, currentState.password) ?: return@launch


            val destination = RoleRouter.route(user)
            if (destination is RoleDestination.AccessDenied) {
                authRepository.signOut()
                _uiState.update { it.copy(isLoading = false, loginSuccess = destination) }
                return@launch
            }

            saveTokenAndSuccess(user.id, destination)
        }
    }

    private fun validateEmailInput(email: String): String? {
        val validation = EmailValidator.validate(email)
        if (validation is Result.Error) {
            return validation.cause.message
        }
        return null
    }

    private suspend fun signInFirebase(email: String, pass: String): com.aplikasikp.domain.model.User? {
        val signInResult = authRepository.signIn(email, pass)
        if (signInResult !is Result.Success) {
            _uiState.update { it.copy(isLoading = false, errorMessage = (signInResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan") }
            return null
        }
        val partialUser = signInResult.value
        val userResult = userRepository.getUserById(partialUser.id)
        if (userResult !is Result.Success) {
            _uiState.update { it.copy(isLoading = false, errorMessage = (userResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan") }
            return null
        }
        return userResult.value
    }

    private suspend fun saveTokenAndSuccess(uid: String, destination: RoleDestination) {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            authRepository.saveFcmToken(uid, token)
        } catch (e: Throwable) {
        }
        _uiState.update { it.copy(isLoading = false, loginSuccess = destination) }
    }

    fun onLoginNavigated() {
        _uiState.update { it.copy(loginSuccess = null) }
    }
}

