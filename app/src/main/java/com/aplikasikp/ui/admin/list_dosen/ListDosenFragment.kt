package com.aplikasikp.ui.admin.list_dosen

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.aplikasikp.databinding.FragmentListDosenBinding
import com.aplikasikp.databinding.ItemUserAccountBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.admin.list_dosen.ListDosenViewModel
import com.aplikasikp.domain.model.Dosen
import kotlinx.coroutines.launch

class ListDosenFragment : BaseFragment<FragmentListDosenBinding>(FragmentListDosenBinding::inflate) {

    private val viewModel: ListDosenViewModel by viewModel()
    private lateinit var adapter: DosenAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSearchInput()
        setupRecyclerView()
        observeUiState()
    }

    private fun setupSearchInput() {
        binding.edtSearch.doAfterTextChanged { text ->
            viewModel.onSearchQueryChange(text.toString())
        }
    }

    private fun setupRecyclerView() {
        adapter = DosenAdapter { dosen ->
            val bundle = Bundle().apply { putString("uid", dosen.id) }
            findNavController().navigate(R.id.action_main_fragment_to_edit_dosen, bundle)
        }
        binding.rvDosen.adapter = adapter
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.dosenList.collect { list ->
                    if (list.isEmpty()) {
                        binding.layoutEmpty.isVisible = true
                        binding.rvDosen.isVisible = false
                    } else {
                        binding.layoutEmpty.isVisible = false
                        binding.rvDosen.isVisible = true
                        adapter.submitList(list)
                    }
                }
            }
        }
    }}