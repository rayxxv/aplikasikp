package com.aplikasikp.ui.profil

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import org.koin.androidx.viewmodel.ext.android.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import coil3.load
import coil3.request.crossfade
import coil3.request.placeholder
import coil3.request.error
import com.aplikasikp.R
import com.aplikasikp.ui.profil.ProfilViewModel
import com.aplikasikp.databinding.FragmentProfilBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.domain.model.Dosen
import com.aplikasikp.domain.model.Mahasiswa
import com.aplikasikp.domain.model.enums.Role
import com.aplikasikp.domain.model.User
import kotlinx.coroutines.launch

class ProfilFragment : BaseFragment<FragmentProfilBinding>(FragmentProfilBinding::inflate) {

    private val viewModel: ProfilViewModel by viewModel()

    private val selectImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            viewModel.onFotoProfilPicked(uri, requireContext())
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupClickListeners()
        observeUiState()
    }

    private fun setupClickListeners() {
        binding.layoutAvatar.setOnClickListener {
            selectImageLauncher.launch("image/*")
        }

        binding.btnGantiKataSandi.setOnClickListener {
            findNavController().navigate(R.id.action_main_fragment_to_ganti_kata_sandi)
        }

        binding.btnHubungiAdmin.setOnClickListener {
            val emailIntent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                data = android.net.Uri.parse("mailto:adminkp@itk.ac.id")
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Bantuan Aplikasi KP")
                putExtra(android.content.Intent.EXTRA_TEXT, "Halo admin saya perlu bantuan mengenai:\n")
            }
            try {
                startActivity(emailIntent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Tidak ada aplikasi email yang terpasang", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnLogout.setOnClickListener {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Keluar Aplikasi")
                .setMessage("Apakah Anda yakin ingin keluar?")
                .setPositiveButton("Keluar") { _, _ ->
                    viewModel.onLogout()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.currentUser.collect { user ->
                        if (user != null) {
                            bindUserInfo(user)
                        }
                    }
                }

                launch {
                    viewModel.uiState.collect { state ->
                        binding.progressUpload.isVisible = state.isUploadingFoto
                        binding.layoutAvatar.isEnabled = !state.isUploadingFoto

                        if (state.uploadError != null) {
                            viewModel.clearUploadError()
                            Toast.makeText(requireContext(), state.uploadError, Toast.LENGTH_LONG).show()
                        }

                        if (state.isLoggedOut) {
                            viewModel.onLogoutNavigationHandled()
                            findNavController().navigate(
                                R.id.login,
                                null,
                                NavOptions.Builder()
                                    .setPopUpTo(R.id.nav_graph, true)
                                    .build()
                            )
                        }
                    }
                }
            }
        }
    }

    private fun bindUserInfo(user: User) {
        binding.textValNama.text = user.nama
        binding.textValEmail.text = user.email

        if (user.fotoProfil != null && user.fotoProfil!!.downloadUrl.isNotBlank()) {
            binding.imgProfile.load(user.fotoProfil!!.downloadUrl) {
                crossfade(true)
                placeholder(R.drawable.ic_person)
                error(R.drawable.ic_person)
            }
        } else {
            binding.imgProfile.setImageResource(R.drawable.ic_person)
        }

        binding.textValRole.text = when (user.role) {
            Role.MAHASISWA -> "Mahasiswa"
            Role.TENDIK -> "Tenaga Kependidikan"
            Role.KOORDINATOR -> "Koordinator KP"
            Role.ADMIN -> "Administrator"
            Role.DOSEN -> "Dosen"
        }

        when (user) {
            is Mahasiswa -> {
                binding.textLabelIdentifier.text = "NIM"
                binding.textValIdentifier.text = user.nim
                binding.textLabelIdentifier.isVisible = true
                binding.textValIdentifier.isVisible = true

                binding.textLabelProdi.text = "Program Studi"
                binding.textValProdi.text = user.programStudi
                binding.textLabelProdi.isVisible = true
                binding.textValProdi.isVisible = true
            }
            is Dosen -> {
                binding.textLabelIdentifier.text = "NIP"
                binding.textValIdentifier.text = user.nip
                binding.textLabelIdentifier.isVisible = true
                binding.textValIdentifier.isVisible = true

                binding.textLabelProdi.text = "Program Studi"
                binding.textValProdi.text = user.programStudi
                binding.textLabelProdi.isVisible = true
                binding.textValProdi.isVisible = true
            }
            is com.aplikasikp.domain.model.Tendik -> {
                binding.textLabelIdentifier.text = "NIP"
                binding.textValIdentifier.text = user.nip
                binding.textLabelIdentifier.isVisible = true
                binding.textValIdentifier.isVisible = true

                binding.textLabelProdi.isVisible = false
                binding.textValProdi.isVisible = false
            }
            else -> {
                binding.textLabelIdentifier.isVisible = false
                binding.textValIdentifier.isVisible = false
                binding.textLabelProdi.isVisible = false
                binding.textValProdi.isVisible = false
            }
        }
    }
}

