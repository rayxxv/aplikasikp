package com.aplikasikp.ui.admin.dashboard

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentDashboardAdminBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.admin.dashboard.DashboardAdminViewModel
import kotlinx.coroutines.launch

class DashboardAdminFragment : BaseFragment<FragmentDashboardAdminBinding>(FragmentDashboardAdminBinding::inflate) {

    private val viewModel: DashboardAdminViewModel by viewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupClickListeners()
        observeUiState()
    }

    private fun setupClickListeners() {
        binding.btnNotification.setOnClickListener {
            findNavController().navigate(R.id.action_main_fragment_to_notifikasi)
        }

        binding.btnTambahMahasiswa.setOnClickListener {
            findNavController().navigate(R.id.action_main_fragment_to_tambah_mahasiswa)
        }

        binding.btnTambahDosen.setOnClickListener {
            findNavController().navigate(R.id.action_main_fragment_to_tambah_dosen)
        }

        binding.btnTambahTendik.setOnClickListener {
            findNavController().navigate(R.id.action_main_fragment_to_tambah_tendik)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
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
                        binding.textStatTotalUsers.text = stats.totalUsers.toString()
                        binding.textStatDosenAktif.text = stats.dosenAktif.toString()
                    }
                }
            }
        }
    }
}