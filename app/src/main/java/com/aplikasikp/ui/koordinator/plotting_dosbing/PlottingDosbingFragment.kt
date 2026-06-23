package com.aplikasikp.ui.koordinator.plotting_dosbing

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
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
import com.aplikasikp.databinding.FragmentPlottingDosbingBinding
import com.aplikasikp.databinding.ItemBerkasBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.koordinator.plotting_dosbing.PlottingDosbingViewModel
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import kotlinx.coroutines.launch

class PlottingDosbingFragment : BaseFragment<FragmentPlottingDosbingBinding>(FragmentPlottingDosbingBinding::inflate) {

    private val viewModel: PlottingDosbingViewModel by viewModel()
    private lateinit var adapter: PlottingDosbingBerkasAdapter
    private var isDropdownsInitialized = false
    private var currentDosenList: List<Dosen> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val permohonanId = arguments?.getString("permohonanId") ?: return

        setupToolbar()
        setupRecyclerView()
        setupInputListeners(permohonanId)
        observeUiState()

        viewModel.loadPermohonan(permohonanId)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupRecyclerView() {
        adapter = PlottingDosbingBerkasAdapter { berkas ->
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

    private fun setupInputListeners(permohonanId: String) {
        binding.btnSubmit.setOnClickListener {
            viewModel.onSimpanClick(permohonanId)
        }
        binding.btnReject.setOnClickListener {
            showRejectionDialog(permohonanId)
        }
    }

    private fun showRejectionDialog(permohonanId: String) {
        val context = requireContext()
        val input = android.widget.EditText(context).apply {
            hint = "Masukkan alasan penolakan"
        }


        val container = android.widget.FrameLayout(context).apply {
            val params = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = resources.getDimensionPixelSize(R.dimen.spacing_l)
                rightMargin = resources.getDimensionPixelSize(R.dimen.spacing_l)
                topMargin = resources.getDimensionPixelSize(R.dimen.spacing_l)
                bottomMargin = resources.getDimensionPixelSize(R.dimen.spacing_l)
            }
            addView(input, params)
        }

        android.app.AlertDialog.Builder(context)
            .setTitle("Tolak Pengajuan")
            .setMessage("Apakah Anda yakin ingin menolak pengajuan ini?")
            .setView(container)
            .setPositiveButton("Tolak") { _, _ ->
                val alasan = input.text.toString()
                if (alasan.isBlank()) {
                    Toast.makeText(context, "Alasan penolakan wajib diisi", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.tolakPermohonan(permohonanId, alasan)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        binding.progressLoading.isVisible = state.isLoading && state.permohonan == null
                        binding.progressSubmitting.isVisible = state.isLoading && state.permohonan != null
                        binding.btnSubmit.isVisible = !(state.isLoading && state.permohonan != null)
                        binding.btnReject.isVisible = !(state.isLoading && state.permohonan != null)

                        val isUtamaSelected = state.dosbingId.isNotEmpty()
                        binding.btnSubmit.isEnabled = isUtamaSelected && !state.isLoading
                        binding.btnSubmit.alpha = if (isUtamaSelected) 1.0f else 0.5f
                        val submitColor = if (isUtamaSelected) R.color.navy else R.color.grey_disabled
                        binding.btnSubmit.backgroundTintList = ContextCompat.getColorStateList(requireContext(), submitColor)

                        if (state.errorMessage != null && state.permohonan == null) {
                            binding.textError.text = state.errorMessage
                            binding.textError.isVisible = true
                            binding.layoutContent.isVisible = false
                        } else {
                            binding.textError.isVisible = false
                        }

                        if (state.permohonan != null) {
                            binding.layoutContent.isVisible = true
                            bindPermohonanInfo(state.permohonan)
                            binding.textMhsName.text = state.mahasiswa?.nama ?: "Mahasiswa"
                            binding.textMhsNim.text = "NIM: ${state.mahasiswa?.nim ?: state.permohonan.mahasiswaId}"
                            adapter.submitList(state.berkasList)
                            binding.textEmptyBerkas.isVisible = state.berkasList.isEmpty()
                            binding.rvBerkas.isVisible = state.berkasList.isNotEmpty()

                            val isKonversi = state.permohonan.jenis == JenisKP.KONVERSI
                            binding.layoutDosenUsulan.isVisible = isKonversi
                            if (isKonversi) {
                                val proposedDosen = currentDosenList.find { it.id == state.permohonan.dosenPembimbingDiusulkanId }
                                binding.textValDosenUsulan.text = proposedDosen?.let { "${it.nama} (NIP. ${it.nip})" } ?: "-"
                            }

                            if (!isDropdownsInitialized && currentDosenList.isNotEmpty()) {
                                updateDropdownSelection()
                                isDropdownsInitialized = true
                            }
                        }

                        if (state.isSuccess) {
                            viewModel.onSuccessHandled()
                            if (isAdded) {
                                val msg = if (state.permohonan?.status == com.aplikasikp.domain.model.enums.StatusPermohonan.DITOLAK ||
                                    state.permohonan?.status == com.aplikasikp.domain.model.enums.StatusPermohonan.TIDAK_DISETUJUI) {
                                    "Pengajuan berhasil ditolak"
                                } else {
                                    "Plotting berhasil disimpan"
                                }
                                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                                findNavController().popBackStack()
                            }
                        }

                        if (state.errorMessage != null && state.permohonan != null) {
                            viewModel.onErrorConsumed()
                            Toast.makeText(requireContext(), state.errorMessage, Toast.LENGTH_LONG).show()
                        }
                    }
                }

                launch {
                    viewModel.dosenAktifList.collect { list ->
                        setupLecturerDropdowns(list)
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
    }

    private fun setupLecturerDropdowns(dosenList: List<Dosen>) {
        currentDosenList = dosenList


        val namesUtama = dosenList.map { "${it.nama} (NIP. ${it.nip})" }
        val adapterUtama = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, namesUtama)
        binding.actDosbingUtama.setAdapter(adapterUtama)
        binding.actDosbingUtama.setOnItemClickListener { _, _, position, _ ->
            val dosen = dosenList[position]
            viewModel.onDosbingSelected(dosen.id)
        }

        val state = viewModel.uiState.value
        val isKonversi = state.permohonan?.jenis == JenisKP.KONVERSI
        binding.layoutDosenUsulan.isVisible = isKonversi
        if (isKonversi) {
            val proposedDosen = dosenList.find { it.id == state.permohonan?.dosenPembimbingDiusulkanId }
            binding.textValDosenUsulan.text = proposedDosen?.let { "${it.nama} (NIP. ${it.nip})" } ?: "-"
        }

        if (state.permohonan != null && !isDropdownsInitialized) {
            updateDropdownSelection()
            isDropdownsInitialized = true
        }
    }

    private fun updateDropdownSelection() {
        val state = viewModel.uiState.value
        val dosenList = currentDosenList
        if (dosenList.isEmpty()) return

        val selectedUtama = dosenList.find { it.id == state.dosbingId }

        binding.actDosbingUtama.setText(selectedUtama?.let { "${it.nama} (NIP. ${it.nip})" } ?: "", false)
    }}



