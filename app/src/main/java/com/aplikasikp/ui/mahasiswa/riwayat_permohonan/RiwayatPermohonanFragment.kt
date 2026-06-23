package com.aplikasikp.ui.mahasiswa.riwayat_permohonan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentRiwayatPermohonanBinding
import com.aplikasikp.databinding.ItemRiwayatPermohonanBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.mahasiswa.riwayat_permohonan.RiwayatPermohonanViewModel
import com.aplikasikp.domain.model.enums.JenisKP
import com.aplikasikp.domain.model.PeriodeKP
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.coroutines.launch

class RiwayatPermohonanFragment : BaseFragment<FragmentRiwayatPermohonanBinding>(FragmentRiwayatPermohonanBinding::inflate) {

    private val viewModel: RiwayatPermohonanViewModel by viewModel()
    private lateinit var adapter: RiwayatPermohonanAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupRecyclerView()
        observeUiState()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupRecyclerView() {
        adapter = RiwayatPermohonanAdapter { permohonan ->
            val bundle = Bundle().apply { putString("permohonanId", permohonan.id) }
            findNavController().navigate(R.id.detail_riwayat_mahasiswa, bundle)
        }
        binding.rvRiwayat.adapter = adapter
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.permohonanList.collect { list ->
                    if (list.isEmpty()) {
                        binding.layoutEmpty.isVisible = true
                        binding.rvRiwayat.isVisible = false
                    } else {
                        binding.layoutEmpty.isVisible = false
                        binding.rvRiwayat.isVisible = true
                        adapter.submitList(list)
                    }
                }
            }
        }
    }}
