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
import com.aplikasikp.R
import com.aplikasikp.databinding.FragmentLoginBinding
import com.aplikasikp.ui.base.BaseFragment
import com.aplikasikp.ui.auth.LoginViewModel
import com.aplikasikp.domain.model.RoleDestination
import kotlinx.coroutines.launch

class LoginFragment : BaseFragment<FragmentLoginBinding>(FragmentLoginBinding::inflate) {

    private val viewModel: LoginViewModel by viewModel()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupInputListeners()
        setupClickListeners()
        observeUiState()
    }

    private fun setupInputListeners() {
        binding.edtEmail.doAfterTextChanged { text ->
            viewModel.onEmailChange(text.toString())
        }

        binding.edtPassword.doAfterTextChanged { text ->
            viewModel.onPasswordChange(text.toString())
        }
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            viewModel.onLoginClick()
        }

        binding.btnForgotPassword.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_lupaKataSandi)
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (state.isLoading) {
                        showLoading("Memproses masuk...")
                    } else {
                        hideLoading()
                    }
                    binding.btnLogin.isEnabled = state.isLoginEnabled
                    binding.progressLoading.isVisible = false

                    binding.textError.isVisible = state.errorMessage != null
                    binding.textError.text = state.errorMessage ?: ""

                    state.loginSuccess?.let { destination ->
                        when (destination) {
                            RoleDestination.DashboardMahasiswa,
                            RoleDestination.DashboardTendik,
                            RoleDestination.DashboardKoordinator,
                            RoleDestination.DashboardAdmin -> {
                                findNavController().navigate(R.id.action_login_to_mainFragment)
                            }
                            RoleDestination.AccessDenied -> {
                                showToastFail("Akun Dosen tidak diizinkan masuk ke aplikasi ini")
                            }
                        }
                        viewModel.onLoginNavigated()
                    }
                }
            }
        }
    }
}

