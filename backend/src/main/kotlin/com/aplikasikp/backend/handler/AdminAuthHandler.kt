package com.aplikasikp.backend.handler

import com.google.cloud.firestore.DocumentChange
import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.FieldValue
import com.google.cloud.firestore.ListenerRegistration
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserRecord
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

private val log = LoggerFactory.getLogger("com.aplikasikp.backend.handler.AdminAuthHandler")

fun setupUsersListener(db: Firestore): ListenerRegistration {
    val tempPasswordCache = ConcurrentHashMap<String, String>()

    return db.collection("users").addSnapshotListener { snapshot, error ->

        if (error != null) {
            log.error("Gagal membaca data users", error)
            return@addSnapshotListener
        }
        if (snapshot == null) return@addSnapshotListener

        for (change in snapshot.documentChanges) {
            val userId = change.document.id
            val tempPassword = change.document.getString("tempPassword")

            when (change.type) {

                DocumentChange.Type.ADDED -> {
                    if (tempPassword != null) {
                        tempPasswordCache[userId] = tempPassword
                    }
                }

                DocumentChange.Type.MODIFIED -> {
                    if (tempPassword == null) continue  // skip user ini saja, jangan keluar dari seluruh listener

                    val previousPassword = tempPasswordCache[userId]
                    val isPasswordChanged = previousPassword != tempPassword

                    if (isPasswordChanged) {
                        tempPasswordCache[userId] = tempPassword
                        log.info("Mendengar request ganti password untuk user UID: $userId")
                        Thread { handlePasswordReset(db, userId, tempPassword) }.start()
                    }
                }

                DocumentChange.Type.REMOVED -> {
                    tempPasswordCache.remove(userId)
                    log.info("Profil user $userId dihapus dari database. Menghapus akun dari Firebase Auth...")
                    Thread { handleUserDelete(userId) }.start()
                }
            }
        }
    }
}

private fun handlePasswordReset(
    db: Firestore,
    userId: String,
    tempPassword: String
) {
    try {
        val request = UserRecord.UpdateRequest(userId).setPassword(tempPassword)
        FirebaseAuth.getInstance().updateUser(request)
        log.info("Sandi berhasil disinkronkan ke Firebase Auth untuk UID: $userId")

        db.collection("users").document(userId).update(mapOf("tempPassword" to FieldValue.delete())).get()
    } catch (e: Exception) {
        log.error("Gagal menyelaraskan password baru untuk UID: $userId", e)

        db.collection("users").document(userId).update(mapOf("tempPassword" to FieldValue.delete())).get()
    }
}

private fun handleUserDelete(
    userId: String
) {
    try {
        FirebaseAuth.getInstance().deleteUser(userId)
        log.info("User $userId sukses dihapus dari database Firebase Auth.")
    } catch (e: Exception) {
        val message = e.message ?: ""

        if (message.contains("USER_NOT_FOUND", ignoreCase = true) || message.contains("user-not-found", ignoreCase = true)) {
            log.info("User $userId memang sudah terhapus di Firebase Auth.")
        } else {
            log.error("Gagal menghapus user dari Firebase Auth", e)
        }
    }
}
