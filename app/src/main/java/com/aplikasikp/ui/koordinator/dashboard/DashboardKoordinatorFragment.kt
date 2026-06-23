package com.aplikasikp.ui.koordinator.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentDashboardKoordinatorBinding
import com.aplikasikp.databinding.ItemQueuePermohonanBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.main.BottomNavViewModel
import com.aplikasikp.ui.koordinator.dashboard.DashboardKoordinatorViewModel
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.coroutines.launch

class DashboardKoordinatorFragment : BaseFragment<FragmentDashboardKoordinatorBinding>(FragmentDashboardKoordinatorBinding::inflate) {

    private val viewModel: DashboardKoordinatorViewModel by activityViewModel()
    private val bottomNavViewModel: BottomNavViewModel by activityViewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.swipeRefresh.setOnRefreshListener {
            viewLifecycleOwner.lifecycleScope.launch {
                kotlinx.coroutines.delay(1000)
                binding.swipeRefresh.isRefreshing = false
            }
        }

        setupClickListeners()
        observeUiState()
    }

    private fun setupClickListeners() {
        binding.btnNotification.setOnClickListener {
            findNavController().navigate(R.id.action_main_fragment_to_notifikasi)
        }

        binding.btnSeeAll.setOnClickListener {
            bottomNavViewModel.selectTab(R.id.daftar_permohonan_sah)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.currentUser.collect { user ->
                        binding.textName.text = user?.nama ?: "Koordinator"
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
                    viewModel.stats.collect { stats ->
                        binding.textStatTotal.text = stats.totalAktif.toString()
                        binding.textStatDisetujui.text = stats.disetujui.toString()
                        binding.textStatMenunggu.text = stats.menungguPersetujuan.toString()
                        binding.textStatDitolak.text = stats.ditolak.toString()
                    }
                }

                launch {
                    viewModel.statusUpdates.collect { updates ->
                        binding.layoutRecentUpdates.removeAllViews()
                        if (updates.isEmpty()) {
                            binding.textEmptyUpdates.isVisible = true
                            binding.btnSeeAll.isVisible = false
                        } else {
                            binding.textEmptyUpdates.isVisible = false
                            binding.btnSeeAll.isVisible = true
                            val inflater = LayoutInflater.from(requireContext())
                            updates.forEach { item ->
                                val itemBinding = ItemQueuePermohonanBinding.inflate(inflater, binding.layoutRecentUpdates, false)
                                bindUpdateItem(itemBinding, item)
                                binding.layoutRecentUpdates.addView(itemBinding.root)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun bindUpdateItem(itemBinding: ItemQueuePermohonanBinding, item: KoordinatorUpdateItem) {
        itemBinding.textMahasiswaName.text = item.mahasiswaNama
        itemBinding.textMahasiswaNim.text = "NIM: ${item.mahasiswaNim}"
        itemBinding.textTimeLabel.text = "Status: ${item.statusLabel}"


        itemBinding.chipStatus.text = when (item.status) {
            StatusPermohonan.DIAJUKAN -> "Diajukan"
            StatusPermohonan.SEDANG_DIVERIFIKASI -> "Sedang Diverifikasi"
            StatusPermohonan.REVISI -> "Revisi"
            StatusPermohonan.DITOLAK -> "Ditolak"
            StatusPermohonan.TIDAK_DISETUJUI -> "Tidak Disetujui"
            StatusPermohonan.SAH -> "Diverifikasi"
            StatusPermohonan.DIPLOTTING -> "Disetujui"
        }

        val (bgColor, textColor) = when (item.status) {
            StatusPermohonan.DIAJUKAN -> Pair(R.color.surface_variant, R.color.on_surface_variant)
            StatusPermohonan.SEDANG_DIVERIFIKASI -> Pair(R.color.primary_container, R.color.on_primary_container)
            StatusPermohonan.REVISI -> Pair(R.color.error_container, R.color.warning)
            StatusPermohonan.DITOLAK -> Pair(R.color.error_container, R.color.on_error_container)
            StatusPermohonan.TIDAK_DISETUJUI -> Pair(R.color.error_container, R.color.on_error_container)
            StatusPermohonan.SAH -> Pair(R.color.surface_variant, R.color.outline)
            StatusPermohonan.DIPLOTTING -> Pair(R.color.card_success, R.color.success)
        }
        itemBinding.chipStatus.backgroundTintList = ContextCompat.getColorStateList(requireContext(), bgColor)
        itemBinding.chipStatus.setTextColor(ContextCompat.getColor(requireContext(), textColor))

        itemBinding.root.setOnClickListener {
            val bundle = Bundle().apply { putString("permohonanId", item.permohonanId) }
            val destinationId = if (item.status == StatusPermohonan.SAH) {
                R.id.action_main_fragment_to_plotting_dosbing
            } else {
                R.id.action_main_fragment_to_detail_plotting
            }
            findNavController().navigate(destinationId, bundle)
        }
    }
}

