package com.aplikasikp.ui.notifikasi

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.androidx.viewmodel.ext.android.activityViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.ui.notifikasi.NotifikasiViewModel
import com.aplikasikp.ui.main.BottomNavViewModel
import com.aplikasikp.databinding.FragmentNotifikasiBinding
import com.aplikasikp.databinding.ItemNotificationBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.domain.model.Notifikasi
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class NotifikasiFragment : BaseFragment<FragmentNotifikasiBinding>(FragmentNotifikasiBinding::inflate) {

    private val viewModel: NotifikasiViewModel by viewModel()
    private val bottomNavViewModel: BottomNavViewModel by activityViewModel()
    private lateinit var adapter: NotifikasiAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.clearUnreadBadge()
        setupToolbar()
        setupRecyclerView()
        observeUiState()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
        binding.toolbar.inflateMenu(R.menu.menu_notifikasi)
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_read_all) {
                viewModel.markAllAsRead()
                true
            } else {
                false
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = NotifikasiAdapter { notif ->
            viewModel.onNotifikasiTap(notif) { url ->
                handleDeepLink(url)
            }
        }
        binding.rvNotifikasi.adapter = adapter
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.notifikasiList.collect { list ->
                    if (list.isEmpty()) {
                        binding.layoutEmpty.isVisible = true
                        binding.rvNotifikasi.isVisible = false
                    } else {
                        binding.layoutEmpty.isVisible = false
                        binding.rvNotifikasi.isVisible = true
                        adapter.submitList(list)
                    }
                }
            }
        }
    }

    private fun handleDeepLink(url: String) {
        try {
            val uri = Uri.parse(url)
            if (uri.scheme == "kpapp") {
                val host = uri.host
                val pathSegments = uri.pathSegments
                val id = pathSegments.firstOrNull()

                when (host) {
                    "detail-pengajuan" -> {
                        if (id != null) {
                            val berkasId = pathSegments.getOrNull(1)
                            if (berkasId != null) {
                                val bundle = Bundle().apply {
                                    putString("permohonanId", id)
                                    putString("berkasId", berkasId)
                                }
                                findNavController().navigate(R.id.detail_pengajuan, bundle)
                            } else {
                                bottomNavViewModel.selectTab(R.id.status_pendaftaran)
                                findNavController().popBackStack(R.id.main_fragment, false)
                            }
                        }
                    }
                    "detail-verifikasi" -> {
                        if (id != null) {
                            val bundle = Bundle().apply { putString("permohonanId", id) }
                            findNavController().navigate(R.id.detail_verifikasi, bundle)
                        }
                    }
                    "detail-plotting" -> {
                        if (id != null) {
                            val bundle = Bundle().apply { putString("permohonanId", id) }
                            findNavController().navigate(R.id.detail_plotting, bundle)
                        }
                    }
                    "detail-riwayat-mahasiswa" -> {
                        if (id != null) {
                            val bundle = Bundle().apply { putString("permohonanId", id) }
                            findNavController().navigate(R.id.detail_riwayat_mahasiswa, bundle)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

}
