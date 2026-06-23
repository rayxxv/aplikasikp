package com.aplikasikp.ui.mahasiswa.detail_pengajuan

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentDetailPengajuanBinding
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.model.enums.JenisKP
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.mahasiswa.detail_pengajuan.DetailPengajuanViewModel
import coil3.load
import kotlinx.coroutines.launch

class DetailPengajuanFragment : BaseFragment<FragmentDetailPengajuanBinding>(
    FragmentDetailPengajuanBinding::inflate) {

    private val viewModel: DetailPengajuanViewModel by viewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val permohonanId = arguments?.getString("permohonanId") ?: return
        val berkasId = arguments?.getString("berkasId") ?: return

        setupToolbar()
        setupClickListeners(permohonanId, berkasId)
        observeUiState()

        viewModel.loadBerkas(permohonanId, berkasId)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupClickListeners(permohonanId: String, berkasId: String) {
        binding.btnUploadReplace.setOnClickListener {
            val bundle = Bundle().apply {
                putString("permohonanId", permohonanId)
                putString("berkasId", berkasId)
            }
            findNavController().navigate(R.id.upload_berkas_pengganti, bundle)
        }

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.berkas.collect { berkas ->
                        if (berkas != null) {
                            binding.progressLoading.isVisible = false
                            binding.textError.isVisible = false
                            binding.layoutContent.isVisible = true
                            bindBerkasDetails(berkas)
                        } else {
                            binding.progressLoading.isVisible = true
                            binding.layoutContent.isVisible = false
                        }
                    }
                }

                launch {
                    viewModel.errorMessage.collect { error ->
                        if (error != null) {
                            if (binding.layoutContent.isVisible) {
                                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show()
                                viewModel.onErrorConsumed()
                            } else {
                                binding.progressLoading.isVisible = false
                                binding.layoutContent.isVisible = false
                                binding.textError.isVisible = true
                                binding.textError.text = error
                            }
                        }
                    }
                }
            }
        }
    }

    private fun bindBerkasDetails(berkas: BerkasMetadata) {
        binding.textBerkasCategory.text = when (berkas.kategori) {
            KategoriBerkas.SURAT_PERSETUJUAN_MITRA -> "Surat Persetujuan Mitra"
            KategoriBerkas.TRANSKRIP_NILAI -> "Transkrip Nilai"
            KategoriBerkas.FORM_PENDAFTARAN_KP -> "Form Pendaftaran KP"
            KategoriBerkas.LAINNYA -> "Lainnya"
        }

        binding.cardDiverifikasi.isVisible = false
        binding.layoutRevisi.isVisible = false
        binding.textMenungguVerifikasi.isVisible = false

        binding.cardFilePreview.visibility = View.VISIBLE

        if (berkas.mime.startsWith("image/", ignoreCase = true)) {
            binding.imgPreview.visibility = View.VISIBLE
            binding.layoutPdfPreview.visibility = View.GONE
            if (berkas.downloadUrl.isNotBlank()) {
                binding.imgPreview.load(berkas.downloadUrl)
            }
        } else if (berkas.mime.contains("pdf", ignoreCase = true)) {
            binding.imgPreview.visibility = View.GONE
            binding.layoutPdfPreview.visibility = View.VISIBLE
            binding.btnOpenPdf.text = "Buka PDF"
            binding.btnOpenPdf.setOnClickListener {
                try {
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                        setDataAndType(android.net.Uri.parse(berkas.downloadUrl), "application/pdf")
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    try {
                        val browserIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(berkas.downloadUrl))
                        startActivity(browserIntent)
                    } catch (e2: Exception) {
                        Toast.makeText(requireContext(), "Tidak dapat membuka berkas PDF", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else {
            binding.imgPreview.visibility = View.GONE
            binding.layoutPdfPreview.visibility = View.VISIBLE
            binding.btnOpenPdf.text = "Buka Berkas"
            binding.btnOpenPdf.setOnClickListener {
                try {
                    val browserIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(berkas.downloadUrl))
                    startActivity(browserIntent)
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "Tidak dapat membuka berkas", Toast.LENGTH_SHORT).show()
                }
            }
        }

        when (berkas.statusVerifikasi) {
            StatusVerifikasi.DIVERIFIKASI -> {
                binding.cardDiverifikasi.isVisible = true
            }
            StatusVerifikasi.REVISI, StatusVerifikasi.DITOLAK -> {
                binding.layoutRevisi.isVisible = true
                val catatan = berkas.catatanRevisi
                if (!catatan.isNullOrBlank()) {
                    binding.cardCatatanVerifikator.isVisible = true
                    binding.textCatatanVerifikator.text = catatan
                } else {
                    binding.cardCatatanVerifikator.isVisible = false
                }
                binding.btnUploadReplace.isVisible = true
            }
            StatusVerifikasi.MENUNGGU -> {
                binding.textMenungguVerifikasi.isVisible = true
            }
        }
    }
}
