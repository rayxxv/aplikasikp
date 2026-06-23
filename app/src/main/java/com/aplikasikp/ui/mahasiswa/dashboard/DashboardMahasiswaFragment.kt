package com.aplikasikp.ui.mahasiswa.dashboard

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentDashboardMahasiswaBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.main.BottomNavViewModel
import com.aplikasikp.ui.mahasiswa.dashboard.DashboardMahasiswaViewModel
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DashboardMahasiswaFragment : BaseFragment<FragmentDashboardMahasiswaBinding>(FragmentDashboardMahasiswaBinding::inflate) {

    private val viewModel: DashboardMahasiswaViewModel by activityViewModel()
    private val bottomNavViewModel: BottomNavViewModel by activityViewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupClickListeners()
        observeUiState()
    }

    private fun setupClickListeners() {
        binding.btnNotification.setOnClickListener {
            findNavController().navigate(R.id.action_main_fragment_to_notifikasi)
        }

        binding.cardStatus.setOnClickListener {
            bottomNavViewModel.selectTab(R.id.status_pendaftaran)
        }

        binding.btnMenuRiwayat.setOnClickListener {
            findNavController().navigate(R.id.action_main_fragment_to_riwayat_permohonan)
        }

        binding.btnMenuStatus.setOnClickListener {
            bottomNavViewModel.selectTab(R.id.status_pendaftaran)
        }

        binding.btnDownloadPdf.setOnClickListener {
            downloadPanduanPdf()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.currentUser.collect { user ->
                        binding.textName.text = user?.nama ?: "Mahasiswa"
                    }
                }

                launch {
                    viewModel.unreadCount.collect { count ->
                        if (count > 0) {
                            binding.textNotifBadge.text = count.toString()
                            binding.textNotifBadge.isVisible = true
                        } else {
                            binding.textNotifBadge.isVisible = false
                        }
                    }
                }

                launch {
                    viewModel.activePermohonan.collect { permohonan ->
                        val (statusText, statusDesc) = getStatusDisplay(permohonan)
                        binding.textStatusTitle.text = statusText
                        binding.textStatusDesc.text = statusDesc

                        val context = requireContext()
                        if (permohonan == null) {
                            binding.cardStatus.setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_default))
                            binding.textStatusLabel.setTextColor(ContextCompat.getColor(context, R.color.on_surface_variant))
                            binding.textStatusTitle.setTextColor(ContextCompat.getColor(context, R.color.on_surface))
                            binding.textStatusDesc.setTextColor(ContextCompat.getColor(context, R.color.on_surface_variant))
                        } else {
                            val bgColor = when (permohonan.status) {
                                StatusPermohonan.REVISI -> R.color.warning
                                StatusPermohonan.DITOLAK, StatusPermohonan.TIDAK_DISETUJUI -> R.color.error
                                StatusPermohonan.DIPLOTTING -> R.color.success
                                else -> R.color.primary
                            }
                            binding.cardStatus.setCardBackgroundColor(ContextCompat.getColor(context, bgColor))
                            val whiteColor = ContextCompat.getColor(context, android.R.color.white)
                            binding.textStatusLabel.setTextColor(whiteColor)
                            binding.textStatusTitle.setTextColor(whiteColor)
                            binding.textStatusDesc.setTextColor(whiteColor)
                        }

                        if (permohonan != null) {
                            binding.layoutProgress.isVisible = true
                            setupProgressTimeline(permohonan.status)
                        } else {
                            binding.layoutProgress.isVisible = false
                        }
                    }
                }
            }
        }
    }

    private fun setupProgressTimeline(status: StatusPermohonan) {
        val activeStep = when (status) {
            StatusPermohonan.DIAJUKAN -> 0
            StatusPermohonan.SEDANG_DIVERIFIKASI, StatusPermohonan.REVISI, StatusPermohonan.DITOLAK -> 1
            StatusPermohonan.SAH, StatusPermohonan.TIDAK_DISETUJUI -> 2
            StatusPermohonan.DIPLOTTING -> 3
        }

        val steps = listOf("Diajukan", "Verifikasi\nTendik", "Persetujuan\nKoordinator", "Selesai")
        binding.timelineSteps.removeAllViews()

        val inflater = LayoutInflater.from(requireContext())

        steps.forEachIndexed { index, stepLabel ->
            val stepView = inflater.inflate(R.layout.item_timeline_step, binding.timelineSteps, false)

            val textLabel = stepView.findViewById<TextView>(R.id.text_step_label)
            val dotIndicator = stepView.findViewById<View>(R.id.dot_indicator)
            val lineStart = stepView.findViewById<View>(R.id.line_start)
            val lineEnd = stepView.findViewById<View>(R.id.line_end)

            textLabel.text = stepLabel


            if (index == activeStep) {
                dotIndicator.setBackgroundResource(R.drawable.bg_dot_active)
                textLabel.setTypeface(null, android.graphics.Typeface.BOLD)
                textLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
            } else if (index < activeStep) {
                dotIndicator.setBackgroundResource(R.drawable.bg_dot_completed)
                textLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
            } else {
                dotIndicator.setBackgroundResource(R.drawable.bg_dot_inactive)
                textLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.outline))
            }


            lineStart.visibility = if (index > 0) View.VISIBLE else View.INVISIBLE
            lineEnd.visibility = if (index < steps.size - 1) View.VISIBLE else View.INVISIBLE

            if (index > 0) {
                lineStart.setBackgroundColor(
                    ContextCompat.getColor(
                        requireContext(),
                        if (index <= activeStep) R.color.primary else R.color.outline_variant
                    )
                )
            }

            if (index < steps.size - 1) {
                lineEnd.setBackgroundColor(
                    ContextCompat.getColor(
                        requireContext(),
                        if (index < activeStep) R.color.primary else R.color.outline_variant
                    )
                )
            }

            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            binding.timelineSteps.addView(stepView, params)
        }
    }

    private fun downloadPanduanPdf() {
        val ctx = requireContext()
        binding.btnDownloadPdf.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val fileName = "Panduan_KP_ITK_2025.pdf"

                val outFile = withContext(Dispatchers.IO) {
                    val file = File(ctx.cacheDir, fileName)
                    ctx.resources.openRawResource(R.raw.panduan_kp_2025).use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    file
                }
                val uri = FileProvider.getUriForFile(
                    ctx,
                    "${ctx.packageName}.fileprovider",
                    outFile
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
                Toast.makeText(ctx, "Panduan KP berhasil dibuka", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(ctx, "Gagal membuka panduan: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                binding.btnDownloadPdf.isEnabled = true
            }
        }
    }

    private fun getStatusDisplay(permohonan: PermohonanKP?): Pair<String, String> {
        if (permohonan == null) {
            return Pair("BELUM ADA PENGAJUAN", "Silakan lakukan pendaftaran KP terlebih dahulu")
        }
        return when (permohonan.status) {
            StatusPermohonan.DIAJUKAN -> Pair("DIAJUKAN", "Dokumen baru saja dikirim ke sistem")
            StatusPermohonan.SEDANG_DIVERIFIKASI -> Pair("MENUNGGU VERIFIKASI", "Dokumen sedang diperiksa oleh Tendik")
            StatusPermohonan.REVISI -> Pair("PERLU REVISI", "Ada dokumen yang harus diperbaiki")
            StatusPermohonan.DITOLAK -> Pair("DITOLAK", "Pengajuan ditolak oleh verifikator")
            StatusPermohonan.TIDAK_DISETUJUI -> Pair("TIDAK DISETUJUI", "Pengajuan tidak disetujui oleh Koordinator")
            StatusPermohonan.SAH -> Pair("DIVERIFIKASI", "Pendaftaran diverifikasi, menunggu plotting pembimbing")
            StatusPermohonan.DIPLOTTING -> Pair("DISETUJUI", "Dosen Pembimbing Kerja Praktik telah ditentukan")
        }
    }
}
