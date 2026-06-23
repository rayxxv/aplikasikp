package com.aplikasikp.ui.mahasiswa.pendaftaran_kp

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.datepicker.MaterialDatePicker
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentPendaftaranKpBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.main.BottomNavViewModel
import com.aplikasikp.ui.mahasiswa.pendaftaran_kp.PendaftaranKPViewModel
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.Dosen
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.launch

class PendaftaranKPFragment : BaseFragment<FragmentPendaftaranKpBinding>(FragmentPendaftaranKpBinding::inflate) {

    private val viewModel: PendaftaranKPViewModel by activityViewModel()
    private val bottomNavViewModel: BottomNavViewModel by activityViewModel()

    private var lastDosenList: List<Dosen>? = null

    private val pickSuratLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            viewModel.onFilePicked(KategoriBerkas.SURAT_PERSETUJUAN_MITRA, uri, requireContext())
        }
    }

    private val pickTranskripLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            viewModel.onFilePicked(KategoriBerkas.TRANSKRIP_NILAI, uri, requireContext())
        }
    }

    private val pickFormPendaftaranLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            viewModel.onFilePicked(KategoriBerkas.FORM_PENDAFTARAN_KP, uri, requireContext())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupJenisKPDropdownOnce()
        setupInputListeners()
        setupClickListeners()
        observeUiState()
    }

    private fun setupInputListeners() {
        binding.edtNamaMitra.doAfterTextChanged { text ->
            viewModel.onNamaMitraChange(text.toString())
        }

        binding.edtAlamatMitra.doAfterTextChanged { text ->
            viewModel.onAlamatMitraChange(text.toString())
        }

        binding.edtJumlahSks.doAfterTextChanged { text ->
            viewModel.onJumlahSksChange(text.toString())
        }
    }

    private fun setupClickListeners() {
        binding.edtTanggalMulai.setOnClickListener {
            showDatePicker { date -> viewModel.onPeriodeMultaiChange(date) }
        }

        binding.edtTanggalSelesai.setOnClickListener {
            showDatePicker { date -> viewModel.onPeriodeSelesaiChange(date) }
        }

        binding.btnPickSurat.setOnClickListener {
            pickSuratLauncher.launch("*/*")
        }

        binding.btnPickTranskrip.setOnClickListener {
            pickTranskripLauncher.launch("*/*")
        }

        binding.btnPickFormPendaftaran.setOnClickListener {
            pickFormPendaftaranLauncher.launch("*/*")
        }

        binding.btnDaftar.setOnClickListener {
            viewModel.onSubmit()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        if (state.isSuccess) {
                            viewModel.onSuccessNavigated()
                            if (isAdded) {
                                bottomNavViewModel.selectTab(R.id.status_pendaftaran)
                            }
                        }

                        binding.progressInitialLoading.isVisible = state.isInitialLoading

                        if (state.isInitialLoading) {
                            binding.layoutForm.visibility = View.GONE
                            binding.layoutSedangBerlangsung.visibility = View.GONE
                        } else if (state.isSedangBerlangsung && !state.isLoading && !state.isSuccess && state.errorMessage == null) {
                            binding.layoutForm.visibility = View.GONE
                            binding.layoutSedangBerlangsung.visibility = View.VISIBLE

                            if (state.isDiplottingAndBlocked) {
                                binding.textBerlangsungTitle.text = "Pendaftaran Terkunci"
                                binding.textBerlangsungDesc.text = "Anda telah menyelesaikan Kerja Praktik (Diplotting) dan tidak dapat mendaftar kembali sebelum diizinkan oleh Admin."
                                binding.btnBerlangsungAction.text = "Kembali ke Dashboard"
                                binding.btnBerlangsungAction.setOnClickListener {
                                    bottomNavViewModel.selectTab(R.id.dashboard_mahasiswa)
                                }
                            } else {
                                binding.textBerlangsungTitle.text = "Pendaftaran KP Anda sedang berlangsung"
                                binding.textBerlangsungDesc.text = "Anda sudah memiliki permohonan KP yang aktif. Pantau status permohonan Anda melalui halaman Status Pendaftaran."
                                binding.btnBerlangsungAction.text = "Lihat Status Pendaftaran"
                                binding.btnBerlangsungAction.setOnClickListener {
                                    bottomNavViewModel.selectTab(R.id.status_pendaftaran)
                                }
                            }
                        } else {
                            binding.layoutForm.visibility = View.VISIBLE
                            binding.layoutSedangBerlangsung.visibility = View.GONE

                            if (binding.edtNamaMitra.text.toString() != state.namaMitra) {
                                binding.edtNamaMitra.setText(state.namaMitra)
                            }
                            if (binding.edtAlamatMitra.text.toString() != state.alamatMitra) {
                                binding.edtAlamatMitra.setText(state.alamatMitra)
                            }
                            if (binding.edtJumlahSks.text.toString() != state.jumlahSks) {
                                binding.edtJumlahSks.setText(state.jumlahSks)
                            }

                            if (binding.actJenisKp.text.toString() != state.jenisKP.name) {
                                binding.actJenisKp.setText(state.jenisKP.name, false)
                            }

                            if (state.jenisKP == JenisKP.KONVERSI) {
                                binding.tilDosenUsulan.visibility = View.VISIBLE

                                if (lastDosenList != state.dosenList) {
                                    lastDosenList = state.dosenList
                                    val names = state.dosenList.map { it.nama }
                                    val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, names)
                                    binding.actDosenUsulan.setAdapter(adapter)
                                    binding.actDosenUsulan.setOnItemClickListener { _, _, position, _ ->
                                        val dosen = state.dosenList[position]
                                        viewModel.onDosenPembimbingDiusulkanChange(dosen.id)
                                    }
                                }

                                val selectedDosen = state.dosenList.find { it.id == state.dosenPembimbingDiusulkanId }
                                val expectedText = selectedDosen?.nama ?: ""
                                if (binding.actDosenUsulan.text.toString() != expectedText) {
                                    binding.actDosenUsulan.setText(expectedText, false)
                                }
                            } else {
                                binding.tilDosenUsulan.visibility = View.GONE
                            }

                            binding.edtTanggalMulai.setText(state.periodeMultai?.toString() ?: "")
                            binding.edtTanggalSelesai.setText(state.periodeSelesai?.toString() ?: "")

                            binding.textSuratName.text = state.suratPersetujuanName ?: "Tidak ada berkas terpilih"
                            binding.textTranskripName.text = state.transkripName ?: "Tidak ada berkas terpilih"
                            binding.textFormPendaftaranName.text = state.formPendaftaranName ?: "Tidak ada berkas terpilih"

                            if (state.isLoading) {
                                showLoading("Mengirim berkas pendaftaran...")
                            } else {
                                hideLoading()
                            }
                            binding.btnDaftar.isEnabled = viewModel.isSubmitEnabled
                            binding.progressLoading.isVisible = false
                            binding.btnDaftar.isVisible = true

                            binding.textError.isVisible = state.errorMessage != null
                            binding.textError.text = state.errorMessage ?: ""
                        }
                    }
                }
            }
        }
    }

    private fun setupJenisKPDropdownOnce() {
        val options = JenisKP.entries.map { it.name }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, options)
        binding.actJenisKp.setAdapter(adapter)
        binding.actJenisKp.setOnItemClickListener { parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long ->
            val jenis = JenisKP.entries[position]
            viewModel.onJenisKPChange(jenis)
        }
    }

    private fun showDatePicker(onDateSelected: (LocalDate) -> Unit) {
        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Pilih Tanggal")
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .build()

        datePicker.addOnPositiveButtonClickListener { selection ->
            val instant = Instant.fromEpochMilliseconds(selection)
            val localDate = instant.toLocalDateTime(TimeZone.currentSystemDefault()).date
            onDateSelected(localDate)
        }
        datePicker.show(parentFragmentManager, "DATE_PICKER")
    }
}
