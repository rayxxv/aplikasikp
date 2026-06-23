package com.aplikasikp.backend.handler

import com.google.cloud.firestore.DocumentChange
import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.ListenerRegistration
import com.aplikasikp.backend.createInAppNotification
import com.aplikasikp.backend.sendPushNotification
import com.aplikasikp.backend.getFcmToken
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

private val log = LoggerFactory.getLogger("com.aplikasikp.backend.handler.MahasiswaNotificationHandler")

fun setupPermohonanStatusListener(db: Firestore): ListenerRegistration {
    val permohonanStatusCache = ConcurrentHashMap<String, String>()

    return db.collection("permohonan_kp").addSnapshotListener { snapshot, error ->
        if (error != null) {
            log.error("Gagal membaca data permohonan_kp (listener mahasiswa)", error)
            return@addSnapshotListener
        }
        if (snapshot == null) return@addSnapshotListener

        for (change in snapshot.documentChanges) {
            val doc = change.document
            val permohonanId = doc.id
            val status = doc.getString("status") ?: ""
            val mahasiswaId = doc.getString("mahasiswaId") ?: ""

            when (change.type) {
                DocumentChange.Type.ADDED -> {
                    permohonanStatusCache[permohonanId] = status
                }
                DocumentChange.Type.MODIFIED -> {
                    val statusBefore = permohonanStatusCache[permohonanId]
                    if (statusBefore != status) {
                        permohonanStatusCache[permohonanId] = status
                        log.info("Status permohonan $permohonanId berubah: $statusBefore -> $status")

                        Thread {
                            handleMahasiswaStatusUpdate(
                                db = db,
                                permohonanId = permohonanId,
                                mahasiswaId = mahasiswaId,
                                statusAfter = status,
                                catatanRevisi = doc.getString("catatanRevisi")
                            )

                            if (status == "SAH") {
                                handleKoordinatorPlottingNotification(db, permohonanId, mahasiswaId)
                            }
                        }.start()
                    }
                }
                DocumentChange.Type.REMOVED -> {
                    permohonanStatusCache.remove(permohonanId)
                }
            }
        }
    }
}

fun setupBerkasStatusListener(db: Firestore): ListenerRegistration {
    val berkasStatusCache = ConcurrentHashMap<String, String>()

    return db.collectionGroup("berkas").addSnapshotListener { snapshot, error ->
        if (error != null) {
            log.error("Gagal membaca grup berkas", error)
            return@addSnapshotListener
        }
        if (snapshot == null) return@addSnapshotListener

        for (change in snapshot.documentChanges) {
            val doc = change.document
            val berkasId = doc.id
            val permohonanId = doc.reference.parent.parent?.id ?: continue
            val statusVerifikasi = doc.getString("statusVerifikasi") ?: ""
            val cacheKey = "$permohonanId/$berkasId"

            when (change.type) {
                DocumentChange.Type.ADDED -> {
                    berkasStatusCache[cacheKey] = statusVerifikasi
                }
                DocumentChange.Type.MODIFIED -> {
                    val statusBefore = berkasStatusCache[cacheKey]
                    if (statusBefore != statusVerifikasi) {
                        berkasStatusCache[cacheKey] = statusVerifikasi
                        log.info("Status berkas $berkasId pada permohonan $permohonanId berubah: $statusBefore -> $statusVerifikasi")
                        Thread {
                            handleBerkasStatusUpdate(
                                db = db,
                                permohonanId = permohonanId,
                                berkasId = berkasId,
                                statusAfter = statusVerifikasi,
                                ownerId = doc.getString("ownerId") ?: "",
                                kategori = doc.getString("kategori") ?: "",
                                catatanRevisi = doc.getString("catatanRevisi")
                            )
                        }.start()
                    }
                }
                DocumentChange.Type.REMOVED -> {
                    berkasStatusCache.remove(cacheKey)
                }
            }
        }
    }
}

