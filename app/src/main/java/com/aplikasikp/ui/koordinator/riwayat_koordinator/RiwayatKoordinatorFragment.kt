package com.aplikasikp.ui.koordinator.riwayat_koordinator

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import kotlinx.coroutines.flow.combine
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentRiwayatKoordinatorBinding
import com.aplikasikp.databinding.ItemQueuePermohonanBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.koordinator.riwayat_koordinator.RiwayatKoordinatorViewModel
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class RiwayatKoordinatorFragment : BaseFragment<FragmentRiwayatKoordinatorBinding>(FragmentRiwayatKoordinatorBinding::inflate) {

    private val viewModel: RiwayatKoordinatorViewModel by viewModel()
    private lateinit var adapter: RiwayatKoordinatorAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.swipeRefresh.setOnRefreshListener {
            viewLifecycleOwner.lifecycleScope.launch {
                kotlinx.coroutines.delay(1000)
                binding.swipeRefresh.isRefreshing = false
            }
        }

        setupSearchInput()
        setupFilterChips()
        setupSortButton()
        setupRecyclerView()
        observeUiState()
    }

    private fun setupSearchInput() {
        binding.edtSearch.doAfterTextChanged { text ->
            viewModel.onSearchQueryChange(text.toString())
        }
    }

    private fun setupFilterChips() {
        binding.chipGroupStatus.setOnCheckedStateChangeListener { group, checkedIds ->
            val filter = when (checkedIds.firstOrNull()) {
                R.id.chip_diplotting -> "Disetujui"
                R.id.chip_tidak_disetujui -> "Tidak Disetujui"
                else -> "Semua"
            }
            viewModel.onFilterChange(filter)
        }
    }

    private fun setupSortButton() {
        binding.btnSort.setOnClickListener {
            viewModel.toggleSortOrder()
            val label = if (viewModel.sortAscending.value) "Terlama dulu" else "Terbaru dulu"
            Toast.makeText(requireContext(), "Urutan: $label", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupRecyclerView() {
        adapter = RiwayatKoordinatorAdapter { permohonan ->
            val bundle = Bundle().apply { putString("permohonanId", permohonan.id) }
            findNavController().navigate(R.id.action_main_fragment_to_detail_plotting, bundle)
        }
        binding.rvRiwayat.adapter = adapter
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {

                    combine(
                        viewModel.riwayatList,
                        viewModel.mahasiswaMap
                    ) { list, mhsMap -> Pair(list, mhsMap) }
                        .collect { (list, mhsMap) ->
                            if (list.isEmpty()) {
                                binding.layoutEmpty.isVisible = true
                                binding.rvRiwayat.isVisible = false
                            } else {
                                binding.layoutEmpty.isVisible = false
                                binding.rvRiwayat.isVisible = true
                                adapter.submitList(list, mhsMap)
                            }
                        }
                }

                launch {
                    viewModel.sortAscending.collect { ascending ->
                        val tintColor = if (ascending) R.color.outline else R.color.primary
                        binding.btnSort.imageTintList = ContextCompat.getColorStateList(requireContext(), tintColor)
                    }
                }
            }
        }
    }}

