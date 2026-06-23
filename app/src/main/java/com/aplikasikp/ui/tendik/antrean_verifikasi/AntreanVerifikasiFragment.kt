package com.aplikasikp.ui.tendik.antrean_verifikasi

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentAntreanVerifikasiBinding
import com.aplikasikp.databinding.ItemQueuePermohonanBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.tendik.antrean_verifikasi.AntreanVerifikasiViewModel
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.PermohonanKP
import com.aplikasikp.domain.model.enums.StatusPermohonan
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class AntreanVerifikasiFragment : BaseFragment<FragmentAntreanVerifikasiBinding>(FragmentAntreanVerifikasiBinding::inflate) {

    private val viewModel: AntreanVerifikasiViewModel by viewModel()
    private lateinit var adapter: AntreanVerifikasiAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.swipeRefresh.setOnRefreshListener {
            viewLifecycleOwner.lifecycleScope.launch {
                kotlinx.coroutines.delay(1000)
                binding.swipeRefresh.isRefreshing = false
            }
        }

        setupSearchInput()
        setupSortButton()
        setupRecyclerView()
        observeUiState()
    }

    private fun setupSearchInput() {
        binding.edtSearch.doAfterTextChanged { text ->
            viewModel.onSearchQueryChange(text.toString())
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
        adapter = AntreanVerifikasiAdapter { permohonan ->
            val bundle = Bundle().apply { putString("permohonanId", permohonan.id) }
            findNavController().navigate(R.id.action_main_fragment_to_detail_verifikasi, bundle)
        }
        binding.rvAntrean.adapter = adapter
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {

                    combine(
                        viewModel.antreanList,
                        viewModel.mahasiswaMap
                    ) { list, mhsMap -> Pair(list, mhsMap) }
                        .collect { (list, mhsMap) ->
                            if (list.isEmpty()) {
                                binding.layoutEmpty.isVisible = true
                                binding.rvAntrean.isVisible = false
                            } else {
                                binding.layoutEmpty.isVisible = false
                                binding.rvAntrean.isVisible = true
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
    }

}

