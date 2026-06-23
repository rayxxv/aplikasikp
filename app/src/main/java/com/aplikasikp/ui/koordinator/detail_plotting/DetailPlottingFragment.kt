package com.aplikasikp.ui.koordinator.detail_plotting

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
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
import com.aplikasikp.databinding.FragmentDetailPlottingBinding
import com.aplikasikp.databinding.ItemBerkasBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.koordinator.detail_plotting.DetailPlottingViewModel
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

class DetailPlottingFragment : BaseFragment<FragmentDetailPlottingBinding>(FragmentDetailPlottingBinding::inflate) {

    private val viewModel: DetailPlottingViewModel by viewModel()
    private lateinit var adapter: DetailPlottingBerkasAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val permohonanId = arguments?.getString("permohonanId") ?: return

        setupToolbar()
        setupRecyclerView()
        observeUiState()

        viewModel.loadPermohonan(permohonanId)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupRecyclerView() {
        adapter = DetailPlottingBerkasAdapter { berkas ->
            try {
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(android.net.Uri.parse(berkas.downloadUrl), if (berkas.mime.contains("pdf", ignoreCase = true)) "application/pdf" else berkas.mime)
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } catch (e: Exception) {
                try {
                    val browserIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(berkas.downloadUrl))
                    startActivity(browserIntent)
                } catch (e2: Exception) {
                    Toast.makeText(requireContext(), "Tidak dapat membuka berkas", Toast.LENGTH_SHORT).show()
                }
            }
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
                        binding.textValDosbingUtama.text = name
                    }
                }

                launch {
                    viewModel.dosenUsulanNama.collect { name ->
                        binding.textValDosenUsulan.text = if (name.isNotBlank()) name else "-"
                    }
                }


                launch {
                    viewModel.isLoading.collect { isLoading ->
                        binding.progressLoading.isVisible = isLoading
                    }
                }

                launch {
                    viewModel.errorMessage.collect { error ->
                        if (error != null) {
                            binding.textError.text = error
                            binding.textError.isVisible = true
                            binding.layoutContent.isVisible = false
                        } else {
                            binding.textError.isVisible = false
                        }
                    }
                }
            }
        }
    }

    private fun bindPermohonanInfo(permohonan: PermohonanKP) {
        val isKonversi = permohonan.jenis == JenisKP.KONVERSI
        binding.layoutDosenUsulan.isVisible = isKonversi

        binding.textValJenisKp.text = when (permohonan.jenis) {
            JenisKP.REGULER -> "KP Reguler"
            JenisKP.KONVERSI -> "Konversi"
        }
        binding.textValNamaMitra.text = permohonan.namaMitra
        binding.textValAlamatMitra.text = permohonan.alamatMitra
        binding.textValPeriode.text = "${permohonan.periode.mulai} – ${permohonan.periode.selesai}"

        val plottingDate = permohonan.plotting?.plottedAt
        if (plottingDate != null) {
            binding.textValTanggalPlotting.text = formatInstantDate(plottingDate)
        } else {
            binding.textValTanggalPlotting.text = "-"
        }
    }

    private fun formatInstantDate(instant: Instant): String {
        val local = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        return "%02d/%02d/%04d %02d:%02d".format(local.dayOfMonth, local.monthNumber, local.year, local.hour, local.minute)
    }}

