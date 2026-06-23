package com.aplikasikp.ui.admin.tambah_dosen

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.databinding.FragmentTambahDosenBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.admin.tambah_dosen.TambahDosenViewModel
import kotlinx.coroutines.launch

class TambahDosenFragment : BaseFragment<FragmentTambahDosenBinding>(FragmentTambahDosenBinding::inflate) {

    private val viewModel: TambahDosenViewModel by viewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupInputListeners()
        observeUiState()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupInputListeners() {
        binding.edtNip.doAfterTextChanged { text ->
            viewModel.onNipChange(text.toString())
        }

        binding.edtNama.doAfterTextChanged { text ->
            viewModel.onNamaChange(text.toString())
        }

        binding.edtProdi.doAfterTextChanged { text ->
            viewModel.onProgramStudiChange(text.toString())
        }

        binding.edtEmail.doAfterTextChanged { text ->
            viewModel.onEmailChange(text.toString())
        }

        binding.edtPassword.doAfterTextChanged { text ->
            viewModel.onPasswordChange(text.toString())
        }

        binding.switchKoordinator.setOnCheckedChangeListener { _, isChecked ->
            viewModel.onIsKoordinatorChange(isChecked)
        }

        binding.btnSubmit.setOnClickListener {
            viewModel.onSubmit()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.isVisible = state.isLoading
                    binding.btnSubmit.isVisible = !state.isLoading

                    binding.edtNip.isEnabled = !state.isLoading
                    binding.edtNama.isEnabled = !state.isLoading
                    binding.edtProdi.isEnabled = !state.isLoading
                    binding.edtEmail.isEnabled = !state.isLoading
                    binding.edtPassword.isEnabled = !state.isLoading
                    binding.switchKoordinator.isEnabled = !state.isLoading

                    if (binding.edtProdi.text.toString() != state.programStudi) {
                        binding.edtProdi.setText(state.programStudi)
                    }

                    if (state.errorMessage != null) {
                        viewModel.consumeError()
                        Toast.makeText(requireContext(), state.errorMessage, Toast.LENGTH_LONG).show()
                    }

                    if (state.isSuccess) {
                        viewModel.consumeSuccess()
                        Toast.makeText(requireContext(), "Akun dosen berhasil didaftarkan", Toast.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                }
            }
        }
    }
}
