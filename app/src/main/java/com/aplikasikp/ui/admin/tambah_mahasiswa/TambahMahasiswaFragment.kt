package com.aplikasikp.ui.admin.tambah_mahasiswa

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
import com.aplikasikp.databinding.FragmentTambahMahasiswaBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.admin.tambah_mahasiswa.TambahMahasiswaViewModel
import kotlinx.coroutines.launch

class TambahMahasiswaFragment : BaseFragment<FragmentTambahMahasiswaBinding>(FragmentTambahMahasiswaBinding::inflate) {

    private val viewModel: TambahMahasiswaViewModel by viewModel()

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
        binding.edtNim.doAfterTextChanged { text ->
            viewModel.onNimChange(text.toString())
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

                    binding.edtNim.isEnabled = !state.isLoading
                    binding.edtNama.isEnabled = !state.isLoading
                    binding.edtProdi.isEnabled = !state.isLoading
                    binding.edtEmail.isEnabled = !state.isLoading
                    binding.edtPassword.isEnabled = !state.isLoading

                    if (binding.edtProdi.text.toString() != state.programStudi) {
                        binding.edtProdi.setText(state.programStudi)
                    }

                    if (state.errorMessage != null) {
                        Toast.makeText(requireContext(), state.errorMessage, Toast.LENGTH_LONG).show()
                        viewModel.consumeError()
                    }

                    if (state.isSuccess) {
                        viewModel.consumeSuccess()
                        if (isAdded) {
                            Toast.makeText(requireContext(), "Akun mahasiswa berhasil didaftarkan", Toast.LENGTH_SHORT).show()
                            findNavController().popBackStack()
                        }
                    }
                }
            }
        }
    }
}
