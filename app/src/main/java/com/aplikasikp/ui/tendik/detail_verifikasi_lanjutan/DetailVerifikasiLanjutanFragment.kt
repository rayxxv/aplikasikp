package com.aplikasikp.ui.tendik.detail_verifikasi_lanjutan

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.databinding.FragmentDetailVerifikasiLanjutanBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.tendik.detail_verifikasi_lanjutan.DetailVerifikasiLanjutanViewModel
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.enums.JenisKP
import coil3.load
import kotlinx.coroutines.launch
import androidx.core.content.ContextCompat
import com.aplikasikp.R
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class DetailVerifikasiLanjutanFragment : BaseFragment<FragmentDetailVerifikasiLanjutanBinding>(FragmentDetailVerifikasiLanjutanBinding::inflate) {

    private val viewModel: DetailVerifikasiLanjutanViewModel by viewModel()
    private var selectedStatus: String = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val permohonanId = arguments?.getString("permohonanId") ?: return
        val berkasId = arguments?.getString("berkasId") ?: return

        setupBackButton()
        setupInputListeners(permohonanId, berkasId)
        updateSubmitButtonState()
        observeUiState()

        viewModel.loadBerkas(permohonanId, berkasId)
    }

    private fun setupBackButton() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupInputListeners(permohonanId: String, berkasId: String) {
        val statusOptions = arrayOf("setuju", "revisi", "tolak")

        val dropdownAdapter = android.widget.ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            statusOptions
        )
        binding.actStatus.setAdapter(dropdownAdapter)

        binding.actStatus.setOnItemClickListener { _, _, position, _ ->
            selectedStatus = statusOptions[position]
            updateSubmitButtonState()
        }

        binding.edtCatatan.doAfterTextChanged { text ->
            viewModel.onCatatanRevisiChange(text.toString())
        }

        binding.btnSubmit.setOnClickListener {
            when (selectedStatus) {
                "setuju" -> viewModel.onVerifikasiClick(berkasId, permohonanId)
                "revisi" -> viewModel.onMintaRevisiClick(berkasId, permohonanId)
                "tolak" -> viewModel.onTolakClick(berkasId, permohonanId)
                else -> Toast.makeText(requireContext(), "Silakan pilih status verifikasi terlebih dahulu", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.berkas.collect { berkas ->
                        if (berkas != null) {
                            binding.progressLoading.isVisible = false
                            binding.layoutContent.isVisible = true
                            bindBerkasInfo(berkas)
                        } else {
                            binding.progressLoading.isVisible = true
                            binding.layoutContent.isVisible = false
                        }
                    }
                }

                launch {
                    viewModel.isLoading.collect { isLoading ->
                        updateSubmitButtonState()
                        binding.tilStatus.isEnabled = !isLoading
                        binding.edtCatatan.isEnabled = !isLoading
                    }
                }

                launch {
                    viewModel.isSuccess.collect { isSuccess ->
                        if (isSuccess) {
                            viewModel.onSuccessHandled()
                            if (isAdded) {
                                Toast.makeText(requireContext(), "Verifikasi berkas berhasil disimpan", Toast.LENGTH_SHORT).show()
                                findNavController().popBackStack()
                            }
                        }
                    }
                }

                launch {
                    viewModel.errorMessage.collect { error ->
                        if (error != null) {
                            Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                            viewModel.onErrorConsumed()
                        }
                    }
                }
            }
        }
    }

    private fun bindBerkasInfo(berkas: BerkasMetadata) {
        binding.cardFilePreview.visibility = View.VISIBLE

        binding.textBerkasCategory.text = when (berkas.kategori) {
            KategoriBerkas.SURAT_PERSETUJUAN_MITRA -> "Surat Persetujuan Mitra"
            KategoriBerkas.TRANSKRIP_NILAI -> "Transkrip Nilai"
            KategoriBerkas.FORM_PENDAFTARAN_KP -> "Form Pendaftaran KP"
            KategoriBerkas.LAINNYA -> "Lainnya"
        }
        binding.textUploadTime.text = "Diunggah: ${formatInstantDate(berkas.uploadedAt)}"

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

        if (binding.edtCatatan.text.toString().isEmpty() && !berkas.catatanRevisi.isNullOrBlank()) {
            binding.edtCatatan.setText(berkas.catatanRevisi)
        }

        val statusText = when (berkas.statusVerifikasi) {
            com.aplikasikp.domain.model.enums.StatusVerifikasi.DIVERIFIKASI -> "setuju"
            com.aplikasikp.domain.model.enums.StatusVerifikasi.REVISI -> "revisi"
            com.aplikasikp.domain.model.enums.StatusVerifikasi.DITOLAK -> "tolak"
            com.aplikasikp.domain.model.enums.StatusVerifikasi.MENUNGGU -> ""
        }
        binding.actStatus.setText(statusText, false)
        selectedStatus = when (berkas.statusVerifikasi) {
            com.aplikasikp.domain.model.enums.StatusVerifikasi.DIVERIFIKASI -> "setuju"
            com.aplikasikp.domain.model.enums.StatusVerifikasi.REVISI -> "revisi"
            com.aplikasikp.domain.model.enums.StatusVerifikasi.DITOLAK -> "tolak"
            com.aplikasikp.domain.model.enums.StatusVerifikasi.MENUNGGU -> ""
        }
        updateSubmitButtonState()
    }

    private fun updateSubmitButtonState() {
        val isLoading = viewModel.isLoading.value
        val isSelected = selectedStatus.isNotEmpty()
        binding.btnSubmit.isEnabled = isSelected && !isLoading
        binding.btnSubmit.alpha = if (isSelected) 1.0f else 0.5f
        val colorRes = if (isSelected) R.color.navy else R.color.grey_disabled
        binding.btnSubmit.backgroundTintList = ContextCompat.getColorStateList(requireContext(), colorRes)
    }

    private fun formatInstantDate(instant: Instant): String {
        val local = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        return "%02d/%02d/%04d %02d:%02d".format(local.dayOfMonth, local.monthNumber, local.year, local.hour, local.minute)
    }
}



