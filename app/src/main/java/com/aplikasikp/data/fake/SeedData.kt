package com.aplikasikp.data.fake

import com.aplikasikp.domain.model.Admin
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PeriodeKP
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.PlottingDosbing
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.model.Tendik
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

object SeedData {

    private val BASE_INSTANT = Instant.parse("2026-01-01T00:00:00Z")


    val admin = Admin(
        id = "admin-001",
        email = "admin@gmail.com",
        nama = "Admin Sistem"
    )


    val tendik1 = Tendik(
        id = "tendik-001",
        nip = "T001",
        nama = "Budi Santoso",
        email = "budi@kp.ac.id"
    )


    val koordinator = Dosen(
        id = "dosen-001",
        nip = "D001",
        nama = "Prof. Ahmad Koordinator",
        programStudi = "Teknik Informatika",
        email = "koordinator@kp.ac.id",
        isKoordinator = true
    )

    val dosen1 = Dosen(
        id = "dosen-002",
        nip = "D002",
        nama = "Dr. Budi Dosen",
        programStudi = "Teknik Informatika",
        email = "dosen1@kp.ac.id"
    )


    val mahasiswa1 = Mahasiswa(
        id = "mhs-001",
        nim = "2021001",
        nama = "Andi Mahasiswa",
        programStudi = "Teknik Informatika",
        email = "andi@student.ac.id"
    )

    val mahasiswa2 = Mahasiswa(
        id = "mhs-002",
        nim = "2021002",
        nama = "Budi Mahasiswa",
        programStudi = "Teknik Informatika",
        email = "budi@student.ac.id"
    )

    val mahasiswa3 = Mahasiswa(
        id = "mhs-003",
        nim = "2021003",
        nama = "Citra Mahasiswa",
        programStudi = "Sistem Informasi",
        email = "citra@student.ac.id"
    )

    val allUsers = listOf(admin, tendik1, koordinator, dosen1, mahasiswa1, mahasiswa2, mahasiswa3)


    val passwords = mapOf(
        "admin-001" to "12345678",
        "tendik-001" to "tendik123",
        "dosen-001" to "dosen123",
        "dosen-002" to "dosen123",
        "mhs-001" to "mahasiswa123",
        "mhs-002" to "mahasiswa123",
        "mhs-003" to "mahasiswa123"
    )

    private val seedPeriode = PeriodeKP(
        mulai = LocalDate(2026, 2, 1),
        selesai = LocalDate(2026, 4, 30)
    )


    val permohonanDiajukan = PermohonanKP(
        id = "perm-001",
        mahasiswaId = mahasiswa1.id,
        namaMitra = "PT Maju Bersama",
        alamatMitra = "Jl. Industri No. 1, Jakarta",
        jenis = JenisKP.REGULER,
        periode = seedPeriode,
        status = StatusPermohonan.DIAJUKAN,
        createdAt = BASE_INSTANT,
        updatedAt = BASE_INSTANT
    )

    val permohonanSah = PermohonanKP(
        id = "perm-002",
        mahasiswaId = mahasiswa2.id,
        namaMitra = "PT Inovasi Teknologi",
        alamatMitra = "Jl. Inovasi No. 7, Semarang",
        jenis = JenisKP.REGULER,
        periode = seedPeriode,
        status = StatusPermohonan.SAH,
        createdAt = BASE_INSTANT,
        updatedAt = BASE_INSTANT,
        tendikVerifikatorId = tendik1.id
    )

    val permohonanDiplotting = PermohonanKP(
        id = "perm-003",
        mahasiswaId = mahasiswa3.id,
        namaMitra = "PT Sistem Cerdas",
        alamatMitra = "Jl. Cerdas No. 2, Malang",
        jenis = JenisKP.KONVERSI,
        periode = seedPeriode,
        status = StatusPermohonan.DIPLOTTING,
        createdAt = BASE_INSTANT,
        updatedAt = BASE_INSTANT,
        tendikVerifikatorId = tendik1.id,
        koordinatorPlottingId = koordinator.id,
        plotting = PlottingDosbing(
            dosbingId = dosen1.id,
            plottedAt = BASE_INSTANT
        )
    )

    val allPermohonan = listOf(permohonanDiajukan, permohonanSah, permohonanDiplotting)

    val allBerkas = buildList {
        allPermohonan.forEach { perm ->
            val status = when (perm.status) {
                StatusPermohonan.DIAJUKAN -> StatusVerifikasi.MENUNGGU
                else -> StatusVerifikasi.DIVERIFIKASI
            }
            val verifikator = if (status != StatusVerifikasi.MENUNGGU) tendik1.id else null
            val verifiedTime = if (status != StatusVerifikasi.MENUNGGU) BASE_INSTANT else null

            add(
                BerkasMetadata(
                    id = "berkas-mitra-${perm.id}",
                    permohonanId = perm.id,
                    kategori = KategoriBerkas.SURAT_PERSETUJUAN_MITRA,
                    storagePath = "kp/${perm.mahasiswaId}/${perm.id}/surat_mitra.pdf",
                    downloadUrl = "https://example.com/files/surat_mitra.pdf",
                    mime = "application/pdf",
                    ukuranByte = 153600L,
                    ownerId = perm.mahasiswaId,
                    uploadedAt = perm.createdAt,
                    statusVerifikasi = status,
                    verifiedAt = verifiedTime,
                    verifiedBy = verifikator
                )
            )
            add(
                BerkasMetadata(
                    id = "berkas-transkrip-${perm.id}",
                    permohonanId = perm.id,
                    kategori = KategoriBerkas.TRANSKRIP_NILAI,
                    storagePath = "kp/${perm.mahasiswaId}/${perm.id}/transkrip.pdf",
                    downloadUrl = "https://example.com/files/transkrip.pdf",
                    mime = "application/pdf",
                    ukuranByte = 256000L,
                    ownerId = perm.mahasiswaId,
                    uploadedAt = perm.createdAt,
                    statusVerifikasi = status,
                    verifiedAt = verifiedTime,
                    verifiedBy = verifikator
                )
            )
            add(
                BerkasMetadata(
                    id = "berkas-form-pendaftaran-${perm.id}",
                    permohonanId = perm.id,
                    kategori = KategoriBerkas.FORM_PENDAFTARAN_KP,
                    storagePath = "kp/${perm.mahasiswaId}/${perm.id}/form_pendaftaran.pdf",
                    downloadUrl = "https://example.com/files/form_pendaftaran.pdf",
                    mime = "application/pdf",
                    ukuranByte = 192800L,
                    ownerId = perm.mahasiswaId,
                    uploadedAt = perm.createdAt,
                    statusVerifikasi = status,
                    verifiedAt = verifiedTime,
                    verifiedBy = verifikator
                )
            )
        }
    }

    fun seedInMemoryRepositories(
        userRepo: InMemoryUserRepository,
        permohonanRepo: InMemoryPermohonanRepository,
        berkasRepo: InMemoryBerkasRepository,
        authRepo: InMemoryAuthRepository? = null
    ) {
        allUsers.forEach { user -> userRepo.insertDirect(user) }
        allPermohonan.forEach { permohonan -> permohonanRepo.insertDirect(permohonan) }
        allBerkas.forEach { berkas -> berkasRepo.insertDirect(berkas) }

        if (authRepo != null) {
            allUsers.forEach { user ->
                val password = passwords[user.id] ?: return@forEach
                authRepo.insertCredential(
                    uid = user.id,
                    email = user.email,
                    password = password
                )
            }
        }
    }
}
