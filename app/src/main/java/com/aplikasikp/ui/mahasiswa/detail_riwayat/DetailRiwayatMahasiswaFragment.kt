package com.aplikasikp.ui.mahasiswa.detail_riwayat

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentDetailRiwayatMahasiswaBinding
import com.aplikasikp.databinding.ItemBerkasBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.mahasiswa.detail_riwayat.DetailRiwayatMahasiswaViewModel
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class DetailRiwayatMahasiswaFragment : BaseFragment<FragmentDetailRiwayatMahasiswaBinding>(FragmentDetailRiwayatMahasiswaBinding::inflate) {

    private val viewModel: DetailRiwayatMahasiswaViewModel by viewModel()
    private lateinit var adapter: DetailRiwayatBerkasAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val permohonanId = arguments?.getString("permohonanId") ?: return

        setupToolbar()
        setupRecyclerView(permohonanId)
        observeUiState()

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        viewModel.loadPermohonan(permohonanId)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupRecyclerView(permohonanId: String) {
        adapter = DetailRiwayatBerkasAdapter { berkas ->
            val bundle = Bundle().apply {
                putString("permohonanId", permohonanId)
                putString("berkasId", berkas.id)
            }
            findNavController().navigate(R.id.detail_pengajuan, bundle)
        }
        binding.rvBerkas.adapter = adapter
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(viewModel.permohonan, viewModel.mahasiswa) { permohonan, mahasiswa ->
                        Pair(permohonan, mahasiswa)
                    }.collect { (permohonan, mahasiswa) ->
                        if (permohonan != null && mahasiswa != null) {
                            binding.layoutContent.isVisible = true
                            bindPermohonanInfo(permohonan)
                            binding.textMhsName.text = mahasiswa.nama
                            binding.textMhsNim.text = "NIM: ${mahasiswa.nim}"


                            val isRevisiOrDitolak = permohonan.status == com.aplikasikp.domain.model.enums.StatusPermohonan.REVISI ||
                                    permohonan.status == com.aplikasikp.domain.model.enums.StatusPermohonan.DITOLAK ||
                                    permohonan.status == com.aplikasikp.domain.model.enums.StatusPermohonan.TIDAK_DISETUJUI
                            val catatan = permohonan.catatanRevisi
                            if (isRevisiOrDitolak && !catatan.isNullOrBlank()) {
                                binding.cardCatatanRevisi.isVisible = true
                                binding.textCatatanRevisi.text = catatan
                            } else {
                                binding.cardCatatanRevisi.isVisible = false
                            }
                        } else {
                            binding.layoutContent.isVisible = false
                        }
                    }
                }

                launch {
                    viewModel.berkasList.collect { list ->
                        adapter.submitList(list)
                        binding.textEmptyBerkas.isVisible = list.isEmpty()
                        binding.rvBerkas.isVisible = list.isNotEmpty()
                    }
                }

                launch {
                    viewModel.dosenPembimbingNama.collect { name ->
                        binding.textValDosbing.text = name
                    }
                }

                launch {
                    viewModel.errorMessage.collect { error ->
                        if (error != null) {
                            binding.textError.isVisible = true
                            binding.textError.text = error
                            binding.layoutContent.isVisible = false
                            binding.progressLoading.isVisible = false
                        }
                    }
                }

                launch {
                    viewModel.isLoading.collect { isLoading ->
                        binding.progressLoading.isVisible = isLoading
                        if (isLoading) {
                            binding.layoutContent.isVisible = false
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
        binding.textValTglMulai.text = permohonan.periode.mulai.toString()
        binding.textValTglSelesai.text = permohonan.periode.selesai.toString()
        binding.textValSks.text = "${permohonan.jumlahSks} SKS"
    }}

