package com.aplikasikp.ui.mahasiswa.pendaftaran_kp

import android.util.Log
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.PeriodeKP
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.repository.BerkasRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.StorageRepository
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.validator.BerkasValidator
import com.aplikasikp.domain.validator.PeriodeValidator
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate

data class SubmitPendaftaranParams(
    val currentUserId: String,
    val namaMitra: String,
    val alamatMitra: String,
    val jenisKP: JenisKP,
    val periodeMultai: LocalDate,
    val periodeSelesai: LocalDate,
    val jumlahSks: Int,
    val dosenPembimbingDiusulkanId: String?,
    val files: List<PreparedFile>,
)

data class PreparedFile(
    val kategori: KategoriBerkas,
    val bytes: ByteArray,
    val mime: String,
    val fileName: String,
    val label: String,
)

class SubmitPendaftaranKPUseCase(
    private val permohonanRepository: PermohonanRepository,
    private val userRepository: UserRepository,
    private val storageRepository: StorageRepository,
    private val berkasRepository: BerkasRepository,
) {

    suspend fun execute(params: SubmitPendaftaranParams): Result<Unit> {
        Log.d(TAG, "execute: Memulai pengajuan pendaftaran KP")

        var createdPermohonanId: String? = null
        val uploadedMetadataList = mutableListOf<BerkasMetadata>()
        var initialBolehDaftarKembali = false
        var mahasiswa: Mahasiswa? = null

        try {
            // 1. Verify status & fetch mahasiswa
            val statusResult = verifyStatusAndFetchMahasiswa(params.currentUserId)
            if (statusResult is Result.Error) return statusResult
            val (mhs, bolehDaftar) = (statusResult as Result.Success).value
            mahasiswa = mhs
            initialBolehDaftarKembali = bolehDaftar

            // 2. Create permohonan record
            val permohonanResult = createPermohonanRecord(params)
            if (permohonanResult is Result.Error) return permohonanResult
            val permohonanId = (permohonanResult as Result.Success).value
            createdPermohonanId = permohonanId

            // 3. Update bolehDaftarKembali if needed
            if (initialBolehDaftarKembali) {
                userRepository.updateMahasiswa(mahasiswa.copy(bolehDaftarKembali = false))
            }

            // 4. Upload all files
            val uploadResult = uploadRequiredFiles(permohonanId, params.currentUserId, params.files, uploadedMetadataList)
            if (uploadResult is Result.Error) {
                rollbackRegistration(permohonanId, uploadedMetadataList, initialBolehDaftarKembali, mahasiswa)
                return uploadResult
            }

            Log.d(TAG, "execute: Pendaftaran KP berhasil!")
            return Result.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "execute: Terjadi exception saat pendaftaran/upload", e)
            rollbackRegistration(createdPermohonanId, uploadedMetadataList, initialBolehDaftarKembali, mahasiswa)
            return Result.Error(com.aplikasikp.domain.AppError.Unknown(e, "Terjadi kesalahan internal: ${e.message}"))
        }
    }

    private suspend fun verifyStatusAndFetchMahasiswa(currentUserId: String): Result<Pair<Mahasiswa, Boolean>> {
        val userResult = userRepository.getUserById(currentUserId)
        if (userResult !is Result.Success) {
            return Result.Error(com.aplikasikp.domain.AppError.Validation("Gagal memvalidasi status pengguna"))
        }
        val mahasiswa = userResult.value as? Mahasiswa
            ?: return Result.Error(com.aplikasikp.domain.AppError.Validation("Pengguna bukan merupakan Mahasiswa"))

        val initialBolehDaftarKembali = mahasiswa.bolehDaftarKembali

        val activeResult = permohonanRepository.getActivePermohonan(currentUserId)
        if (activeResult is Result.Error) {
            return activeResult
        }
        if (activeResult is Result.Success && activeResult.value != null && !initialBolehDaftarKembali) {
            return Result.Error(com.aplikasikp.domain.AppError.Validation("Anda sudah memiliki pendaftaran KP yang sedang berlangsung"))
        }

        val permohonanList = permohonanRepository.observePermohonanByMahasiswa(currentUserId).first()
        val hasDiplotting = permohonanList.any { it.status == StatusPermohonan.DIPLOTTING }
        if (hasDiplotting && !initialBolehDaftarKembali) {
            return Result.Error(com.aplikasikp.domain.AppError.Validation("Anda sudah mencapai tahap diplotting dan belum diizinkan mendaftar kembali oleh Admin."))
        }

        return Result.Success(Pair(mahasiswa, initialBolehDaftarKembali))
    }

    private suspend fun createPermohonanRecord(params: SubmitPendaftaranParams): Result<String> {
        val periodeResult = PeriodeValidator.validate(params.periodeMultai, params.periodeSelesai)
        if (periodeResult is Result.Error) return periodeResult

        val now = Clock.System.now()
        val permohonan = PermohonanKP(
            id = "",
            mahasiswaId = params.currentUserId,
            namaMitra = params.namaMitra.trim(),
            alamatMitra = params.alamatMitra.trim(),
            jenis = params.jenisKP,
            periode = PeriodeKP(mulai = params.periodeMultai, selesai = params.periodeSelesai),
            status = StatusPermohonan.DIAJUKAN,
            createdAt = now,
            updatedAt = now,
            dosenPembimbingDiusulkanId = params.dosenPembimbingDiusulkanId,
            jumlahSks = params.jumlahSks
        )

        val createResult = permohonanRepository.createPermohonan(permohonan)
        if (createResult !is Result.Success) {
            return Result.Error((createResult as? Result.Error)?.cause ?: com.aplikasikp.domain.AppError.Unknown(message = "Terjadi kesalahan"))
        }

        return createResult
    }

    private suspend fun uploadRequiredFiles(
        permohonanId: String,
        currentUserId: String,
        files: List<PreparedFile>,
        uploadedMetadataList: MutableList<BerkasMetadata>
    ): Result<Unit> {
        for (file in files) {
            val uploadResult = uploadSingleBerkas(
                permohonanId = permohonanId,
                ownerId = currentUserId,
                kategori = file.kategori,
                bytes = file.bytes,
                mime = file.mime,
                fileName = file.fileName,
                label = file.label
            )
            if (uploadResult !is Result.Success) {
                return Result.Error(
                    com.aplikasikp.domain.AppError.Validation(
                        "Gagal mengunggah ${file.label}: ${(uploadResult as? Result.Error)?.cause?.message ?: "Terjadi kesalahan"}"
                    )
                )
            } else {
                uploadedMetadataList.add(uploadResult.value)
            }
        }
        return Result.Success(Unit)
    }

    private suspend fun uploadSingleBerkas(
        permohonanId: String,
        ownerId: String,
        kategori: KategoriBerkas,
        bytes: ByteArray,
        mime: String,
        fileName: String,
        label: String
    ): Result<BerkasMetadata> {
        Log.d(TAG, "uploadSingleBerkas: Mengunggah $label ($fileName, mime=$mime, size=${bytes.size} bytes)...")

        val validationResult = BerkasValidator.validate(mime, bytes.size.toLong())
        if (validationResult is Result.Error) return validationResult

        val uuid = java.util.UUID.randomUUID().toString()

        val ext = when (mime) {
            "application/pdf", "application/x-pdf" -> "pdf"
            "image/jpeg", "image/jpg"              -> "jpg"
            "image/png"                            -> "png"
            else                                   -> "bin"
        }

        val path = "kp/$ownerId/$permohonanId/$uuid.$ext"

        val uploadResult = storageRepository.upload(path, bytes, mime, null)
        if (uploadResult !is Result.Success) return uploadResult as Result.Error
        val storageRef = uploadResult.value

        val metadata = BerkasMetadata(
            id = uuid,
            permohonanId = permohonanId,
            kategori = kategori,
            storagePath = storageRef.storagePath,
            downloadUrl = storageRef.downloadUrl,
            mime = mime,
            ukuranByte = bytes.size.toLong(),
            ownerId = ownerId,
            uploadedAt = Clock.System.now(),
            statusVerifikasi = StatusVerifikasi.MENUNGGU
        )

        val saveResult = berkasRepository.saveBerkasMetadata(metadata)
        if (saveResult is Result.Error) return saveResult

        Log.d(TAG, "uploadSingleBerkas: $label sukses diunggah")
        return Result.Success(metadata)
    }

    private suspend fun rollbackRegistration(
        permohonanId: String?,
        uploadedMetadataList: List<BerkasMetadata>,
        initialBolehDaftarKembali: Boolean,
        mahasiswa: Mahasiswa?
    ) {
        if (permohonanId != null) {
            for (metadata in uploadedMetadataList) {
                storageRepository.delete(metadata.storagePath)
                berkasRepository.deleteBerkasMetadata(permohonanId, metadata.id)
            }
            permohonanRepository.deletePermohonan(permohonanId)

            if (initialBolehDaftarKembali && mahasiswa != null) {
                userRepository.updateMahasiswa(mahasiswa.copy(bolehDaftarKembali = true))
            }
        }
    }

    companion object {
        private const val TAG = "SubmitPendaftaranKP"
    }
}
