package com.aplikasikp.data.fake

import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.User
import com.aplikasikp.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class InMemoryAuthRepository(
    private val userRepository: InMemoryUserRepository,
    private val context: android.content.Context
) : AuthRepository {

    private val sharedPrefs by lazy {
        context.getSharedPreferences("fake_auth_prefs", android.content.Context.MODE_PRIVATE)
    }

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _currentUid = MutableStateFlow<String?>(null)

    init {
        val savedUid = sharedPrefs.getString("logged_in_uid", null)
        if (savedUid != null) {
            _currentUid.value = savedUid

            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                val userResult = userRepository.getUserById(savedUid)
                if (userResult is Result.Success) {
                    _currentUser.value = userResult.value
                }
            }
        }
    }


    private val passwordMap = mutableMapOf<String, String>()
    private val emailToUidMap = mutableMapOf<String, String>()
    private val fcmTokenMap = mutableMapOf<String, String>()

    override suspend fun signIn(email: String, password: String): Result<User> {
        val normalizedEmail = email.lowercase()
        val uid = emailToUidMap[normalizedEmail]
            ?: return Result.Error(AppError.Auth.InvalidCredentials())

        val storedPassword = passwordMap[normalizedEmail]
        if (storedPassword != password) {
            return Result.Error(AppError.Auth.InvalidCredentials())
        }

        val userResult = userRepository.getUserById(uid)
        if (userResult !is Result.Success) {
            return Result.Error(AppError.Auth.InvalidCredentials())
        }

        val user = userResult.value

        _currentUid.value = uid
        _currentUser.value = user
        sharedPrefs.edit().putString("logged_in_uid", uid).apply()
        return Result.Success(user)
    }

    override suspend fun signOut(): Result<Unit> {
        val uid = _currentUid.value
        if (uid != null) {
            fcmTokenMap.remove(uid)
        }
        _currentUid.value = null
        _currentUser.value = null
        sharedPrefs.edit().remove("logged_in_uid").apply()
        return Result.Success(Unit)
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {

        return Result.Success(Unit)
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        val uid = _currentUid.value
            ?: return Result.Error(AppError.Auth.Unauthenticated())

        val user = _currentUser.value
            ?: return Result.Error(AppError.Auth.Unauthenticated())

        val normalizedEmail = user.email.lowercase()
        val storedPassword = passwordMap[normalizedEmail]
        if (storedPassword != currentPassword) {
            return Result.Error(AppError.Auth.InvalidCredentials("Kata sandi lama salah"))
        }

        passwordMap[normalizedEmail] = newPassword
        return Result.Success(Unit)
    }

    override suspend fun adminCreateUser(email: String, password: String): Result<String> {
        val normalizedEmail = email.lowercase()
        if (emailToUidMap.containsKey(normalizedEmail)) {
            return Result.Error(AppError.Validation("Email '$email' sudah terdaftar"))
        }
        val uid = UUID.randomUUID().toString()
        emailToUidMap[normalizedEmail] = uid
        passwordMap[normalizedEmail] = password
        return Result.Success(uid)
    }

    override suspend fun saveFcmToken(uid: String, token: String): Result<Unit> {
        fcmTokenMap[uid] = token
        return Result.Success(Unit)
    }

    override suspend fun deleteFcmToken(uid: String): Result<Unit> {
        fcmTokenMap.remove(uid)
        return Result.Success(Unit)
    }

    override fun getCurrentUserId(): String? = _currentUid.value


    internal fun insertCredential(uid: String, email: String, password: String) {
        val normalizedEmail = email.lowercase()
        emailToUidMap[normalizedEmail] = uid
        passwordMap[normalizedEmail] = password
    }
}