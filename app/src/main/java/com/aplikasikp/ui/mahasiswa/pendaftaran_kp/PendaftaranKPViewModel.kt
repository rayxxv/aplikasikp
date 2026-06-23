package com.aplikasikp.ui.mahasiswa.pendaftaran_kp

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aplikasikp.domain.Result
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.repository.AuthRepository
import com.aplikasikp.domain.repository.PermohonanRepository
import com.aplikasikp.domain.repository.UserRepository
import com.aplikasikp.domain.repository.DosenRepository
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
data class PendaftaranKPUiState(
    val namaMitra: String = "",
    val alamatMitra: String = "",
    val jenisKP: JenisKP = JenisKP.REGULER,
    val periodeMultai: LocalDate? = null,
    val periodeSelesai: LocalDate? = null,
    val jumlahSks: String = "",

    val suratPersetujuanUri: Uri? = null,
    val suratPersetujuanName: String? = null,
    val transkripUri: Uri? = null,
    val transkripName: String? = null,
    val formPendaftaranUri: Uri? = null,
    val formPendaftaranName: String? = null,

    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val isSedangBerlangsung: Boolean = false,
    val isDiplottingAndBlocked: Boolean = false,
    val dosenList: List<Dosen> = emptyList(),
    val dosenPembimbingDiusulkanId: String? = null,
    val isInitialLoading: Boolean = true,
)

