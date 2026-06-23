package com.aplikasikp.backend.handler

import com.google.cloud.firestore.Firestore
import com.aplikasikp.backend.createInAppNotification
import org.slf4j.LoggerFactory

private val log = LoggerFactory.getLogger("com.aplikasikp.backend.handler.KoordinatorNotificationHandler")


fun handleKoordinatorPlottingNotification(
    db: Firestore,
    permohonanId: String,
    mahasiswaId: String
) {
    try {
        val mhsDoc = db.collection("users").document(mahasiswaId).get().get()
        val namaMhs = mhsDoc.getString("nama") ?: "Mahasiswa"

        val listKoordinator = db.collection("users").whereEqualTo("role", "KOORDINATOR").get().get()
        val judul = "Permohonan KP Baru Siap Diplotting"
        val pesan = "Terdapat permohonan KP baru dari $namaMhs yang telah disahkan dan siap untuk penetapan Dosen Pembimbing."
        val deepLink = "kpapp://detail-plotting/$permohonanId"


        for (doc in listKoordinator.documents) {
            createInAppNotification(
                db = db,
                penerimaUserId = doc.id,
                tipe = "PERMOHONAN_SAH",
                judul = judul,
                pesan = pesan,
                deepLinkUrl = deepLink,
                referenceId = permohonanId
            )
        }
        log.info("Notifikasi plotting berhasil dikirim ke semua akun Koordinator.")
    } catch (e: Exception) {
        log.error("Gagal mengirim notifikasi plotting ke Koordinator", e)
    }
}
