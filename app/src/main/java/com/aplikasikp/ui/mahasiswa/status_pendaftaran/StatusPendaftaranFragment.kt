package com.aplikasikp.ui.mahasiswa.status_pendaftaran

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentStatusPendaftaranBinding
import com.aplikasikp.databinding.ItemBerkasBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.mahasiswa.status_pendaftaran.StatusPendaftaranViewModel
import com.aplikasikp.ui.main.BottomNavViewModel
import com.aplikasikp.domain.model.BerkasMetadata
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.enums.KategoriBerkas
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import com.aplikasikp.domain.model.enums.StatusVerifikasi
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class StatusPendaftaranFragment : BaseFragment<FragmentStatusPendaftaranBinding>(FragmentStatusPendaftaranBinding::inflate) {

    private val viewModel: StatusPendaftaranViewModel by activityViewModel()
    private val bottomNavViewModel: BottomNavViewModel by activityViewModel()
    private lateinit var adapter: StatusPendaftaranBerkasAdapter
    private lateinit var riwayatAdapter: StatusPendaftaranRiwayatAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupClickListeners()
        observeUiState()
    }

    private fun setupRecyclerView() {
        adapter = StatusPendaftaranBerkasAdapter { berkas ->
            viewModel.activePermohonan.value?.let { permohonan ->
                val bundle = Bundle().apply {
                    putString("permohonanId", permohonan.id)
                    putString("berkasId", berkas.id)
                }
                findNavController().navigate(R.id.action_main_fragment_to_detail_pengajuan, bundle)
            }
        }
        binding.rvBerkas.adapter = adapter

        riwayatAdapter = StatusPendaftaranRiwayatAdapter { permohonan ->
            val bundle = Bundle().apply { putString("permohonanId", permohonan.id) }
            findNavController().navigate(R.id.action_main_fragment_to_detail_riwayat_mahasiswa, bundle)
        }
        binding.rvRiwayat.adapter = riwayatAdapter
    }

    private fun setupClickListeners() {
        binding.btnResubmit.setOnClickListener {
            val status = viewModel.activePermohonan.value?.status
            if (status == StatusPermohonan.DITOLAK || status == StatusPermohonan.TIDAK_DISETUJUI) {
                bottomNavViewModel.selectTab(R.id.pendaftaran_kp)
            } else {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Konfirmasi Perbaikan")
                    .setMessage("Apakah Anda yakin ingin mengirimkan perbaikan permohonan KP ini?")
                    .setPositiveButton("Ya") { _, _ ->
                        viewModel.resubmitPermohonan()
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }
        binding.cardInfo.setOnClickListener {
            viewModel.activePermohonan.value?.let { permohonan ->
                val bundle = Bundle().apply {
                    putString("permohonanId", permohonan.id)
                }
                findNavController().navigate(R.id.action_main_fragment_to_detail_riwayat_mahasiswa, bundle)
            }
        }
        binding.btnLihatDetail.setOnClickListener {
            viewModel.activePermohonan.value?.let { permohonan ->
                val bundle = Bundle().apply {
                    putString("permohonanId", permohonan.id)
                }
                findNavController().navigate(R.id.action_main_fragment_to_detail_riwayat_mahasiswa, bundle)
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(
                        viewModel.activePermohonan,
                        viewModel.riwayatPermohonanList
                    ) { active, riwayat ->
                        Pair(active, riwayat)
                    }.collect { (active, riwayat) ->
                        if (active == null && riwayat.isEmpty()) {
                            binding.layoutEmpty.isVisible = true
                            binding.layoutContent.isVisible = false
                        } else {
                            binding.layoutEmpty.isVisible = false
                            binding.layoutContent.isVisible = true

                            val hasActive = active != null
                            binding.layoutActivePermohonan.isVisible = hasActive
                            binding.cardNoActiveKp.isVisible = !hasActive

                            if (active != null) {
                                bindPermohonanInfo(active)
                            }
                        }
                    }
                }

                launch {

                    combine(
                        viewModel.berkasList,
                        viewModel.activePermohonan
                    ) { berkas, active ->
                        val isRevisiOrDitolak = active?.status == StatusPermohonan.REVISI ||
                            active?.status == StatusPermohonan.DITOLAK ||
                            active?.status == StatusPermohonan.TIDAK_DISETUJUI
                        Pair(berkas, isRevisiOrDitolak)
                    }.collect { (berkas, isRevisiOrDitolak) ->
                        adapter.submitList(berkas, isRevisiOrDitolak)
                        binding.textEmptyBerkas.isVisible = berkas.isEmpty()
                        binding.rvBerkas.isVisible = berkas.isNotEmpty()
                    }
                }

                launch {
                    viewModel.riwayatPermohonanList.collect { list ->
                        riwayatAdapter.submitList(list)
                        val hasHistory = list.isNotEmpty()
                        binding.viewDividerRiwayat.isVisible = hasHistory
                        binding.textRiwayatHeader.isVisible = hasHistory
                        binding.rvRiwayat.isVisible = hasHistory
                    }
                }

                launch {
                    viewModel.dosenPembimbingNama.collect { nama ->
                        binding.textDosenPembimbing.text = nama
                    }
                }

                launch {

                    combine(
                        viewModel.isResubmitting,
                        viewModel.activePermohonan
                    ) { isResubmitting, active ->
                        Pair(isResubmitting, active?.status)
                    }.collect { (isResubmitting, status) ->
                        binding.cardResubmitLoading.isVisible = isResubmitting
                        binding.btnResubmit.isVisible = !isResubmitting &&
                            (status == StatusPermohonan.REVISI ||
                             status == StatusPermohonan.DITOLAK ||
                             status == StatusPermohonan.TIDAK_DISETUJUI)
                    }
                }

                launch {
                    viewModel.resubmitError.collect { error ->
                        binding.textResubmitError.isVisible = error != null
                        binding.textResubmitError.text = error ?: ""
                    }
                }
            }
        }
    }

    private fun bindPermohonanInfo(permohonan: PermohonanKP) {
        binding.textMitraName.text = permohonan.namaMitra
        binding.textPeriodeKp.text = "${permohonan.periode.mulai} - ${permohonan.periode.selesai}"
        binding.textLastUpdated.text = "Terakhir diperbarui: ${formatInstant(permohonan.updatedAt)}"


        val context = requireContext()
        val headerBgColor: Int
        val headerIconRes: Int
        val headerTitle: String
        val headerDesc: String

        when (permohonan.status) {
            StatusPermohonan.REVISI -> {
                headerBgColor = R.color.warning
                headerIconRes = R.drawable.ic_warning_circle
                headerTitle = "Revisi"
                headerDesc = "Pengajuan Kerja Praktik Anda perlu diperbaiki"
            }
            StatusPermohonan.DITOLAK -> {
                headerBgColor = R.color.error
                headerIconRes = R.drawable.ic_cancel_circle
                headerTitle = "Ditolak / Tidak Lolos Verifikasi"
                headerDesc = "Pengajuan Kerja Praktik Anda tidak Diterima"
            }
            StatusPermohonan.TIDAK_DISETUJUI -> {
                headerBgColor = R.color.error
                headerIconRes = R.drawable.ic_cancel_circle
                headerTitle = "Tidak Disetujui"
                headerDesc = "Pengajuan Kerja Praktik Anda tidak disetujui oleh Koordinator"
            }
            StatusPermohonan.DIPLOTTING -> {
                headerBgColor = R.color.success
                headerIconRes = R.drawable.ic_check_circle
                headerTitle = "Diterima / Lolos Verifikasi"
                headerDesc = "Pengajuan Kerja Praktik Anda telah disetujui."
            }
            StatusPermohonan.SAH -> {
                headerBgColor = R.color.primary
                headerIconRes = R.drawable.ic_check_circle
                headerTitle = "Diverifikasi / Lolos Verifikasi Tendik"
                headerDesc = "Pengajuan Kerja Praktik Anda telah diverifikasi oleh Tendik."
            }
            else -> {
                headerBgColor = R.color.primary
                headerIconRes = R.drawable.ic_history
                headerTitle = "Dalam Proses Verifikasi"
                headerDesc = "Dokumen pengajuan Anda sedang diperiksa oleh pihak terkait."
            }
        }

        binding.cardStatusHeader.setCardBackgroundColor(ContextCompat.getColor(context, headerBgColor))
        binding.imgStatusIcon.setImageResource(headerIconRes)
        binding.textStatusTitle.text = headerTitle
        binding.textStatusDesc.text = headerDesc


        when (permohonan.status) {
            StatusPermohonan.REVISI -> {
                binding.cardAlasanKeterangan.isVisible = true
                binding.textAlasanTitle.text = "Alasan Revisi"
                binding.textAlasanContent.text = permohonan.catatanRevisi ?: "Surat/berkas kurang lengkap."
            }
            StatusPermohonan.DITOLAK -> {
                binding.cardAlasanKeterangan.isVisible = true
                binding.textAlasanTitle.text = "Alasan Penolakan"
                binding.textAlasanContent.text = permohonan.catatanRevisi ?: "Tidak memenuhi ketentuan."
            }
            StatusPermohonan.TIDAK_DISETUJUI -> {
                binding.cardAlasanKeterangan.isVisible = true
                binding.textAlasanTitle.text = "Alasan Penolakan Koordinator"
                binding.textAlasanContent.text = permohonan.catatanRevisi ?: "Tidak memenuhi ketentuan."
            }
            StatusPermohonan.DIPLOTTING -> {
                binding.cardAlasanKeterangan.isVisible = true
                binding.textAlasanTitle.text = "Informasi"
                binding.textAlasanContent.text = "Selamat! Pengajuan Kerja Praktik Anda telah disetujui oleh Koordinator KP. Silakan melanjutkan ke tahap berikutnya untuk administrasi."
            }
            StatusPermohonan.SAH -> {
                binding.cardAlasanKeterangan.isVisible = true
                binding.textAlasanTitle.text = "Informasi"
                binding.textAlasanContent.text = "Pendaftaran Anda telah diverifikasi oleh Tendik. Menunggu penetapan Dosen Pembimbing oleh Koordinator KP."
            }
            else -> {
                binding.cardAlasanKeterangan.isVisible = false
            }
        }


        val isRevisiOrDitolak = permohonan.status == StatusPermohonan.REVISI || permohonan.status == StatusPermohonan.DITOLAK || permohonan.status == StatusPermohonan.TIDAK_DISETUJUI
        binding.btnResubmit.isVisible = isRevisiOrDitolak
        if (permohonan.status == StatusPermohonan.DITOLAK || permohonan.status == StatusPermohonan.TIDAK_DISETUJUI) {
            binding.btnResubmit.text = "Ajukan Pendaftaran Ulang"
        } else {
            binding.btnResubmit.text = "Perbaiki"
        }
    }

    private fun setStatusChip(textView: android.widget.TextView, status: StatusPermohonan) {
        textView.text = when (status) {
            StatusPermohonan.DIAJUKAN -> "Diajukan"
            StatusPermohonan.SEDANG_DIVERIFIKASI -> "Sedang Diverifikasi"
            StatusPermohonan.REVISI -> "Revisi"
            StatusPermohonan.DITOLAK -> "Ditolak"
            StatusPermohonan.TIDAK_DISETUJUI -> "Tidak Disetujui"
            StatusPermohonan.SAH -> "Diverifikasi"
            StatusPermohonan.DIPLOTTING -> "Disetujui"
        }
        val (bgColor, textColor) = when (status) {
            StatusPermohonan.DIAJUKAN -> Pair(R.color.surface_variant, R.color.on_surface_variant)
            StatusPermohonan.SEDANG_DIVERIFIKASI -> Pair(R.color.primary_container, R.color.on_primary_container)
            StatusPermohonan.REVISI -> Pair(R.color.error_container, R.color.warning)
            StatusPermohonan.DITOLAK -> Pair(R.color.error_container, R.color.on_error_container)
            StatusPermohonan.TIDAK_DISETUJUI -> Pair(R.color.error_container, R.color.on_error_container)
            StatusPermohonan.SAH -> Pair(R.color.surface_variant, R.color.outline)
            StatusPermohonan.DIPLOTTING -> Pair(R.color.card_success, R.color.success)
        }
        textView.backgroundTintList = ContextCompat.getColorStateList(requireContext(), bgColor)
        textView.setTextColor(ContextCompat.getColor(requireContext(), textColor))
    }

    private fun formatInstant(instant: Instant): String {
        val localDateTime = instant.toLocalDateTime(TimeZone.of("Asia/Jakarta"))
        return "%02d/%02d/%04d %02d:%02d".format(
            localDateTime.dayOfMonth,
            localDateTime.monthNumber,
            localDateTime.year,
            localDateTime.hour,
            localDateTime.minute,
        )
    }

}