class PendaftaranKPViewModel (
    private val permohonanRepository: PermohonanRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val dosenRepository: DosenRepository,
    private val submitUseCase: SubmitPendaftaranKPUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PendaftaranKPUiState())
    val uiState: StateFlow<PendaftaranKPUiState> = _uiState.asStateFlow()

    private var suratPersetujuanBytes: ByteArray? = null
    private var transkripBytes: ByteArray? = null
    private var formPendaftaranBytes: ByteArray? = null
 
    private var suratPersetujuanMime: String? = null
    private var transkripMime: String? = null
    private var formPendaftaranMime: String? = null

    private var lastUserId: String? = null

    init {
        observeCurrentUserAndPermohonan()
        observeDosenList()
    }

    fun resetState() {
        _uiState.update {
            PendaftaranKPUiState(
                isInitialLoading = it.isInitialLoading,
                isSedangBerlangsung = it.isSedangBerlangsung,
                isDiplottingAndBlocked = it.isDiplottingAndBlocked,
                dosenList = it.dosenList
            )
        }
        suratPersetujuanBytes = null
        transkripBytes = null
        formPendaftaranBytes = null
        suratPersetujuanMime = null
        transkripMime = null
        formPendaftaranMime = null
    }

    fun clearAllState() {
        _uiState.value = PendaftaranKPUiState(
            isInitialLoading = false,
            isSedangBerlangsung = false,
            isDiplottingAndBlocked = false,
            dosenList = _uiState.value.dosenList
        )
        suratPersetujuanBytes = null
        transkripBytes = null
        formPendaftaranBytes = null
        suratPersetujuanMime = null
        transkripMime = null
        formPendaftaranMime = null
        lastUserId = null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeCurrentUserAndPermohonan() {
        viewModelScope.launch {
            authRepository.currentUser
                .flatMapLatest { user ->
                    if (user != null) {
                        val currentUid = authRepository.getCurrentUserId()
                        if (currentUid != null && lastUserId != currentUid) {
                            if (lastUserId != null) {
                                clearAllState()
                            }
                            lastUserId = currentUid
                        }
                        permohonanRepository.observePermohonanByMahasiswa(user.id).map { list ->
                            Pair(user, list)
                        }
                    } else {
                        if (authRepository.getCurrentUserId() == null) {
                            clearAllState()
                        }
                        flowOf(null)
                    }
                }
                .collect { pair ->
                    if (pair != null) {
                        val (user, permohonanList) = pair
                        val userResult = userRepository.getUserById(user.id)
                        val bolehDaftarKembali = if (userResult is Result.Success) {
                            (userResult.value as? Mahasiswa)?.bolehDaftarKembali ?: false
                        } else {
                            false
                        }

                        val hasDiplotting = permohonanList.any { it.status == StatusPermohonan.DIPLOTTING }
                        val blockedByDiplotting = hasDiplotting && !bolehDaftarKembali

                        val hasActive = permohonanList.any { permohonan ->
                            permohonan.status != StatusPermohonan.DITOLAK &&
                                    permohonan.status != StatusPermohonan.TIDAK_DISETUJUI &&
                                    permohonan.status != StatusPermohonan.DIPLOTTING
                        }
                        val isSedangBerlangsung = if (bolehDaftarKembali) {
                            false
                        } else {
                            hasActive || blockedByDiplotting
                        }

                        _uiState.update {
                            it.copy(
                                isSedangBerlangsung = isSedangBerlangsung,
                                isDiplottingAndBlocked = blockedByDiplotting,
                                isInitialLoading = false
                            )
                        }
                    }
                }
        }
    }

    private fun observeDosenList() {
        viewModelScope.launch {
            dosenRepository.observeDosenAktif()
                .catch { e ->
                    _uiState.update { it.copy(errorMessage = "Gagal memuat list dosen: ${e.message}") }
                }
                .collect { list ->
                    _uiState.update { it.copy(dosenList = list) }
                }
        }
    }

    fun onNamaMitraChange(value: String) {
        _uiState.update { it.copy(namaMitra = value, errorMessage = null) }
    }

    fun onAlamatMitraChange(value: String) {
        _uiState.update { it.copy(alamatMitra = value, errorMessage = null) }
    }

    fun onJumlahSksChange(value: String) {
        if (value.all { it.isDigit() }) {
            _uiState.update { it.copy(jumlahSks = value, errorMessage = null) }
        }
    }

    fun onJenisKPChange(value: JenisKP) {
        _uiState.update { it.copy(jenisKP = value, dosenPembimbingDiusulkanId = null, errorMessage = null) }
    }

    fun onDosenPembimbingDiusulkanChange(value: String?) {
        _uiState.update { it.copy(dosenPembimbingDiusulkanId = value, errorMessage = null) }
    }

    fun onPeriodeMultaiChange(value: LocalDate?) {
        _uiState.update { it.copy(periodeMultai = value, errorMessage = null) }
    }

    fun onPeriodeSelesaiChange(value: LocalDate?) {
        _uiState.update { it.copy(periodeSelesai = value, errorMessage = null) }
    }

    fun onFilePicked(kategori: KategoriBerkas, uri: Uri?, context: Context) {
        if (uri == null) return
        viewModelScope.launch {
            try {
                val contentResolver = context.contentResolver
                val fileName = resolveFileName(uri, context)
                var mime = contentResolver.getType(uri) ?: "application/octet-stream"
                mime = mime.lowercase().trim()
                if (mime == "image/jpg") {
                    mime = "image/jpeg"
                }
                if (mime == "application/octet-stream" || mime.isBlank()) {
                    mime = when {
                        fileName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
                        fileName.endsWith(".png", ignoreCase = true) -> "image/png"
                        fileName.endsWith(".jpg", ignoreCase = true) || fileName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
                        else -> mime
                    }
                }
                val inputStream = contentResolver.openInputStream(uri)
                if (inputStream == null) {
                    _uiState.update { it.copy(errorMessage = "Gagal membuka file yang dipilih") }
                    return@launch
                }
                val bytes = inputStream.use { it.readBytes() }

                when (kategori) {
                    KategoriBerkas.SURAT_PERSETUJUAN_MITRA -> {
                        suratPersetujuanBytes = bytes
                        suratPersetujuanMime = mime
                        _uiState.update {
                            it.copy(
                                suratPersetujuanUri = uri,
                                suratPersetujuanName = fileName,
                                errorMessage = null
                            )
                        }
                    }
                    KategoriBerkas.TRANSKRIP_NILAI -> {
                        transkripBytes = bytes
                        transkripMime = mime
                        _uiState.update {
                            it.copy(
                                transkripUri = uri,
                                transkripName = fileName,
                                errorMessage = null
                            )
                        }
                    }
                    KategoriBerkas.FORM_PENDAFTARAN_KP -> {
                        formPendaftaranBytes = bytes
                        formPendaftaranMime = mime
                        _uiState.update {
                            it.copy(
                                formPendaftaranUri = uri,
                                formPendaftaranName = fileName,
                                errorMessage = null
                            )
                        }
                    }
                    else -> Unit
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Gagal membaca file: ${e.message}")
                }
            }
        }
    }

    val isSubmitEnabled: Boolean
        get() = !_uiState.value.isLoading

    fun onSubmit() {
        val state = _uiState.value
        if (state.isLoading) return

        val validationError = validateFormInputs(state)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        val fileValidationError = validateFiles()
        if (fileValidationError != null) {
            _uiState.update { it.copy(errorMessage = fileValidationError) }
            return
        }

        val currentUserId = authRepository.getCurrentUserId() ?: run {
            _uiState.update { it.copy(errorMessage = "Sesi tidak ditemukan, silakan login ulang") }
            return
        }

        val proposedDosbingId = if (state.jenisKP == JenisKP.KONVERSI) state.dosenPembimbingDiusulkanId else null
        val sks = state.jumlahSks.toIntOrNull() ?: 0
        val mulai = state.periodeMultai ?: return
        val selesai = state.periodeSelesai ?: return

        val files = listOf(
            PreparedFile(KategoriBerkas.SURAT_PERSETUJUAN_MITRA, suratPersetujuanBytes!!, suratPersetujuanMime ?: "application/octet-stream", state.suratPersetujuanName ?: "surat_persetujuan", "Surat Persetujuan"),
            PreparedFile(KategoriBerkas.TRANSKRIP_NILAI, transkripBytes!!, transkripMime ?: "application/octet-stream", state.transkripName ?: "transkrip", "Transkrip Nilai"),
            PreparedFile(KategoriBerkas.FORM_PENDAFTARAN_KP, formPendaftaranBytes!!, formPendaftaranMime ?: "application/octet-stream", state.formPendaftaranName ?: "form_pendaftaran", "Form Pendaftaran KP"),
        )

        val params = SubmitPendaftaranParams(
            currentUserId = currentUserId,
            namaMitra = state.namaMitra,
            alamatMitra = state.alamatMitra,
            jenisKP = state.jenisKP,
            periodeMultai = mulai,
            periodeSelesai = selesai,
            jumlahSks = sks,
            dosenPembimbingDiusulkanId = proposedDosbingId,
            files = files,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            when (val result = submitUseCase.execute(params)) {
                is Result.Success -> _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                is Result.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = result.cause.message) }
                else -> Unit
            }
        }
    }

    private fun validateFormInputs(state: PendaftaranKPUiState): String? {
        return when {
            state.namaMitra.trim().isBlank() -> "Nama Instansi/Mitra tidak boleh kosong"
            state.alamatMitra.trim().isBlank() -> "Alamat Instansi/Mitra tidak boleh kosong"
            state.jumlahSks.trim().isBlank() -> "Jumlah SKS tidak boleh kosong"
            (state.jumlahSks.toIntOrNull() ?: 0) <= 0 -> "Jumlah SKS harus berupa angka lebih besar dari 0"
            state.periodeMultai == null -> "Tanggal mulai pelaksanaan KP belum diisi"
            state.periodeSelesai == null -> "Tanggal selesai pelaksanaan KP belum diisi"
            state.suratPersetujuanUri == null -> "Surat persetujuan dari Mitra KP belum dipilih/diunggah"
            state.transkripUri == null -> "Transkrip nilai terbaru belum dipilih/diunggah"
            state.formPendaftaranUri == null -> "Formulir Pendaftaran KP belum dipilih/diunggah"
            state.jenisKP == JenisKP.KONVERSI && state.dosenPembimbingDiusulkanId == null -> "Silakan pilih Dosen Pembimbing Usulan untuk tipe KP Konversi"
            else -> null
        }
    }

    private fun validateFiles(): String? {
        val suratBytesVal = suratPersetujuanBytes ?: return "Gagal memproses berkas Surat Persetujuan, silakan pilih ulang berkas tersebut"
        val transkripBytesVal = transkripBytes ?: return "Gagal memproses berkas Transkrip Nilai, silakan pilih ulang berkas tersebut"
        val formPendaftaranBytesVal = formPendaftaranBytes ?: return "Gagal memproses berkas Formulir Pendaftaran, silakan pilih ulang berkas tersebut"

        val suratMimeVal = suratPersetujuanMime ?: "application/octet-stream"
        val transkripMimeVal = transkripMime ?: "application/octet-stream"
        val formPendaftaranMimeVal = formPendaftaranMime ?: "application/octet-stream"

        val suratValidation = com.aplikasikp.domain.validator.BerkasValidator.validate(suratMimeVal, suratBytesVal.size.toLong())
        if (suratValidation is Result.Error) {
            return when (suratValidation.cause) {
                is com.aplikasikp.domain.AppError.Storage.InvalidMimeType -> "Berkas Surat Persetujuan tidak valid. Hanya berkas PDF, JPG, atau PNG yang diperbolehkan."
                is com.aplikasikp.domain.AppError.Storage.FileTooLarge -> "Berkas Surat Persetujuan terlalu besar. Maksimal ukuran berkas adalah 2MB."
                else -> "Berkas Surat Persetujuan tidak valid: ${suratValidation.cause.message}"
            }
        }

        val transkripValidation = com.aplikasikp.domain.validator.BerkasValidator.validate(transkripMimeVal, transkripBytesVal.size.toLong())
        if (transkripValidation is Result.Error) {
            return when (transkripValidation.cause) {
                is com.aplikasikp.domain.AppError.Storage.InvalidMimeType -> "Berkas Transkrip Nilai tidak valid. Hanya berkas PDF, JPG, atau PNG yang diperbolehkan."
                is com.aplikasikp.domain.AppError.Storage.FileTooLarge -> "Berkas Transkrip Nilai terlalu besar. Maksimal ukuran berkas adalah 2MB."
                else -> "Berkas Transkrip Nilai tidak valid: ${transkripValidation.cause.message}"
            }
        }

        val formPendaftaranValidation = com.aplikasikp.domain.validator.BerkasValidator.validate(formPendaftaranMimeVal, formPendaftaranBytesVal.size.toLong())
        if (formPendaftaranValidation is Result.Error) {
            return when (formPendaftaranValidation.cause) {
                is com.aplikasikp.domain.AppError.Storage.InvalidMimeType -> "Berkas Formulir Pendaftaran tidak valid. Hanya berkas PDF, JPG, atau PNG yang diperbolehkan."
                is com.aplikasikp.domain.AppError.Storage.FileTooLarge -> "Berkas Formulir Pendaftaran terlalu besar. Maksimal ukuran berkas adalah 2MB."
                else -> "Berkas Formulir Pendaftaran tidak valid: ${formPendaftaranValidation.cause.message}"
            }
        }

        return null
    }

    fun onSuccessNavigated() {
        resetState()
    }

    private fun resolveFileName(uri: Uri, context: Context): String {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                cursor.moveToFirst()
                if (nameIndex >= 0) cursor.getString(nameIndex) else null
            } ?: uri.lastPathSegment ?: "berkas"
        } catch (e: Exception) {
            uri.lastPathSegment ?: "berkas"
        }
    }
}
