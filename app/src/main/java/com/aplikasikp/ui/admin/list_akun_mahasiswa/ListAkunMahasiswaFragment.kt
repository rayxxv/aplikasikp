package com.aplikasikp.ui.admin.list_akun_mahasiswa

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
import com.aplikasikp.databinding.FragmentListAkunMahasiswaBinding
import com.aplikasikp.databinding.ItemUserAccountBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.admin.list_akun_mahasiswa.ListAkunMahasiswaViewModel
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

class ListAkunMahasiswaFragment : BaseFragment<FragmentListAkunMahasiswaBinding>(FragmentListAkunMahasiswaBinding::inflate) {

    private val viewModel: ListAkunMahasiswaViewModel by viewModel()
    private lateinit var adapter: AccountAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSearchInput()
        setupTabLayout()
        setupRecyclerView()
        observeUiState()
    }

    private fun setupSearchInput() {
        binding.edtSearch.doAfterTextChanged { text ->
            viewModel.onSearchQueryChange(text.toString())
        }
    }

    private fun setupTabLayout() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                tab?.position?.let { position ->
                    viewModel.onTabSelected(position)
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupRecyclerView() {
        adapter = AccountAdapter { account ->
            if (account.role == "MAHASISWA") {
                val bundle = Bundle().apply { putString("uid", account.id) }
                findNavController().navigate(R.id.action_main_fragment_to_edit_mahasiswa, bundle)
            }

        }
        binding.rvMahasiswa.adapter = adapter
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.accountList.collect { list ->
                    if (list.isEmpty()) {
                        binding.layoutEmpty.isVisible = true
                        binding.rvMahasiswa.isVisible = false
                    } else {
                        binding.layoutEmpty.isVisible = false
                        binding.rvMahasiswa.isVisible = true
                        adapter.submitList(list)
                    }
                }
            }
        }
    }}