package com.aplikasikp.backend.handler

import com.google.cloud.firestore.DocumentChange
import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.ListenerRegistration
import com.aplikasikp.backend.createInAppNotification
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("com.aplikasikp.backend.handler.TendikNotificationHandler")

fun setupNewPermohonanListener(db: Firestore): ListenerRegistration {
    val serverStartTime = System.currentTimeMillis()

    return db.collection("permohonan_kp").addSnapshotListener { snapshot, error ->
        if (error != null) {
            log.error("Gagal membaca data permohonan_kp (listener tendik)", error)
            return@addSnapshotListener
        }
        if (snapshot == null) return@addSnapshotListener

        for (change in snapshot.documentChanges) {
            if (change.type != DocumentChange.Type.ADDED) continue

            val doc = change.document
            val mahasiswaId = doc.getString("mahasiswaId") ?: ""
            val createdAt = doc.getLong("createdAt") ?: 0L

            if (createdAt > serverStartTime - 30_000) {
                log.info("Mendeteksi Pendaftaran KP Baru dari Mahasiswa ID: $mahasiswaId")
                Thread { handleNewPermohonanNotification(db, doc.id, mahasiswaId) }.start()
            }
        }
    }
}

private fun handleNewPermohonanNotification(
    db: Firestore,
    permohonanId: String,
    mahasiswaId: String
) {
    try {
        val mhsDoc = db.collection("users").document(mahasiswaId).get().get()
        val namaMhs = mhsDoc.getString("nama") ?: "Mahasiswa"

        val listTendik = db.collection("users").whereEqualTo("role", "TENDIK").get().get()
        val judul = "Permohonan KP Baru"
        val pesan = "Permohonan KP dari $namaMhs telah masuk ke Antrean Verifikasi."
        val deepLink = "kpapp://detail-verifikasi/$permohonanId"

        for (doc in listTendik.documents) {
            createInAppNotification(
                db = db,
                penerimaUserId = doc.id,
                tipe = "PERMOHONAN_BARU",
                judul = judul,
                pesan = pesan,
                deepLinkUrl = deepLink,
                referenceId = permohonanId
            )
        }
        log.info("Notifikasi pengajuan baru berhasil dibuat untuk semua akun Tendik.")
    } catch (e: Exception) {
        log.error("Gagal memproses notifikasi pendaftaran baru untuk Tendik", e)
    }
}
