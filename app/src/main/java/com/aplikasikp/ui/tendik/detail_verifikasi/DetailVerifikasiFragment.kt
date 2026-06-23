package com.aplikasikp.ui.tendik.detail_verifikasi

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentDetailVerifikasiBinding
import com.aplikasikp.databinding.ItemBerkasBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.tendik.detail_verifikasi.DetailVerifikasiViewModel
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine

class DetailVerifikasiFragment : BaseFragment<FragmentDetailVerifikasiBinding>(FragmentDetailVerifikasiBinding::inflate) {

    private val viewModel: DetailVerifikasiViewModel by viewModel()
    private lateinit var adapter: DetailVerifikasiBerkasAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val permohonanId = arguments?.getString("permohonanId") ?: return

        setupBackButton()
        setupRecyclerView(permohonanId)
        setupInputListeners(permohonanId)
        observeUiState()

        viewModel.loadPermohonan(permohonanId)
    }

    private fun setupBackButton() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupRecyclerView(permohonanId: String) {
        adapter = DetailVerifikasiBerkasAdapter { berkas ->
            val bundle = Bundle().apply {
                putString("permohonanId", permohonanId)
                putString("berkasId", berkas.id)
            }
            findNavController().navigate(R.id.detail_verifikasi_lanjutan, bundle)
        }
        binding.rvBerkas.adapter = adapter
    }

    private fun setupInputListeners(permohonanId: String) {
        val statusOptions = arrayOf("setuju", "revisi", "tolak")

        val dropdownAdapter = android.widget.ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            statusOptions
        )
        binding.actStatus.setAdapter(dropdownAdapter)

        binding.actStatus.setOnItemClickListener { _, _, position, _ ->
            val status = statusOptions[position]
            viewModel.onStatusChange(status)
        }

        binding.edtCatatan.doAfterTextChanged { text ->
            viewModel.onCatatanVerifikasiChange(text.toString())
        }

        binding.btnSubmit.setOnClickListener {
            viewModel.kirimHasilVerifikasi(permohonanId)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(viewModel.permohonan, viewModel.mahasiswa) { permohonan, mahasiswa ->
                        Pair(permohonan, mahasiswa)
                    }.collect { (permohonan, mahasiswa) ->
                        if (permohonan != null && mahasiswa != null) {
                            binding.progressLoading.isVisible = false
                            binding.textError.isVisible = false
                            binding.layoutContent.isVisible = true
                            bindPermohonanInfo(permohonan)
                            binding.textMhsName.text = mahasiswa.nama
                            binding.textMhsNim.text = "NIM: ${mahasiswa.nim}"

                            binding.cardVerifikasiForm.isVisible =
                                permohonan.status == StatusPermohonan.DIAJUKAN ||
                                permohonan.status == StatusPermohonan.SEDANG_DIVERIFIKASI
                        } else {
                            binding.progressLoading.isVisible = true
                            binding.layoutContent.isVisible = false
                        }
                    }
                }

                launch {
                    viewModel.berkasList.collect { list ->
                        adapter.submitList(list)
                        binding.textEmptyBerkas.isVisible = list.isEmpty()
                        binding.rvBerkas.isVisible = list.isNotEmpty()

                        val allVerified = list.isNotEmpty() && list.all { it.statusVerifikasi != StatusVerifikasi.MENUNGGU }
                        binding.btnSubmit.isEnabled = allVerified
                        binding.btnSubmit.alpha = if (allVerified) 1.0f else 0.5f

                        val btnColor = if (allVerified) R.color.navy else R.color.grey_disabled
                        binding.btnSubmit.backgroundTintList = ContextCompat.getColorStateList(requireContext(), btnColor)
                    }
                }

                launch {
                    viewModel.selectedStatus.collect { status ->
                        val options = arrayOf("setuju", "revisi", "tolak")
                        val index = options.indexOf(status)
                        if (index != -1) {
                            binding.actStatus.setText(options[index], false)
                        } else {
                            binding.actStatus.setText("", false)
                        }
                    }
                }

                launch {
                    viewModel.isSubmitting.collect { isSubmitting ->
                        binding.progressSubmitting.isVisible = isSubmitting
                        binding.btnSubmit.isVisible = !isSubmitting
                        binding.tilStatus.isEnabled = !isSubmitting
                        binding.edtCatatan.isEnabled = !isSubmitting
                    }
                }

                launch {
                    viewModel.isSuccess.collect { isSuccess ->
                        if (isSuccess) {
                            viewModel.onSuccessHandled()
                            if (isAdded) {
                                Toast.makeText(requireContext(), "Hasil verifikasi berhasil dikirim", Toast.LENGTH_SHORT).show()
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

    private fun bindPermohonanInfo(permohonan: PermohonanKP) {
        binding.textValJenisKp.text = when (permohonan.jenis) {
            JenisKP.REGULER -> "KP Reguler"
            JenisKP.KONVERSI -> "Konversi"
        }
        binding.textValNamaMitra.text = permohonan.namaMitra
        binding.textValAlamatMitra.text = permohonan.alamatMitra
        binding.textValPeriode.text = "${permohonan.periode.mulai} - ${permohonan.periode.selesai}"
        binding.textValSks.text = "${permohonan.jumlahSks} SKS"
    }

}


