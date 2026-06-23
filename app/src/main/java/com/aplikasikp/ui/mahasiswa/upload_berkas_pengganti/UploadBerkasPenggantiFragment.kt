package com.aplikasikp.ui.mahasiswa.upload_berkas_pengganti

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentUploadBerkasPenggantiBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.mahasiswa.upload_berkas_pengganti.UploadBerkasPenggantiViewModel
import kotlinx.coroutines.launch

class UploadBerkasPenggantiFragment : BaseFragment<FragmentUploadBerkasPenggantiBinding>(
    FragmentUploadBerkasPenggantiBinding::inflate) {

    private val viewModel: UploadBerkasPenggantiViewModel by viewModel()

    private val pickFileLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            viewModel.onFilePicked(uri, requireContext())
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val permohonanId = arguments?.getString("permohonanId") ?: return
        val berkasId = arguments?.getString("berkasId") ?: return

        setupToolbar()
        setupClickListeners()
        observeUiState()

        viewModel.loadBerkas(permohonanId, berkasId)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupClickListeners() {
        binding.cardFilePicker.setOnClickListener {
            pickFileLauncher.launch("*/*")
        }
        binding.btnPickFile.setOnClickListener {
            pickFileLauncher.launch("*/*")
        }
        binding.btnUpload.setOnClickListener {
            viewModel.uploadBerkasPengganti()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (state.isSuccess) {
                        viewModel.resetSuccess()
                        hideLoading()
                        if (isAdded) {
                            Toast.makeText(requireContext(), "Berkas pengganti berhasil diunggah", Toast.LENGTH_SHORT).show()
                            findNavController().popBackStack()
                        }
                        return@collect
                    }

                    if (state.errorMessage != null) {
                        Toast.makeText(requireContext(), state.errorMessage, Toast.LENGTH_LONG).show()
                        viewModel.clearError()
                    }

                    binding.textSelectedFileName.text = state.selectedFileName ?: "Pilih berkas..."
                    binding.textSelectedFileName.setTextColor(
                        if (state.selectedFileName != null) {
                            ContextCompat.getColor(requireContext(), R.color.on_surface)
                        } else {
                            ContextCompat.getColor(requireContext(), R.color.outline)
                        }
                    )

                    if (state.isLoading) {
                        showLoading("Mengunggah berkas pengganti...")
                    } else {
                        hideLoading()
                    }

                    binding.btnUpload.isEnabled = state.selectedFileName != null && !state.isLoading
                    binding.cardFilePicker.isEnabled = !state.isLoading
                    binding.btnPickFile.isEnabled = !state.isLoading
                }
            }
        }
    }
}