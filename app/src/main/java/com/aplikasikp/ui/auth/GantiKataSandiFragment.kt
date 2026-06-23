package com.aplikasikp.ui.auth

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.ui.auth.GantiKataSandiViewModel
import com.aplikasikp.databinding.FragmentGantiKataSandiBinding
import com.aplikasikp.ui.base.BaseFragment
import kotlinx.coroutines.launch

class GantiKataSandiFragment : BaseFragment<FragmentGantiKataSandiBinding>(FragmentGantiKataSandiBinding::inflate) {

    private val viewModel: GantiKataSandiViewModel by viewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupInputListeners()
        setupClickListeners()
        observeUiState()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupInputListeners() {
        binding.edtPasswordLama.doAfterTextChanged { text ->
            viewModel.onKataKandiLamaChange(text.toString())
        }

        binding.edtPasswordBaru.doAfterTextChanged { text ->
            viewModel.onKataKandiBaruChange(text.toString())
        }

        binding.edtKonfirmasiPassword.doAfterTextChanged { text ->
            viewModel.onKonfirmasiChange(text.toString())
        }
    }

    private fun setupClickListeners() {
        binding.btnSimpan.setOnClickListener {
            viewModel.onSimpanClick()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.btnSimpan.isEnabled = !state.isLoading &&
                            state.kataKandiLama.isNotBlank() &&
                            state.kataKandiBaru.isNotBlank() &&
                            state.konfirmasiKataKandiBaru.isNotBlank()

                    binding.progressLoading.isVisible = state.isLoading
                    binding.textError.isVisible = state.errorMessage != null
                    binding.textError.text = state.errorMessage ?: ""

                    if (state.isSuccess) {
                        viewModel.consumeSuccess()
                        showToastSuccess("Kata sandi berhasil diubah")
                        findNavController().popBackStack()
                    }
                }
            }
        }
    }
}