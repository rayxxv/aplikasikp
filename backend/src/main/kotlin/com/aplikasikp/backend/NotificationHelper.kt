package com.aplikasikp.backend

import com.google.cloud.firestore.FieldValue
import com.google.cloud.firestore.Firestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingException
import com.google.firebase.messaging.Message
import com.google.firebase.messaging.MessagingErrorCode
import com.google.firebase.messaging.Notification
import com.google.firebase.messaging.AndroidConfig
import com.google.firebase.messaging.AndroidNotification
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("com.aplikasikp.backend.NotificationHelper")

fun createInAppNotification(
    db: Firestore,
    penerimaUserId: String,
    tipe: String,
    judul: String,
    pesan: String,
    deepLinkUrl: String?,
    referenceId: String?
) {
    try {
        val dataNotif = mapOf(
            "penerimaUserId" to penerimaUserId,
            "tipe" to tipe,
            "judul" to judul,
            "pesan" to pesan,
            "isRead" to false,
            "createdAt" to System.currentTimeMillis(),
            "deepLinkUrl" to deepLinkUrl,
            "referenceId" to referenceId
        )
        db.collection("notifikasi").add(dataNotif).get()
    } catch (e: Exception) {
        log.error("Gagal membuat notifikasi in-app untuk user: $penerimaUserId", e)
    }
}

fun sendPushNotification(
    token: String,
    title: String,
    body: String,
    deepLinkUrl: String?,
    db: Firestore? = null,
    userId: String? = null
) {
    try {
        val messageBuilder = Message.builder()
            .setToken(token)
            .setNotification(
                Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build()
            )
            .setAndroidConfig(
                AndroidConfig.builder()
                    .setPriority(AndroidConfig.Priority.HIGH)
                    .setNotification(
                        AndroidNotification.builder()
                            .setChannelId("kp_notifications")
                            .build()
                    )
                    .build()
            )

        if (deepLinkUrl != null) {
            messageBuilder.putData("deepLinkUrl", deepLinkUrl)
        }

        FirebaseMessaging.getInstance().send(messageBuilder.build())
        log.info("Notifikasi push FCM sukses dikirim ke token: ${token.take(10)}...")
    } catch (e: FirebaseMessagingException) {
        log.warn("Gagal mengirim notifikasi FCM", e)
        val errorCode = e.messagingErrorCode
        if (errorCode == MessagingErrorCode.UNREGISTERED || errorCode == MessagingErrorCode.INVALID_ARGUMENT) {
            log.warn("Token FCM tidak valid (${errorCode}), menghapus token stale untuk user: $userId")
            if (db != null && userId != null) {
                removeStaleFcmToken(db, userId)
            }
        }
    } catch (e: Exception) {
        log.warn("Gagal mengirim notifikasi FCM", e)
    }
}

fun getFcmToken(db: Firestore, userId: String): String? {
    return try {
        val doc = db.collection("users").document(userId).get().get()
        doc.getString("fcmToken")
    } catch (e: Exception) {
        log.error("Gagal mengambil FCM Token untuk user: $userId", e)
        null
    }
}

fun removeStaleFcmToken(db: Firestore, userId: String) {
    try {
        db.collection("users").document(userId).update("fcmToken", FieldValue.delete()).get()
        log.info("Token FCM stale berhasil dihapus untuk user: $userId")
    } catch (e: Exception) {
        log.error("Gagal menghapus token FCM stale untuk user: $userId", e)
    }
}
