package com.aplikasikp.domain.repository

import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<User?>
    suspend fun signIn(email: String, password: String): Result<User>
    suspend fun signOut(): Result<Unit>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit>
    suspend fun adminCreateUser(email: String, password: String): Result<String>
    suspend fun saveFcmToken(uid: String, token: String): Result<Unit>
    suspend fun deleteFcmToken(uid: String): Result<Unit>
    fun getCurrentUserId(): String?
}