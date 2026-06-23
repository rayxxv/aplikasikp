package com.aplikasikp.data.firebase

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.aplikasikp.data.firebase.dto.UserDto
import com.aplikasikp.data.firebase.dto.toDomain
import com.aplikasikp.domain.AppError
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.User
import com.aplikasikp.domain.repository.AuthRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepositoryImpl (
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val context: android.content.Context
) : AuthRepository {

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private var userListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null

    private fun listenToUserDocument(uid: String) {
        userListenerRegistration?.remove()
        userListenerRegistration = firestore.collection(COLLECTION_USERS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("FirebaseAuthRepo", "Error listening to user document", error)
                    return@addSnapshotListener
                }
                val dto = snapshot?.toObject(UserDto::class.java)
                if (dto != null) {
                    _currentUser.value = dto.toDomain()
                }
            }
    }

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser
            if (firebaseUser != null) {
                listenToUserDocument(firebaseUser.uid)
            } else {
                userListenerRegistration?.remove()
                userListenerRegistration = null
                _currentUser.value = null
            }
        }
    }

    override suspend fun signIn(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid
                ?: return Result.Error(AppError.Auth.InvalidCredentials())

            val snapshot = firestore.collection(COLLECTION_USERS).document(uid).get().await()
            val dto = snapshot.toObject(UserDto::class.java)
                ?: return Result.Error(AppError.NotFound("Profil pengguna tidak ditemukan"))

            val user = dto.toDomain()
                ?: return Result.Error(AppError.NotFound("Role pengguna tidak dikenali"))

            _currentUser.value = user
            Result.Success(user)
        } catch (e: FirebaseAuthException) {
            Result.Error(AppError.Auth.InvalidCredentials())
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid

            // Clean up FCM token BEFORE signing out so Firestore access is still valid
            if (uid != null) {
                runCatching { FirebaseMessaging.getInstance().deleteToken().await() }
                runCatching {
                    firestore.collection(COLLECTION_USERS)
                        .document(uid)
                        .update(FIELD_FCM_TOKEN, FieldValue.delete())
                        .await()
                }
            }

            auth.signOut()
            _currentUser.value = null

            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.Success(Unit)
        } catch (e: FirebaseAuthException) {
            Result.Error(AppError.NotFound("Email tidak ditemukan"))
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        return try {
            val firebaseUser = auth.currentUser
                ?: return Result.Error(AppError.Auth.Unauthenticated())

            val email = firebaseUser.email
                ?: return Result.Error(AppError.Auth.Unauthenticated())

            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            firebaseUser.reauthenticate(credential).await()
            firebaseUser.updatePassword(newPassword).await()
            Result.Success(Unit)
        } catch (e: FirebaseAuthException) {
            Result.Error(AppError.Auth.InvalidCredentials())
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun adminCreateUser(email: String, password: String): Result<String> {
        return try {
            val options = com.google.firebase.FirebaseApp.getInstance().options
            val secondaryAppName = "SecondaryApp_${System.currentTimeMillis()}"
            val secondaryApp = com.google.firebase.FirebaseApp.initializeApp(context, options, secondaryAppName)
            val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)

            val authResult = secondaryAuth.createUserWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid
                ?: run {
                    secondaryApp.delete()
                    return Result.Error(AppError.Unknown(message = "UID tidak tersedia setelah pembuatan akun"))
                }

            secondaryApp.delete()
            Result.Success(uid)
        } catch (e: FirebaseAuthException) {
            Result.Error(AppError.Unknown(e, e.message ?: "Akun tidak dapat dibuat"))
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun saveFcmToken(uid: String, token: String): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(uid)
                .update(FIELD_FCM_TOKEN, token)
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override suspend fun deleteFcmToken(uid: String): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(uid)
                .update(FIELD_FCM_TOKEN, FieldValue.delete())
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(AppError.Unknown(e))
        }
    }

    override fun getCurrentUserId(): String? = auth.currentUser?.uid

    private companion object {
        const val COLLECTION_USERS = "users"
        const val FIELD_FCM_TOKEN = "fcmToken"
    }
}