private fun handleBerkasStatusUpdate(
    db: Firestore,
    permohonanId: String,
    berkasId: String,
    statusAfter: String,
    ownerId: String,
    kategori: String,
    catatanRevisi: String?
) {
    try {
        val permDoc = db.collection("permohonan_kp").document(permohonanId).get().get()
        val statusUtama = permDoc.getString("status")
        if (statusUtama == "REVISI" || statusUtama == "DITOLAK" || statusUtama == "TIDAK_DISETUJUI") {
            return
        }

        val namaBerkas = when (kategori) {
            "FORM_PENDAFTARAN_KP" -> "Form Pendaftaran KP"
            "TRANSKRIP_NILAI" -> "Transkrip Nilai"
            "SURAT_PERSETUJUAN_MITRA" -> "Surat Persetujuan Mitra"
            else -> "Berkas"
        }

        val tokenHpMahasiswa = getFcmToken(db, ownerId)

        if (statusAfter == "REVISI") {
            val judul = "Revisi Berkas $namaBerkas"
            val pesan = "Berkas $namaBerkas Anda perlu direvisi: ${catatanRevisi ?: ""}"
            val deepLink = "kpapp://detail-pengajuan/$permohonanId/$berkasId"

            createInAppNotification(db, ownerId, "BERKAS_REVISI", judul, pesan, deepLink, berkasId)
            if (tokenHpMahasiswa != null) {
                sendPushNotification(tokenHpMahasiswa, judul, pesan, deepLink, db, ownerId)
            }
        } else if (statusAfter == "DITOLAK") {
            val judul = "Berkas $namaBerkas Ditolak"
            val pesan = "Berkas $namaBerkas Anda ditolak: ${catatanRevisi ?: ""}"
            val deepLink = "kpapp://detail-pengajuan/$permohonanId/$berkasId"

            createInAppNotification(db, ownerId, "BERKAS_DITOLAK", judul, pesan, deepLink, berkasId)
            if (tokenHpMahasiswa != null) {
                sendPushNotification(tokenHpMahasiswa, judul, pesan, deepLink, db, ownerId)
            }
        }
    } catch (e: Exception) {
        log.error("Gagal memproses notifikasi status berkas ke Mahasiswa", e)
    }
}

private fun handleMahasiswaStatusUpdate(
    db: Firestore,
    permohonanId: String,
    mahasiswaId: String,
    statusAfter: String,
    catatanRevisi: String?
) {
    try {
        val tokenHpMahasiswa = getFcmToken(db, mahasiswaId)
        val deepLink = "kpapp://detail-pengajuan/$permohonanId"

        when (statusAfter) {
            "SAH" -> {
                val judul = "Permohonan KP Disahkan"
                val pesan = "Selamat! Verifikasi data dan berkas KP Anda telah disetujui dan menunggu penetapan Dosen Pembimbing."
                createInAppNotification(db, mahasiswaId, "PERMOHONAN_SAH", judul, pesan, deepLink, permohonanId)
                if (tokenHpMahasiswa != null) {
                    sendPushNotification(tokenHpMahasiswa, judul, pesan, deepLink, db, mahasiswaId)
                }
            }
            "DIPLOTTING" -> {
                val judul = "Dosen Pembimbing Telah Ditetapkan"
                val pesan = "Dosen Pembimbing untuk KP Anda telah ditetapkan. Silakan cek detail pengajuan."
                val customDeepLink = "kpapp://detail-riwayat-mahasiswa/$permohonanId"
                createInAppNotification(db, mahasiswaId, "PLOTTING_SELESAI", judul, pesan, customDeepLink, permohonanId)
                if (tokenHpMahasiswa != null) {
                    sendPushNotification(tokenHpMahasiswa, judul, pesan, customDeepLink, db, mahasiswaId)
                }
            }
            "REVISI" -> {
                val judul = "Verifikasi Berkas Pengajuan KP"
                val pesan = "Verifikasi berkas pengajuan KP Anda direvisi: ${catatanRevisi ?: ""}"
                createInAppNotification(db, mahasiswaId, "PERMOHONAN_REVISI", judul, pesan, deepLink, permohonanId)
                if (tokenHpMahasiswa != null) {
                    sendPushNotification(tokenHpMahasiswa, judul, pesan, deepLink, db, mahasiswaId)
                }
            }
            "DITOLAK" -> {
                val judul = "Verifikasi Berkas Pengajuan KP Ditolak"
                val pesan = "Verifikasi berkas pengajuan KP Anda ditolak: ${catatanRevisi ?: ""}"
                createInAppNotification(db, mahasiswaId, "PERMOHONAN_DITOLAK", judul, pesan, deepLink, permohonanId)
                if (tokenHpMahasiswa != null) {
                    sendPushNotification(tokenHpMahasiswa, judul, pesan, deepLink, db, mahasiswaId)
                }
            }
            "TIDAK_DISETUJUI" -> {
                val judul = "Pengajuan KP Tidak Disetujui"
                val pesan = "Pengajuan KP Anda tidak disetujui oleh Koordinator: ${catatanRevisi ?: ""}"
                createInAppNotification(db, mahasiswaId, "PERMOHONAN_TIDAK_DISETUJUI", judul, pesan, deepLink, permohonanId)
                if (tokenHpMahasiswa != null) {
                    sendPushNotification(tokenHpMahasiswa, judul, pesan, deepLink, db, mahasiswaId)
                }
            }
            else -> {
                log.info("Status '$statusAfter' tidak memerlukan notifikasi untuk mahasiswa $mahasiswaId")
            }
        }
    } catch (e: Exception) {
        log.error("Gagal memproses status permohonan mahasiswa", e)
    }
}
