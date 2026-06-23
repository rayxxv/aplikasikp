package com.aplikasikp.ui.admin.edit_mahasiswa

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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.aplikasikp.databinding.FragmentEditMahasiswaBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.admin.edit_mahasiswa.EditMahasiswaViewModel
import kotlinx.coroutines.launch

class EditMahasiswaFragment : BaseFragment<FragmentEditMahasiswaBinding>(FragmentEditMahasiswaBinding::inflate) {

    private val viewModel: EditMahasiswaViewModel by viewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uid = arguments?.getString("uid") ?: return

        setupToolbar()
        setupInputListeners()
        observeUiState()

        viewModel.loadMahasiswa(uid)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupInputListeners() {
        binding.edtNama.doAfterTextChanged { text ->
            viewModel.onNamaChange(text.toString())
        }

        binding.edtProdi.doAfterTextChanged { text ->
            viewModel.onProgramStudiChange(text.toString())
        }

        binding.edtEmail.doAfterTextChanged { text ->
            viewModel.onEmailChange(text.toString())
        }

        binding.switchDaftarKembali.setOnCheckedChangeListener { _, isChecked ->
            viewModel.onBolehDaftarKembaliChange(isChecked)
        }

        binding.btnSubmit.setOnClickListener {
            viewModel.onSimpanClick()
        }

        binding.btnResetPassword.setOnClickListener {
            viewModel.onResetPasswordClick()
        }



        binding.btnHapus.setOnClickListener {
            showHapusConfirmationDialog()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.isVisible = state.isLoading
                    binding.btnSubmit.isEnabled = !state.isLoading
                    binding.btnResetPassword.isEnabled = !state.isLoading
                    binding.btnHapus.isEnabled = !state.isLoading

                    binding.edtNama.isEnabled = !state.isLoading
                    binding.edtProdi.isEnabled = !state.isLoading
                    binding.edtEmail.isEnabled = !state.isLoading
                    binding.switchDaftarKembali.isEnabled = !state.isLoading

                    if (binding.edtNim.text.toString() != state.nim) {
                        binding.edtNim.setText(state.nim)
                    }
                    if (binding.edtNama.text.toString() != state.nama) {
                        binding.edtNama.setText(state.nama)
                    }
                    if (binding.edtProdi.text.toString() != state.programStudi) {
                        binding.edtProdi.setText(state.programStudi)
                    }
                    if (binding.edtEmail.text.toString() != state.email) {
                        binding.edtEmail.setText(state.email)
                    }
                    if (binding.switchDaftarKembali.isChecked != state.bolehDaftarKembali) {
                        binding.switchDaftarKembali.isChecked = state.bolehDaftarKembali
                    }

                    if (state.errorMessage != null) {
                        Toast.makeText(requireContext(), state.errorMessage, Toast.LENGTH_LONG).show()
                    }

                    if (state.successMessage != null) {
                        Toast.makeText(requireContext(), state.successMessage, Toast.LENGTH_LONG).show()
                    }

                    if (state.isSuccess) {
                        Toast.makeText(requireContext(), "Perubahan berhasil disimpan", Toast.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                }
            }
        }
    }



    private fun showHapusConfirmationDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Akun Permanen")
            .setMessage("Apakah Anda yakin ingin menghapus akun mahasiswa ini secara PERMANEN? Semua data profil akan dihapus dan tidak dapat dikembalikan.")
            .setPositiveButton("Hapus") { _, _ ->
                viewModel.onHapusClick()
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
